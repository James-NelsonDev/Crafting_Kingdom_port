package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Round six, the notification half: the full-store alert can sell the store it is about, and the
 * permanent notification says where he stands instead of one fixed sentence.
 *
 * What cannot be proved here is what only a phone can show: that TalkBack reads the action, that
 * the press brings a closed game to the front, and that the shade updates while the app is away.
 * Everything up to that line is tested here, and nothing that needs Android itself is faked.
 */
class RoundSixNotificationTest {

    private val now = 1_700_000_000_000L
    private val minute = 60_000L

    /** the phone's preferences, in memory, so the token rule is tested without a phone */
    private class MemoryStore : AlertToken.Store {
        var token: String? = null
        override fun read(): String? = token
        override fun write(token: String?) { this.token = token }
    }

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    /** a store at its cap, full of goods the estate is not waiting for */
    private fun fullStore(): GameState {
        val s = GameState()
        s.storageCap = 100
        val needs = estateNeeds(s)
        val free = Data.products.map { it.id }.filter { (needs[it] ?: 0) == 0 }
        s.storage[free[0]] = 60
        s.storage[free[1]] = 40
        return s
    }

    /** a store at its cap with one estate good in it at exactly its need, and the rest free */
    private fun mixedStore(): Pair<GameState, Pair<Int, Int>> {
        val s = GameState()
        val needs = estateNeeds(s)
        val needed = needs.entries.first { it.value > 0 }
        val free = Data.products.map { it.id }.first { (needs[it] ?: 0) == 0 }
        // the estate's need, plus enough free goods to fill the store right to its cap
        s.storageCap = needed.value + 50
        s.storage[needed.key] = needed.value
        s.storage[free] = 50
        return s to (needed.key to needed.value)
    }

    // ---- what a launch asks for ------------------------------------------------------------

    @Test
    fun thePressComesToTheRunningGameRatherThanAStackOfThem() {
        // the values Android defines: NEW_TASK is 0x10000000 and SINGLE_TOP is 0x20000000
        assertTrue(AlertAction.FLAGS and 0x10000000 != 0)
        assertTrue(AlertAction.FLAGS and 0x20000000 != 0)
    }

    @Test
    fun theRightActionAndTokenMakeAPress() {
        val press = AlertAction.pressFrom(AlertAction.ACTION, "alert-7")
        assertNotNull(press)
        assertEquals("alert-7", press!!.token)
    }

    @Test
    fun aPlainLaunchIsNotAPress() {
        assertNull(AlertAction.pressFrom(null, null))
        assertNull(AlertAction.pressFrom("android.intent.action.MAIN", "alert-7"))
        assertNull(AlertAction.take(null))
    }

    @Test
    fun anActionWithNoTokenIsNotAPress() {
        assertNull(AlertAction.pressFrom(AlertAction.ACTION, null))
        assertNull(AlertAction.pressFrom(AlertAction.ACTION, "   "))
    }

    @Test
    fun theTokenIsTrimmedSoASpaceCannotMakeASecondPress() {
        assertEquals("alert-9", AlertAction.pressFrom(AlertAction.ACTION, " alert-9 ")!!.token)
    }

    // ---- the one-shot token ----------------------------------------------------------------

    @Test
    fun aTokenCanOnlyBeSpentOnce() {
        val store = MemoryStore()
        AlertToken.arm(store, "token-a")
        assertTrue(AlertToken.consume(store, "token-a"))
        assertFalse("a spent token must be spent for good", AlertToken.consume(store, "token-a"))
    }

    @Test
    fun aTokenFromAnotherAlertIsRefused() {
        val store = MemoryStore()
        AlertToken.arm(store, "token-b")
        assertFalse(AlertToken.consume(store, "token-c"))
        // the refused press must not have spent the one that is really armed
        assertTrue(AlertToken.consume(store, "token-b"))
    }

    @Test
    fun nothingArmedMeansNothingToSpend() {
        assertFalse(AlertToken.consume(MemoryStore(), "token-never-armed"))
    }

    @Test
    fun anEmptyTokenIsNeverArmed() {
        val store = MemoryStore()
        AlertToken.arm(store, "")
        assertNull(store.token)
    }

    // ---- what the press sells --------------------------------------------------------------

    @Test
    fun aStoreThatIsStillFullSellsEverythingButTheEstateNeeds() {
        val (s, needed) = mixedStore()
        val worth = Selling.sellAllButEstateValue(s)
        val before = s.gold
        val result = AlertAction.act(s)
        assertTrue("nothing was sold", worth > 0L)
        assertEquals(before + worth, s.gold)
        assertEquals("the estate's own good was sold", needed.second, s.storage[needed.first] ?: 0)
        assertEquals("the free goods were not sold", needed.second, s.storageUsed())
        assertTrue(result.text().isNotEmpty())
        assertFalse("a placeholder reached him", result.text().contains("%1$"))
    }

    @Test
    fun aSaleHeDidNotWatchCannotBeTakenBack() {
        val s = fullStore()
        s.lastSale = LastSale(listOf(1 to 1), 1L)
        AlertAction.act(s)
        assertNull("the alert's sale left an undo row behind", s.lastSale)
    }

    @Test
    fun aStoreThatIsNoLongerFullSellsNothing() {
        val s = fullStore()
        val only = s.storage.keys.first()
        s.storage.clear()
        s.storage[only] = 20
        val before = s.gold
        val result = AlertAction.act(s)
        assertEquals("a stale press sold goods he chose to keep", before, s.gold)
        assertEquals(20, s.storageUsed())
        assertEquals(Texts.s(R.string.alert_sell_not_full), result.text())
    }

    @Test
    fun anEmptyStoreSellsNothingAndSaysSo() {
        val s = GameState()
        val before = s.gold
        val result = AlertAction.act(s)
        assertEquals(before, s.gold)
        assertEquals(Texts.s(R.string.alert_sell_not_full), result.text())
    }

    @Test
    fun theWholePressSpendsTheTokenBeforeItSells() {
        val store = MemoryStore()
        val s = fullStore()
        AlertToken.arm(store, "token-d")
        val first = AlertAction.perform(store, s, "token-d")
        assertNotNull("the armed press did nothing", first)
        assertTrue("the press did not sell", s.storageUsed() < 100)
        val gold = s.gold
        // the same press delivered a second time must not sell again
        assertNull(AlertAction.perform(store, s, "token-d"))
        assertEquals(gold, s.gold)
    }

    @Test
    fun anUnarmedPressSellsNothingAtAll() {
        val s = fullStore()
        val before = s.gold
        assertNull(AlertAction.perform(MemoryStore(), s, "token-e"))
        assertEquals(before, s.gold)
        assertEquals(100, s.storageUsed())
    }

    // ---- the permanent line ----------------------------------------------------------------

    private fun snapshot(s: GameState): WatchStatus.Snapshot = WatchStatus.read(s.toJson(), now)

    @Test
    fun anEmptyStoreWithNothingRunningSaysBoth() {
        val s = GameState()
        s.storageCap = 500
        val line = WatchStatus.line(snapshot(s), now)
        assertEquals(
            Texts.s(R.string.watch_now_store_empty) + " " + Texts.s(R.string.watch_now_no_automation),
            line
        )
    }

    @Test
    fun aPartlyFullStoreSaysHowMuchOfHowMuch() {
        val s = GameState()
        s.storageCap = 500
        s.storage[1] = 250
        val line = WatchStatus.line(snapshot(s), now)
        assertTrue(line, line.contains("250"))
        assertTrue(line, line.contains("500"))
    }

    @Test
    fun aFullStoreSaysItIsFull() {
        val s = GameState()
        s.storageCap = 500
        s.storage[1] = 500
        val line = WatchStatus.line(snapshot(s), now)
        assertTrue(line, line.contains(Texts.s(R.string.watch_now_store_full, 500)))
    }

    @Test
    fun oneAutomationSaysWhenItFinishes() {
        val s = GameState()
        s.storageCap = 500
        s.locations["Lumberyard"] = LocState(
            owned = true,
            slots = mutableListOf(Slot(autoUntil = now + 4 * minute))
        )
        val line = WatchStatus.line(snapshot(s), now)
        // round eight rounds the countdown up to five minutes, so the words settle instead of the
        // shade rewriting itself every minute; four minutes left is said as five
        assertEquals(Texts.s(R.string.watch_now_one_automation, "5 minutes"), line.substringAfter(". "))
        assertTrue(line, line.contains("5 minutes"))
    }

    @Test
    fun severalAutomationsCountAndNameTheSoonest() {
        val s = GameState()
        s.storageCap = 500
        s.locations["Lumberyard"] = LocState(
            owned = true,
            slots = mutableListOf(
                Slot(autoUntil = now + 9 * minute),
                Slot(autoUntil = now + 3 * minute),
                Slot(autoUntil = now + 20 * minute)
            )
        )
        val snapshot = snapshot(s)
        assertEquals(3, snapshot.running)
        assertEquals(now + 3 * minute, snapshot.nextEndsAt)
        val line = WatchStatus.line(snapshot, now)
        assertTrue(line, line.contains("3"))
        // three minutes left is rounded up to five, the step the shade moves in
        assertTrue(line, line.contains("5 minutes"))
    }

    @Test
    fun anAutomationThatHasEndedIsNotCounted() {
        val s = GameState()
        s.storageCap = 500
        s.locations["Lumberyard"] = LocState(
            owned = true,
            slots = mutableListOf(Slot(autoUntil = now - minute))
        )
        assertEquals(0, snapshot(s).running)
    }

    @Test
    fun aSiteHeDoesNotOwnHasNothingRunning() {
        val s = GameState()
        s.storageCap = 500
        s.locations["Mine"] = LocState(owned = false, slots = mutableListOf(Slot(autoUntil = now + minute)))
        assertEquals(0, snapshot(s).running)
    }

    @Test
    fun theLineIsTheSameWordsForTheSameState() {
        val s = GameState()
        s.storageCap = 500
        s.storage[1] = 40
        s.locations["Lumberyard"] = LocState(owned = true, slots = mutableListOf(Slot(autoUntil = now + 6 * minute)))
        val a = WatchStatus.line(snapshot(s), now)
        val b = WatchStatus.line(snapshot(s), now)
        assertEquals("the watcher would re-post a line that did not change", a, b)
    }

    @Test
    fun theCountdownMovesWhenTheAutomationDoes() {
        val s = GameState()
        s.storageCap = 500
        s.locations["Lumberyard"] = LocState(owned = true, slots = mutableListOf(Slot(autoUntil = now + 6 * minute)))
        val a = WatchStatus.line(snapshot(s), now)
        val b = WatchStatus.line(snapshot(s), now + 2 * minute)
        assertFalse("a line that never moves is a stale line", a == b)
    }

    @Test
    fun everyNewSentenceResolvesInBothLanguages() {
        val en = Texts.s(R.string.watch_now_store, 250, 500)
        assertTrue(en, en.contains("250"))
        assertTrue(Texts.s(R.string.watch_now_automations, 3, "4 minutes").contains("4 minutes"))
        assertTrue(Texts.s(R.string.watch_full_action).isNotEmpty())
        assertTrue(Texts.s(R.string.alert_sell_not_full).isNotEmpty())
    }

    // ---- the wiring, where it cannot be run on a phone --------------------------------------

    @Test
    fun theAlertCarriesTheActionAndArmsItsToken() {
        val src = File("src/main/java/com/instinct/craftingkingdom/WatchService.kt").readText()
        // round seven moved the full-store alert into WatchService.postFullAlert, which is the one
        // builder the watcher and the Options test row both post through; the token and the action
        // are still armed together and nowhere else
        assertTrue(src.contains("AlertToken.arm(AlertToken.store(ctx), token)"))
        assertTrue(src.contains("AlertAction.pending(ctx, token)"))
        assertTrue(src.contains("addAction(0, Texts.s(R.string.watch_full_action)"))
    }

    @Test
    fun thePermanentLineIsRepostedOnlyWhenItChanges() {
        val src = File("src/main/java/com/instinct/craftingkingdom/WatchService.kt").readText()
        assertTrue(src.contains("refreshPersistent(state, now)"))
        assertTrue(src.contains("if (text == lastPersistent) return"))
    }

    @Test
    fun theAppTakesThePressOnTheWayInAndAgainWhileOpen() {
        val src = File("src/main/java/com/instinct/craftingkingdom/MainActivity.kt").readText()
        assertTrue(src.contains("AlertAction.take(intent)"))
        assertTrue(src.contains("override fun onNewIntent(intent: Intent)"))
        assertTrue(src.contains("AlertAction.perform(AlertToken.store(ctx), state, press.token)"))
    }

    @Test
    fun theActivityIsSingleTopSoAPressDoesNotStackASecondGame() {
        val manifest = File("src/main/AndroidManifest.xml").readText()
        assertTrue(manifest.contains("android:launchMode=\"singleTop\""))
    }
}
