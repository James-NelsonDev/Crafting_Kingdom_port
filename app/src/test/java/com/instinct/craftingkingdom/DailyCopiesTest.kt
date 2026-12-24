package com.instinct.craftingkingdom

import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.time.LocalDate
import java.time.ZoneId

/**
 * The copies of the save: one for each day the game is opened, seven kept, and going back to one.
 *
 * Two of these tests are the row's own conditions rather than the feature: the copy is taken
 * before anything has written over the file, and a day that could not be copied is still claimed,
 * so a copy is never taken of a file this build has already touched.
 */
class DailyCopiesTest {

    private lateinit var root: File
    private lateinit var main: File
    private lateinit var dir: File

    private val zone: ZoneId = ZoneId.of("Asia/Kuala_Lumpur")

    /** 24 Dec 2026, 10:00 in his own time zone */
    private val now = 1_798_072_800_000L

    @Before
    fun setUp() {
        TestStrings.install()
        root = Files.createTempDirectory("ck-copies").toFile()
        main = File(root, "game.json")
        dir = Engine.copiesDir(root)
    }

    @After
    fun tearDown() {
        root.deleteRecursively()
    }

    private fun writeSave(gold: Long, round: Int = 0, estate: Int = 0, version: Int? = null): GameState {
        val s = GameState()
        s.gold = gold
        s.ascensions = round
        s.estateLevelsBuilt = estate
        s.estateLevel = estate
        val o = s.toJson()
        if (version != null) o.put("version", version)
        main.writeText(o.toString())
        return s
    }

    private fun day(offset: Int): Long = now + offset * 86_400_000L

    // ---- one copy a day, and never a second ---------------------------------------------------

    @Test
    fun theFirstOpenOfADayCopiesTheSave() {
        writeSave(4_200L)
        val made = Engine.snapshot(main, dir, now, zone)
        assertNotNull("the first open of a day made no copy", made)
        assertEquals("save-2026-12-24.json", made!!.name)
        assertEquals("the copy is not the save it copied", main.readText(), made.readText())
    }

    @Test
    fun aSecondOpenOnTheSameDayCopiesNothing() {
        writeSave(4_200L)
        assertNotNull(Engine.snapshot(main, dir, now, zone))
        // the round moved on, and a second open must not take that as the day's copy
        writeSave(9_000L)
        assertNull("a second open the same day took another copy", Engine.snapshot(main, dir, now + 3_600_000L, zone))
        val copies = Engine.snapshots(dir)
        assertEquals(1, copies.size)
        assertEquals("the day's copy was rewritten by the later open", 4_200L, copies[0].gold)
    }

    @Test
    fun everyNewDayGetsItsOwnCopy() {
        writeSave(100L)
        Engine.snapshot(main, dir, day(0), zone)
        writeSave(200L)
        Engine.snapshot(main, dir, day(1), zone)
        writeSave(300L)
        Engine.snapshot(main, dir, day(2), zone)
        val copies = Engine.snapshots(dir)
        assertEquals(3, copies.size)
        assertEquals(listOf("2026-12-26", "2026-12-25", "2026-12-24"), copies.map { it.day })
        assertEquals(listOf(300L, 200L, 100L), copies.map { it.gold })
    }

    @Test
    fun onlyTheLastSevenAreKept() {
        for (i in 0 until 10) {
            writeSave(1_000L + i)
            Engine.snapshot(main, dir, day(i), zone)
        }
        val copies = Engine.snapshots(dir)
        assertEquals("ten days did not leave seven copies", Engine.COPIES_KEPT, copies.size)
        assertEquals("2027-01-02", copies.first().day)
        assertEquals("2026-12-27", copies.last().day)
        assertFalse("the oldest copy is still there", File(dir, "save-2026-12-24.json").exists())
    }

    // ---- the two conditions that make it safe -------------------------------------------------

    @Test
    fun theCopyIsTheFileBeforeThisBuildWritesIt() {
        // a save in an older shape, exactly as the last build left it
        writeSave(777L, version = 4)
        val made = Engine.snapshot(main, dir, now, zone)
        assertNotNull(made)
        // the build then loads it, migrates it and writes its own save over the top
        val loaded = Engine.loadFrom(main, File(root, "game.json.bak")) { }
        Engine.saveTo(main, File(root, "game.json.tmp"), File(root, "game.json.bak"), loaded.state)
        assertEquals("the game did not write its own save", GameState.SAVE_VERSION, JSONObject(main.readText()).getInt("version"))
        // and the copy is still the round as it was, not the one this build wrote
        val kept = JSONObject(made!!.readText())
        assertEquals("the copy was taken after the migration wrote", 4, kept.getInt("version"))
        assertEquals(777L, kept.getLong("gold"))
    }

    @Test
    fun anUnreadableSaveIsNotCopiedAndTheDayIsStillClaimed() {
        main.writeText("this is not a save")
        assertNull(Engine.snapshot(main, dir, now, zone))
        assertTrue("an unreadable save took one of the seven places", Engine.snapshots(dir).isEmpty())
        // the game then recovers the round and writes over the file; the same day must not copy that
        writeSave(5_000L)
        assertNull("a copy was taken of a file this build had already written", Engine.snapshot(main, dir, now + 60_000L, zone))
        assertTrue(Engine.snapshots(dir).isEmpty())
    }

    @Test
    fun theDayIsThePhonesDayAndNotUtc() {
        // half past eleven at night on the 24th in Kuala Lumpur is already the 25th in UTC, and
        // 23:30 UTC on the 23rd is half past seven in the morning of the 24th here
        val lateEvening = LocalDate.of(2026, 12, 24).atTime(23, 30).atZone(zone).toInstant().toEpochMilli()
        assertEquals("2026-12-24", Engine.dayOf(lateEvening, zone))
        assertEquals("2026-12-24", Engine.dayOf(lateEvening, ZoneId.of("UTC")))
        val utcNight = LocalDate.of(2026, 12, 23).atTime(23, 30).atZone(ZoneId.of("UTC")).toInstant().toEpochMilli()
        assertEquals("2026-12-23", Engine.dayOf(utcNight, ZoneId.of("UTC")))
        assertEquals("2026-12-24", Engine.dayOf(utcNight, zone))
    }

    // ---- what the screen is given -------------------------------------------------------------

    @Test
    fun theScreenIsGivenEachCopyWithWhatItHeldNewestFirst() {
        writeSave(1_000L, round = 0, estate = 0)
        Engine.snapshot(main, dir, day(0), zone)
        writeSave(2_500_000L, round = 2, estate = 4)
        Engine.snapshot(main, dir, day(1), zone)
        val copies = Engine.snapshots(dir)
        assertEquals("2026-12-25", copies[0].day)
        assertEquals(3, copies[0].round)
        assertEquals(2_500_000L, copies[0].gold)
        assertEquals(4, copies[0].estateLevel)
        assertNull(copies[0].problem)
        assertEquals(1, copies[1].round)
        assertEquals(0, copies[1].estateLevel)
    }

    @Test
    fun aCopyFromANewerBuildIsListedAndSaysWhyItCannotBeOpened() {
        writeSave(50L, version = GameState.SAVE_VERSION + 1)
        Engine.snapshot(main, dir, now, zone)
        val copies = Engine.snapshots(dir)
        assertEquals(1, copies.size)
        assertEquals(Engine.CopyProblem.Newer, copies[0].problem)
        val back = Engine.restore(copies[0].file)
        assertNull("a newer build's copy was opened", back.state)
        assertEquals(Engine.CopyProblem.Newer, back.problem)
    }

    @Test
    fun aCopyThatCannotBeReadIsListedWithItsReason() {
        File(dir, Engine.copyName("2026-12-24")).apply { parentFile?.mkdirs(); writeText("not a save either") }
        val copies = Engine.snapshots(dir)
        assertEquals(1, copies.size)
        assertEquals(Engine.CopyProblem.Unreadable, copies[0].problem)
        assertNull(Engine.restore(copies[0].file).state)
    }

    // ---- going back --------------------------------------------------------------------------

    @Test
    fun restoringGivesTheRoundBackAndWritesNothingItself() {
        val before = writeSave(3_000L, round = 1, estate = 2)
        val made = Engine.snapshot(main, dir, now, zone)!!
        // the round he is in now, after a bad afternoon
        writeSave(9L, round = 1, estate = 2)
        val today = main.readText()
        val back = Engine.restore(made)
        assertNotNull(back.state)
        assertEquals(3_000L, back.state!!.gold)
        assertEquals(1, back.state!!.ascensions)
        assertEquals(2, back.state!!.estateLevel)
        assertEquals("restoring wrote the file itself, behind the writer's back", today, main.readText())
        assertEquals("the copy was consumed", 3_000L, JSONObject(made.readText()).getLong("gold"))
        assertEquals(before.gold, back.state!!.gold)
    }

    @Test
    fun theCopyIsTakenBeforeAnythingLoadsTheSave() {
        // the condition the row is built on is an ordering in the activity, so it is read there:
        // the copy has to come before the load, the migration and the first write
        val src = File("src/main/java/com/instinct/craftingkingdom/MainActivity.kt").readText()
        val copy = src.indexOf("Engine.snapshot(")
        val load = src.indexOf("Engine.load(")
        val versionCopy = src.indexOf("Engine.backupForVersion(")
        assertTrue("the copy is not taken at all", copy > 0)
        assertTrue("the copy is taken after the save is loaded", copy < load)
        assertTrue("the copy is taken after the per-version copy", copy < versionCopy)
    }

    @Test
    fun aFreshInstallHasNothingToCopyAndSaysSo() {
        assertNull("a game that has never been played made a copy of nothing", Engine.snapshot(main, dir, now, zone))
        assertTrue(Engine.snapshots(dir).isEmpty())
    }
}
