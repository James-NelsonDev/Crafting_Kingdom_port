package com.instinct.craftingkingdom

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

/**
 * The app in the background, and the two things that must both be true there.
 *
 * The watcher decides whether the store is full by reading the save file, so that file has to keep
 * moving while the app is in the background: a paused loop makes a store that fills behind the app
 * invisible to the alert, which is a defect whose only symptom is nothing happening. And what
 * finished while he was away has to be said once when he comes back, by the report, and never again
 * by the tick that follows it.
 *
 * The tests below drive the same functions the loop and the service call, not copies of them.
 */
class RoundSevenBackgroundTest {

    private val start = 1_700_000_000_000L

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    /** a farm with two slots that will finish a cycle on the next tick, and room for exactly one */
    private fun producing(): GameState {
        val s = GameState()
        s.gold = 1_000_000L
        Engine.openLocation(s, "Farm")
        val grain = Data.productsFor("Farm").first().id
        s.storageCap = 4
        for (i in 0 until s.loc("Farm").slots.size) {
            Engine.selectProduct(s, "Farm", i, grain)
            val slot = s.loc("Farm").slots[i]
            // automation bought and running, and a cycle that is one second from finishing
            slot.automationOwned = true
            slot.autoUntil = start + 3_600_000L
            slot.start = start - 1_000L
            slot.durSec = 1
            // the units a finished cycle puts in the store; without it a finish adds nothing
            slot.count = 2
        }
        return s
    }

    private fun files(): Triple<File, File, File> {
        val dir = Files.createTempDirectory("background").toFile()
        return Triple(File(dir, "game.json"), File(dir, "game.json.tmp"), File(dir, "game.json.bak"))
    }

    @Test
    fun theWatcherSeesAStoreThatFilledWhileTheAppWasInTheBackground() {
        val s = producing()
        val (main, temp, backup) = files()
        Engine.saveTo(main, temp, backup, s)
        val before = WatchStatus.storageUsed(JSONObject(main.readText()))
        assertFalse("the store started full, so the test proves nothing", WatchStatus.isFull(JSONObject(main.readText())))

        // the loop as it runs while he is in another app: tick, and write the save when it changed
        val tally = BackgroundTally()
        var now = start
        var steps = 0
        while (steps < 60 && !WatchStatus.isFull(JSONObject(main.readText()))) {
            now += 1_000L
            val step = BackgroundTick.step(s, now)
            tally.add(step.finished)
            if (step.changed) Engine.saveTo(main, temp, backup, s)
            steps++
        }

        val after = JSONObject(main.readText())
        assertTrue("the save file never advanced while the app was in the background", WatchStatus.storageUsed(after) > before)
        assertTrue("the watcher does not see a store that filled in the background", WatchStatus.isFull(after))
        assertTrue("nothing was tallied for the report", tally.take() > 0)
    }

    @Test
    fun aFrozenSaveWouldHideTheFullStore() {
        // the same run with the save never written, which is what the paused loop did: this is the
        // regression the test above exists for, and it must fail if the loop stops persisting
        val s = producing()
        val (main, temp, backup) = files()
        Engine.saveTo(main, temp, backup, s)
        var now = start
        repeat(30) {
            now += 1_000L
            BackgroundTick.step(s, now)
        }
        assertTrue("the state itself did fill", s.storageUsed() >= s.storageCap)
        assertFalse(
            "a frozen save cannot show a full store, which is why the loop must keep writing it",
            WatchStatus.isFull(JSONObject(main.readText()))
        )
    }

    @Test
    fun aFinishInTheBackgroundIsSaidOnceByTheReport() {
        val s = producing()
        val tally = BackgroundTally()
        var now = start
        repeat(120) {
            now += 1_000L
            tally.add(BackgroundTick.step(s, now).finished)
        }
        val finished = tally.finished
        assertTrue("nothing finished in the background", finished > 0)

        val msg = ResumePath.report(s, now, now - 10 * 60_000L, tally.take())
        assertNotNull("the return said nothing at all", msg)
        assertTrue(
            "the report does not name the cycles that finished in the background: ${msg!!.text()}",
            msg.text().contains(Engine.fmt(finished.toLong())) || msg.text().contains(finished.toString())
        )
        assertEquals("the tally was not spent by the report", 0, tally.finished)

        // the tick that lands right after has nothing left to announce. The slots are put on a long
        // cycle first, so a new finish in that second cannot be mistaken for the same one said twice
        for (slot in s.loc("Farm").slots) {
            slot.start = now
            slot.durSec = 600
        }
        val next = Engine.tickLive(s, now + 1_000L, true)
        assertEquals("the finishes were said a second time by the tick", 0, next?.finished ?: 0)
    }

    @Test
    fun withoutTheTallyTheReportCannotNameThem() {
        // the sensitivity check: the same state, the same return, and no tally, which is what the
        // branch did before this fix
        val s = producing()
        var now = start
        repeat(120) {
            now += 1_000L
            BackgroundTick.step(s, now)
        }
        val msg = ResumePath.report(s, now, now - 10 * 60_000L, 0)
        val claim = Texts.s(R.string.away_finished, 7)
        assertTrue(
            "a report without the tally should not claim finishes: ${msg?.text()}",
            msg == null || !msg.text().contains(claim)
        )
    }

    @Test
    fun aReturnUnderAMinuteSaysNothing() {
        val s = producing()
        val tally = BackgroundTally()
        var now = start
        repeat(20) {
            now += 1_000L
            tally.add(BackgroundTick.step(s, now).finished)
        }
        assertNull("a return of twenty seconds should be silent", ResumePath.report(s, now, now - 20_000L, tally.take()))
    }

    @Test
    fun theBackgroundStepNeverFiresAHouseRule() {
        val s = producing()
        s.keepStoreClear = true
        s.autoRestart = true
        // fill the store so the rule would sell if it could
        repeat(30) { s.storage[Data.productsFor("Farm").first().id] = s.storageCap }
        val gold = s.gold
        var now = start
        repeat(5) {
            now += 1_000L
            BackgroundTick.step(s, now)
        }
        assertEquals("a house rule sold goods while the app was in the background", gold, s.gold)
    }

    @Test
    fun theLoopKeepsTickingAndKeepsSavingInTheBackground() {
        val src = File("src/main/java/com/instinct/craftingkingdom/MainActivity.kt").readText()
        val backgroundBranch = src.substringAfter("if (!AppLifecycle.inForeground) {").substringBefore("continue")
        assertTrue(
            "the loop does not tick in the background, so the watcher's save file stops moving",
            backgroundBranch.contains("BackgroundTick.step(state, now)")
        )
        assertTrue("the background tick never saves", backgroundBranch.contains("persist()"))
        assertTrue("the background tick is not tallied for the report", backgroundBranch.contains("background.add("))
        assertFalse(
            "the background branch speaks",
            backgroundBranch.contains("say(")
        )
        assertTrue(
            "the return does not spend the tally",
            src.contains("ResumePath.report(state, now, state.lastOpenMs, background.take())")
        )
    }
}
