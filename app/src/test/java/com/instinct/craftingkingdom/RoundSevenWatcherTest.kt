package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Round seven, the watcher's life: it comes back after a restart, it says whether it is alive, it
 * says when Android is stopping it, and he can fire the alert himself.
 *
 * What a phone has to show, and this cannot: that Android delivers the boot broadcast, that the
 * foreground service survives, that the shade shows the action, and that the press brings a closed
 * game to the front. Everything up to that line is here, and the wiring is read out of the source
 * the way round six's was, because a row that is not wired is a row that is not there.
 */
class RoundSevenWatcherTest {

    private val now = 1_700_000_000_000L
    private val minute = 60_000L

    private val main = File("src/main/java/com/instinct/craftingkingdom/MainActivity.kt").readText()
    private val service = File("src/main/java/com/instinct/craftingkingdom/WatchService.kt").readText()
    private val receiver = File("src/main/java/com/instinct/craftingkingdom/BootReceiver.kt").readText()
    private val blocking = File("src/main/java/com/instinct/craftingkingdom/Blocking.kt").readText()
    private val manifest = File("src/main/AndroidManifest.xml").readText()

    @Before
    fun setUp() {
        TestStrings.install()
    }

    private fun count(src: String, needle: String): Int =
        Regex(Regex.escape(needle)).findAll(src).count()

    // ---- M1: the heartbeat, and what the row says -------------------------------------------

    @Test
    fun aFreshBeatSaysTheWatcherIsWatching() {
        val line = WatchHeartbeat.line(now - 30_000L, notifications = true, now = now)
        assertTrue("a beat half a minute old is not called watching: $line", line.contains("watching"))
        // the countdown is rounded up, so half a minute is "1 minute" and never "0 minutes"
        assertTrue("the row does not say how long ago it looked: $line", line.contains("1 minute"))
    }

    @Test
    fun aStaleBeatSaysTheWatcherIsNotRunning() {
        val line = WatchHeartbeat.line(now - 40 * minute, notifications = true, now = now)
        assertTrue("a beat forty minutes old is not called dead: $line", line.contains("not running"))
        assertTrue("the row does not say when it last looked: $line", line.contains("40 minutes"))
    }

    @Test
    fun noBeatAtAllSaysItHasNeverLooked() {
        assertEquals(
            Texts.s(R.string.options_watch_never),
            WatchHeartbeat.line(0L, notifications = true, now = now)
        )
    }

    @Test
    fun withNotificationsOffTheRowDoesNotClaimAWatcher() {
        // a fresh beat and the toggle off: he turned it off, so it is off, whatever the last beat says
        val line = WatchHeartbeat.line(now - 10_000L, notifications = false, now = now)
        assertEquals(Texts.s(R.string.options_watch_off), line)
        assertFalse("the off row still claims it is watching: $line", line.contains("watching"))
    }

    @Test
    fun aBeatFromAClockThatMovedBackIsNotTrusted() {
        assertFalse(WatchHeartbeat.fresh(now + 5 * minute, now))
        assertFalse(WatchHeartbeat.fresh(0L, now))
        assertTrue(WatchHeartbeat.fresh(now - minute, now))
        assertFalse("a beat just outside the window is still trusted", WatchHeartbeat.fresh(now - WatchHeartbeat.FRESH_MS, now))
    }

    @Test
    fun onlyTheServiceWritesTheBeat() {
        assertTrue(
            "the watcher's loop does not write the heartbeat",
            service.contains("WatchHeartbeat.write(this@WatchService")
        )
        assertEquals("the app writes the heartbeat as well", 0, count(main, "WatchHeartbeat.write"))
        assertEquals("the receiver writes the heartbeat as well", 0, count(receiver, "WatchHeartbeat.write"))
        assertTrue(
            "the row does not read the heartbeat",
            main.contains("WatchHeartbeat.line(WatchHeartbeat.read(ctx), notif, now)")
        )
    }

    @Test
    fun theHeartbeatIsWrittenOnEveryPassOfTheLoop() {
        val loop = service.substringAfter("job = scope.launch {").substringBefore("delay(60_000)")
        assertTrue("the beat is not written inside the loop", loop.contains("WatchHeartbeat.write"))
        assertTrue("the pass no longer waits a minute", service.contains("delay(60_000)"))
    }

    // ---- M1: the receiver -------------------------------------------------------------------

    @Test
    fun theReceiverAsksTheToggleBeforeItStartsAnything() {
        val asks = receiver.indexOf("Settings.notifications(context)")
        val starts = receiver.indexOf("WatchService.start(context)")
        assertTrue("the receiver never reads the toggle", asks >= 0)
        assertTrue("the receiver never starts the watcher", starts >= 0)
        assertTrue("the receiver starts the watcher before it reads the toggle", asks < starts)
        assertTrue(
            "the receiver does not return when notifications are off",
            receiver.contains("if (!Settings.notifications(context)) return")
        )
    }

    @Test
    fun theManifestCarriesTheBootPermissionAndTheReceiver() {
        assertTrue(
            "RECEIVE_BOOT_COMPLETED is not declared",
            manifest.contains("android.permission.RECEIVE_BOOT_COMPLETED")
        )
        assertTrue("the receiver is not declared", manifest.contains("android:name=\".BootReceiver\""))
        assertTrue(
            "the receiver does not listen for the boot",
            manifest.contains("android.intent.action.BOOT_COMPLETED")
        )
        assertTrue("the receiver is not enabled", manifest.contains("android:enabled=\"true\""))
        // it only ever receives the system's broadcast, so it is exported for that and nothing else
        assertTrue("the receiver is not exported", manifest.contains("android:exported=\"true\""))
    }

    // ---- M2: Android's block ----------------------------------------------------------------

    @Test
    fun theBlockRowAsksTheSystemEveryTimeTheScreenIsDrawn() {
        assertTrue(
            "the Options screen does not ask the system",
            main.contains("if (Blocking.reasons(ctx))")
        )
        assertTrue(
            "the row is not built where the screen is built",
            main.indexOf("if (Blocking.reasons(ctx))") < main.indexOf("R.string.options_blocked_row")
        )
        // both answers, app level and the alerts channel
        assertTrue("the app-level answer is not asked", blocking.contains("areNotificationsEnabled()"))
        assertTrue("the alerts channel is not asked", blocking.contains("getNotificationChannel(WatchService.CHANNEL_ALERTS)"))
        assertTrue(
            "a channel switched off is not treated as a block",
            blocking.contains("channel.importance == NotificationManager.IMPORTANCE_NONE")
        )
    }

    @Test
    fun theBlockRowOpensTheGamesOwnNotificationPage() {
        assertTrue(
            "the row does not open the app's notification settings",
            blocking.contains("DeviceSettings.ACTION_APP_NOTIFICATION_SETTINGS")
        )
        assertTrue(
            "the page is not pointed at this game",
            blocking.contains("DeviceSettings.EXTRA_APP_PACKAGE, ctx.packageName")
        )
        assertTrue("the row does not call it", main.contains("Blocking.openSettings(ctx)"))
    }

    // ---- I1: the test alert -----------------------------------------------------------------

    @Test
    fun theTestAlertIsTheWatchersOwnAlert() {
        // one builder, and it lives in postAlert
        assertEquals(
            "the alerts are not built in exactly one place",
            1,
            count(service, "Notification.Builder(ctx, CHANNEL_ALERTS)")
        )
        val full = service.substringAfter("fun postFullAlert(").substringBefore("fun ")
        assertTrue("postFullAlert does not arm a token", full.contains("AlertToken.arm(AlertToken.store(ctx), token)"))
        assertTrue("postFullAlert does not carry the action", full.contains("AlertAction.pending(ctx, token)"))
        assertTrue("postFullAlert builds its own notification", full.contains("postAlert(ctx"))
        assertTrue(
            "the watcher no longer posts the full-store alert through postFullAlert",
            service.contains("postFullAlert(this, contents, now)")
        )
        assertTrue(
            "the test row does not post through the watcher's own builder",
            main.contains("WatchService.postFullAlert(ctx, Engine.storageContents(s), now)")
        )
    }

    @Test
    fun theTestAlertSaysSoWhenTheSystemWouldSwallowIt() {
        val row = main.substringAfter("R.string.options_test_alert_row").substringBefore("R.string.export_save")
        assertTrue("the row posts an alert it knows cannot arrive", row.contains("Blocking.reasons(ctx)"))
        assertTrue("the row does not say why nothing came", row.contains("R.string.options_test_alert_blocked"))
        assertTrue("the row does not confirm it was sent", row.contains("R.string.options_test_alert_sent"))
    }

    @Test
    fun aTestAlertsTokenIsSpentByTheShippingPressPath() {
        // the same rule the real alert's press obeys: one token, one press
        val store = object : AlertToken.Store {
            var token: String? = null
            override fun read(): String? = token
            override fun write(token: String?) { this.token = token }
        }
        val token = now.toString()
        AlertToken.arm(store, token)
        assertTrue("the armed token was not spent", AlertToken.consume(store, token))
        assertFalse("the same token was spent twice", AlertToken.consume(store, token))
    }

    // ---- the words --------------------------------------------------------------------------

    @Test
    fun bothLanguagesCarryTheThreeRows() {
        val en = ScreensStrings.english()
        val id = ScreensStrings.indonesian()
        val keys = listOf(
            "options_watch_alive", "options_watch_stale", "options_watch_never", "options_watch_off",
            "options_blocked_row", "options_blocked_opening",
            "options_test_alert_row", "options_test_alert_sent", "options_test_alert_blocked"
        )
        for (k in keys) {
            assertTrue("$k is missing in English", en.containsKey(k))
            assertTrue("$k is missing in Indonesian", id.containsKey(k))
            assertFalse("$k is empty in English", en[k].isNullOrBlank())
            assertFalse("$k is empty in Indonesian", id[k].isNullOrBlank())
        }
        // the two timed rows carry the same placeholder in both languages
        for (k in listOf("options_watch_alive", "options_watch_stale")) {
            assertTrue("$k lost its placeholder in English", en[k]!!.contains("%1\$s"))
            assertTrue("$k lost its placeholder in Indonesian", id[k]!!.contains("%1\$s"))
        }
    }

    @Test
    fun noStringWouldBeRejectedByAapt() {
        // the JVM harness reads the XML raw; aapt2 does not, and a bare apostrophe or a trailing
        // space is a build that never happens
        for (path in listOf(
            "src/main/res/values/strings.xml",
            "src/main/res/values-in/strings.xml",
            "src/main/res/values/strings_screens.xml",
            "src/main/res/values-in/strings_screens.xml"
        )) {
            val text = File(path).readText()
            val bare = Regex("(?<!\\\\)'").findAll(text).map { it.range.first }.toList()
            assertTrue("$path has ${bare.size} bare apostrophes", bare.isEmpty())
            assertTrue("$path has a string ending in a space", !text.contains(" </string>"))
        }
    }
}
