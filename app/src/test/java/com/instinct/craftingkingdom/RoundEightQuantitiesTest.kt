package com.instinct.craftingkingdom

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.util.Locale

/**
 * Round eight, the quantities: a count of one is one thing everywhere he hears one, and a minute
 * that has not run out is a minute.
 *
 * Round seven built [Counts] and a plural resource, and three rows went on writing their own noun
 * after a count: a site he had just bought said "Yours, 1 slots" in the codex, and every site with
 * a single slot said "1 slots" in its header and in the message that answers a tap. Four more rows
 * said how long an automation or a boost had left, and all four worked the minutes out with a
 * truncating division, so a boost in its last minute said "0 minutes left" and one just inside its
 * second minute said "1 minutes left".
 *
 * Every count here is rendered through the builder that shows it, at one and at zero, so a row that
 * writes its own noun fails rather than passing on a string nobody reads. The minute rows cannot all
 * be driven to one minute through the engine, because automation starts at ten minutes, so the
 * strings themselves are checked for a noun of their own and the engine's own messages are checked
 * for the call that counts them.
 */
class RoundEightQuantitiesTest {

    private val now = 1_000_000_000_000L
    private val main = "src/main/java/com/instinct/craftingkingdom/"

    @Before
    fun setUp() {
        // the codex rows live in strings_screens.xml, so both resource files are read
        ScreensStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    /** the other tests in this JVM read English, so the language is put back after every one */
    @After
    fun tearDown() {
        ScreensStrings.install()
    }

    /** the Lumberyard, bought, with exactly [slots] slots on it */
    private fun owned(slots: Int): GameState {
        val s = GameState()
        s.gold = 10_000_000L
        Engine.openLocation(s, "Lumberyard")
        val st = s.loc("Lumberyard")
        while (st.slots.size < slots) st.slots.add(Slot())
        while (st.slots.size > slots) st.slots.removeAt(st.slots.size - 1)
        return s
    }

    private fun siteHeader(s: GameState): String =
        locationRows(s, "Lumberyard", now, { }, { }).first().text

    private fun assertOneOf(thing: String, line: String) {
        assertTrue("the line does not say one $thing: $line", line.contains("1 $thing"))
        assertFalse("the line says a plural for one: $line", line.contains("1 ${thing}s"))
    }

    /** the slot rows keep their word order: "1 more minute", never "1 more minutes" */
    private fun assertOneMore(thing: String, line: String) {
        assertTrue("the line does not say one more $thing: $line", line.contains("1 more $thing"))
        assertFalse("the line says a plural for one: $line", line.contains("1 more ${thing}s"))
    }

    // ---- R8-Q1: the counts of one ----------------------------------------------------------

    @Test
    fun theSiteHeaderSaysOneSlot() {
        assertOneOf("slot", siteHeader(owned(1)))
    }

    @Test
    fun theSiteHeaderStillCountsPastOneAndAtZero() {
        assertTrue(siteHeader(owned(3)), siteHeader(owned(3)).contains("3 slots"))
        assertTrue("zero slots went missing", siteHeader(owned(0)).contains("0 slots"))
    }

    @Test
    fun arrivingAtASiteSaysOneSlot() {
        assertOneOf("slot", Engine.openLocation(owned(1), "Lumberyard").text())
    }

    @Test
    fun arrivingAtASiteWithNoSlotsSaysNone() {
        assertTrue(Engine.openLocation(owned(0), "Lumberyard").text().contains("0 slots"))
    }

    @Test
    fun buyingASiteSaysHowManySlotsItHas() {
        val s = GameState()
        s.gold = 10_000_000L
        assertOneOf("slot", Engine.openLocation(s, "Lumberyard").text())
    }

    @Test
    fun theCodexSaysOneSlotForASiteHeOwns() {
        assertOneOf("slot", Codex.siteLine(owned(1), Data.location("Lumberyard")!!))
    }

    @Test
    fun theCodexStillCountsPastOneAndAtZero() {
        assertTrue(Codex.siteLine(owned(3), Data.location("Lumberyard")!!).contains("3 slots"))
        assertTrue(Codex.siteLine(owned(0), Data.location("Lumberyard")!!).contains("0 slots"))
    }

    @Test
    fun theAutomationMessagesCountTheirMinutes() {
        // automation starts at ten minutes, so the engine cannot say one through this row; the
        // strings are proved instead, and the engine is proved to pass them through Counts
        val bought = Texts.s(R.string.automation_bought, 1, "1,000", Counts.minutes(1))
        assertOneOf("minute", bought)
        val restarted = Texts.s(R.string.automation_restarted, 1, Counts.minutes(1))
        assertOneOf("minute", restarted)
        val game = File(main + "Game.kt").readText()
        assertEquals("both automation messages count their minutes", 2, Regex("Counts\\.minutes\\(minutes\\)").findAll(game).count())
        assertTrue("the engine no longer counts the automation minutes", game.contains("R.string.automation_restarted, listOf(slotIndex + 1, Counts.minutes(minutes))"))
    }

    @Test
    fun theCodexAutomationMinutesAreCountedToo() {
        val line = Texts.s(
            R.string.codex_site_owned, "Lumberyard", "The forest.", "Logs",
            Counts.slots(1), "1,000", "200", Counts.minutes(1)
        )
        assertOneOf("slot", line)
        assertOneOf("minute", line)
        assertTrue(File(main + "Codex.kt").readText().contains("Counts.minutes(s.automationMinutesAt("))
    }

    @Test
    fun everyCountedRowTakesItsNounFromThePluralFile() {
        // a row that writes its own noun after the count cannot say one; these are the five rows
        // that say how long something has left, and in neither language may they name the unit
        val en = ScreensStrings.english()
        val idn = ScreensStrings.indonesian()
        for (key in listOf(
            "boost_slot_active", "boost_slot_active_effect", "slot_idle_automated",
            "slot_producing_automated", "slot_producing_automated_many"
        )) {
            assertFalse("$key writes its own minute in English: ${en[key]}", en[key]!!.contains("minute"))
            assertFalse("$key writes its own minute in Indonesian: ${idn[key]}", idn[key]!!.contains("menit"))
        }
        for (key in listOf("screen_header", "location_here")) {
            assertFalse("$key writes its own slot in English", en[key]!!.contains("slot"))
            assertFalse("$key writes its own slot in Indonesian", idn[key]!!.contains("slot"))
        }
    }

    // ---- R8-Q2: the minute that has not run out ---------------------------------------------

    private fun boost(msLeft: Long): BoostSlot {
        val b = Data.boosts.first { it.rewardType == "SalesPrice" }
        return BoostSlot(boostId = b.id, startedAt = now, expiresAt = now + msLeft)
    }

    @Test
    fun aBoostInItsLastMinuteSaysOneMinute() {
        assertOneOf("minute", BoostLine.active(GameState(), 1, boost(30_000L), now))
    }

    @Test
    fun aBoostJustInsideItsSecondMinuteSaysTwo() {
        val line = BoostLine.active(GameState(), 1, boost(61_000L), now)
        assertTrue("a minute and a second is not two minutes: $line", line.contains("2 minutes"))
    }

    @Test
    fun aBoostWithNineMinutesLeftSaysNine() {
        assertTrue(BoostLine.active(GameState(), 1, boost(9 * 60_000L), now).contains("9 minutes"))
    }

    @Test
    fun aBoostThatHasRunOutSaysNoneLeft() {
        val line = BoostLine.active(GameState(), 1, boost(-1L), now)
        assertTrue("a negative minute leaked: $line", line.contains("0 minutes"))
        assertFalse(line, line.contains("-"))
    }

    @Test
    fun anIdleAutomatedSlotInItsLastMinuteSaysOneMinute() {
        val s = owned(1)
        val slot = s.loc("Lumberyard").slots[0]
        slot.product = Data.productNamed("Logs")!!.id
        slot.automationOwned = true
        slot.autoUntil = now + 30_000L
        val row = locationRows(s, "Lumberyard", now, { }, { }).first { it.text.startsWith("Slot 1,") }.text
        assertOneMore("minute", row)
    }

    @Test
    fun aProducingAutomatedSlotInItsLastMinuteSaysOneMinute() {
        val s = owned(1)
        val slot = s.loc("Lumberyard").slots[0]
        slot.product = Data.productNamed("Logs")!!.id
        slot.start = now - 1_000L
        slot.durSec = 5
        slot.automationOwned = true
        slot.autoUntil = now + 30_000L
        val row = locationRows(s, "Lumberyard", now, { }, { }).first { it.text.startsWith("Slot 1,") }.text
        assertOneMore("minute", row)
        assertTrue("the row stopped saying what it is producing: $row", row.contains("producing"))
    }

    @Test
    fun aSlotMakingTwoAtOnceInItsLastMinuteAlsoSaysOneMinute() {
        val logs = Data.productNamed("Logs")!!
        val row = SlotLine.producing(1, logs, 5L, units = 2, autoMsLeft = 30_000L)
        assertOneMore("minute", row)
        assertTrue("the output is gone: $row", row.contains("2 each cycle"))
    }

    @Test
    fun theHelperIsTheOnlyPlaceAMinuteIsRounded() {
        // the defect was a second copy of the arithmetic; a division by a minute anywhere else in
        // the game is how it comes back
        val offenders = File(main).listFiles()!!.filter { it.extension == "kt" }.filter { f ->
            f.name != "Minutes.kt" && f.name != "Durations.kt" &&
                Regex("/\\s*60_?000").containsMatchIn(f.readText())
        }.map { it.name }
        assertTrue("a row rounds its own minutes again: $offenders", offenders.isEmpty())
    }

    @Test
    fun everyMinuteRowCallsTheHelper() {
        for (file in listOf("BoostLine.kt", "SlotLine.kt", "MainActivity.kt")) {
            assertTrue("$file does not use Minutes", File(main + file).readText().contains("Minutes.left"))
        }
    }

    // ---- the same in Indonesian --------------------------------------------------------------

    /** the tests have no Android resources, so Indonesian is read from the files the app ships */
    private fun useIndonesian() {
        val byName = ScreensStrings.indonesian()
        val ids = mutableMapOf<Int, String>()
        for (f in R.string::class.java.fields) {
            if (f.type != Int::class.javaPrimitiveType) continue
            ids[f.getInt(null)] = byName[f.name] ?: continue
        }
        Texts.installResolver { id, args ->
            val raw = ids[id] ?: ""
            if (args.isEmpty()) raw else String.format(Locale.US, raw, *args)
        }
        val plurals = PluralStrings.load("src/main/res/values-in/plurals.xml")
        Texts.installPluralResolver { id, n ->
            val forms = plurals[id] ?: return@installPluralResolver ""
            String.format(Locale.US, forms["one"] ?: forms["other"] ?: "", n)
        }
    }

    @Test
    fun indonesianSaysOneSlotAndOneMinuteTheSameWay() {
        useIndonesian()
        // Indonesian does not inflect, so one and many read the same; what this proves is that the
        // noun still comes from the plural file rather than from the row
        assertEquals("Pengolahan kayu. 1 slot.", siteHeader(owned(1)))
        assertEquals("Pengolahan kayu. 0 slot.", siteHeader(owned(0)))
        assertTrue(Engine.openLocation(owned(1), "Lumberyard").text().contains("1 slot."))
        assertTrue(Codex.siteLine(owned(1), Data.location("Lumberyard")!!).contains("1 slot."))
        assertTrue(BoostLine.active(GameState(), 1, boost(30_000L), now).contains("1 menit lagi"))
        assertTrue(BoostLine.active(GameState(), 1, boost(9 * 60_000L), now).contains("9 menit lagi"))
    }

    @Test
    fun indonesianSaysAnAutomatedSlotsLastMinuteAsOne() {
        useIndonesian()
        val s = owned(1)
        val slot = s.loc("Lumberyard").slots[0]
        slot.product = Data.productNamed("Logs")!!.id
        slot.automationOwned = true
        slot.autoUntil = now + 30_000L
        val row = locationRows(s, "Lumberyard", now, { }, { }).first { it.text.startsWith("Slot 1,") }.text
        assertTrue("the last minute is not one: $row", row.contains("1 menit lagi"))
        assertFalse("it says no minutes while it is still running: $row", row.contains("0 menit"))
    }
}
