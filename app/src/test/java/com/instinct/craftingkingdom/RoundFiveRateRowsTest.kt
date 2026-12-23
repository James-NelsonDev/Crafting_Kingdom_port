package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.util.Locale

/**
 * Round five, the five rows that spend the rate model.
 *
 * D1: the picker says whether a good pays more or less than the one in the slot.
 * D2: the map says what a site costs in hours of what the factory earns.
 * D3: the boosts list says which of the twenty would change nothing today.
 * P1: the city says when the store will be full.
 * P2: the away report ends with the two times that matter.
 *
 * Every clause is one sentence he can understand on its own, in gold a minute or in minutes, and
 * every one of them is absent when the rate model has no number to give.
 */
class RoundFiveRateRowsTest {

    private val now = 1_000_000_000_000L

    @Before
    fun setUp() {
        // both files: the boosts list is built from the codex's line, which lives in the screens one
        ScreensStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun logs() = Data.productNamed("Logs")!!
    private fun cart() = Data.productNamed("Cart")!!

    private fun allUnlocked(s: GameState): GameState {
        s.recipes.addAll(Data.productsFor("Lumberyard").map { it.id })
        return s
    }

    private fun yard(slot: Int = -1): GameState {
        val s = GameState()
        s.gold = 10_000
        s.locations["Lumberyard"] = LocState(owned = true, slots = mutableListOf(Slot(product = slot)))
        return s
    }

    private fun picker(s: GameState): List<String> =
        pickerRows(s, "Lumberyard", 0, act = { }, navigate = { }).map { it.text }

    private fun rowFor(s: GameState, good: Prod): String =
        picker(s).first { it.startsWith(good.display + ",") }

    // ---- D1: the picker compares the candidate with what the slot makes now ------------------

    @Test
    fun aBetterGoodOnItsRowSaysItPaysMoreThanWhatIsThere() {
        val row = rowFor(allUnlocked(yard(logs().id)), cart())
        assertTrue("the row does not say it pays more: $row", row.contains("more than your Logs"))
        assertTrue("the row does not say what a minute is worth: $row", row.contains("about 105 gold a minute"))
    }

    @Test
    fun aWorseGoodOnItsRowSaysItPaysLess() {
        val row = rowFor(allUnlocked(yard(cart().id)), logs())
        assertTrue("the row does not say it pays less: $row", row.contains("less than your Cart"))
        assertTrue("the row does not say what a minute is worth: $row", row.contains("about 20 gold a minute"))
    }

    @Test
    fun theGoodTheSlotAlreadyHoldsCarriesNoComparisonWithItself() {
        val row = rowFor(allUnlocked(yard(cart().id)), cart())
        assertTrue("it is no longer marked as the chosen one: $row", row.contains("Chosen"))
        assertFalse("it compares the slot's own good with itself: $row", row.contains("than your"))
    }

    @Test
    fun anEmptySlotSaysWhatEachGoodWouldPay() {
        val rows = picker(allUnlocked(yard()))
        val logsRow = rows.first { it.startsWith(logs().display + ",") }
        assertTrue("an empty slot says nothing about what the good pays: $logsRow", logsRow.contains("This pays about 20 gold a minute"))
        assertFalse("an empty slot compares itself with something: $logsRow", logsRow.contains("than your"))
    }

    @Test
    fun aLockedGoodGetsNoRateItCannotEarn() {
        // the picker's locked row is a price to unlock, not a choice, so a rate there would be noise
        val rows = picker(yard())
        val locked = rows.first { it == ProductLine.locked(cart()) }
        assertFalse("a locked good says what it would pay: $locked", locked.contains("gold a minute"))
    }

    @Test
    fun everyPickerRowStillSaysWhatItNeedsAndWhetherItCanRun() {
        // the clause is an addition: nothing the row said before may have gone
        val row = rowFor(allUnlocked(yard(logs().id)), cart())
        assertTrue("the price per unit went: $row", row.contains(Engine.fmt(cart().sale)))
        assertTrue("what it needs went: $row", row.contains("It needs"))
        assertTrue("what it pays a minute is missing: $row", row.contains("gold a minute"))
    }

    // ---- D2: the map says what a site costs in hours of his own income -----------------------

    private fun mapRow(s: GameState, site: String): String =
        mapRows(s, now, act = { }, navigate = { }).map { it.text }
            .first { it.startsWith(Data.siteName(site) + ",") }

    @Test
    fun anUnownedSiteSaysWhatItsPriceIsInHoursOfTheFactory() {
        // the Lumberyard on Logs earns 1,200 an hour and the Farm costs 15,000: twelve and a half
        // hours, which is nearer thirteen
        val row = mapRow(yard(logs().id), "Farm")
        assertTrue("the row does not give the price in hours: $row", row.contains("About 13 hours of what the factory earns"))
        assertTrue("the row lost the price: $row", row.contains("15000 gold"))
    }

    @Test
    fun aPriceHeCanPaySaysTheHoursAndWhatIsLeft() {
        val s = yard(logs().id)
        s.gold = 20_000
        val row = mapRow(s, "Farm")
        assertTrue("what he will have left went: $row", row.contains("leaving 5000"))
        assertTrue("the hours are missing: $row", row.contains("About 13 hours of what the factory earns"))
    }

    @Test
    fun aPriceHeCannotPaySaysTheHoursAndHowShortHeIs() {
        val row = mapRow(yard(logs().id), "Farm")
        assertTrue("how short he is went: $row", row.contains("short by 5000"))
        assertTrue("the hours are missing: $row", row.contains("About 13 hours of what the factory earns"))
    }

    @Test
    fun theJewelerHasAScaleOnItAtLast() {
        val row = mapRow(yard(logs().id), "Jeweler")
        assertTrue("the Jeweler is still a number with nothing behind it: $row", row.contains("About 25000 hours of what the factory earns"))
        assertFalse("the number is abbreviated: $row", Regex("\\d\\s?[MBT]\\b").containsMatchIn(row))
    }

    @Test
    fun withAFactoryThatEarnsNothingTheRowSaysOnlyThePrice() {
        val row = mapRow(GameState(), "Farm")
        assertEquals(Texts.s(R.string.loc_price_short, Data.siteName("Farm"), Engine.fmt(15_000L), "1000", Engine.fmt(14_000L)), row)
        assertFalse("hours were given for a factory that earns nothing: $row", row.contains("hours of what the factory earns"))
    }

    // ---- D3: the boosts list says which of the twenty would change nothing today -------------

    private fun boostRow(s: GameState, id: String): String {
        val b = Data.boosts.first { it.id == id }
        return boostRows(s, now, act = { }, navigate = { }).map { it.text }
            .first { it.startsWith(boostName(id)) }
    }

    @Test
    fun aBoostForASiteHeDoesNotOwnSaysItWouldChangeNothingToday() {
        val row = boostRow(yard(logs().id), "MasterSmelter")
        assertTrue("a Furnace boost on a Lumberyard save says nothing: $row", row.contains("Would change nothing today"))
        assertTrue("the row lost what the boost does: $row", row.contains("faster production"))
    }

    @Test
    fun theLumberyardsOwnRowsDoNotSayIt() {
        val s = yard(logs().id)
        val speed = boostRow(s, "MasterLumberjack")
        val axe = boostRow(s, "SharpenedAxe")
        assertFalse("the Lumberyard's speed boost is marked: $speed", speed.contains("Would change nothing today"))
        assertFalse("a boost for the good he is making is marked: $axe", axe.contains("Would change nothing today"))
    }

    @Test
    fun aBoostForAGoodHeOwnsTheSiteForButMakesNowhereSaysIt() {
        val s = yard(logs().id)
        s.locations["Workshop"] = LocState(owned = true, slots = mutableListOf(Slot()))
        assertTrue(
            "a boost for a good no slot is making says nothing: ${boostRow(s, "Loom")}",
            boostRow(s, "Loom").contains("Would change nothing today")
        )
        assertFalse(
            "the Workshop's own speed boost is marked: ${boostRow(s, "MasterWorker")}",
            boostRow(s, "MasterWorker").contains("Would change nothing today")
        )
    }

    @Test
    fun theFourThatReachTheWholeGameAreNeverMarked() {
        val s = GameState()
        for (b in Data.boosts.filter { it.affectedLocation == "None" && it.affectedProduct == "None" }) {
            assertFalse("${b.id} is marked on an empty game", boostRow(s, b.id).contains("Would change nothing today"))
        }
    }

    @Test
    fun aMarkedRowIsStillAButtonWhenHeCanStartIt() {
        // the marker is a sentence on the row, never a reason to take the row's action away
        val s = yard(logs().id)
        s.locations["Workshop"] = LocState(owned = true, slots = mutableListOf(Slot()))
        val row = boostRows(s, now, act = { }, navigate = { }).first { it.text.startsWith(boostName("Loom")) }
        assertNotNull("the marked row lost its action", row.action)
    }

    // ---- P1: the store row says when it will be full -----------------------------------------

    private fun producing(slots: Int, automationMinutes: Int = 0): GameState {
        val s = GameState()
        s.storageCap = 1_000
        s.storage[logs().id] = 100
        s.locations["Lumberyard"] = LocState(
            owned = true,
            slots = MutableList(slots) {
                Slot(product = logs().id, start = now - 1_000L, durSec = 3, autoUntil = now + automationMinutes * 60_000L)
            }
        )
        return s
    }

    private fun storageRow(s: GameState): String =
        cityRows(s, act = { }, navigate = { }, setAmount = { }).map { it.text }
            .first { it.startsWith(Texts.s(R.string.city_storage).substringBefore("%")) }

    @Test
    fun theStoreRowSaysWhenItWillBeFull() {
        // 900 of room, two slots at 1,200 a unit-hour: twenty-two and a half minutes, said as 23
        val row = storageRow(producing(2))
        assertTrue("the store row does not say when it fills: $row", row.contains("full in about 23 minutes"))
    }

    @Test
    fun theStoreRowKeepsEveryNumberItAlreadySaid() {
        val row = storageRow(producing(2))
        assertTrue("what is used went: $row", row.contains("100 of 1000 used"))
        assertTrue("what is free went: $row", row.contains("900 free"))
    }

    @Test
    fun withNothingProducingTheClauseIsGone() {
        val s = producing(2)
        for (slot in s.locations["Lumberyard"]!!.slots) slot.start = 0L
        val row = storageRow(s)
        assertEquals(Texts.s(R.string.city_storage, "100", "1000", "900"), row)
        assertFalse("a store nothing is filling still has a fill time: $row", row.contains("full in"))
    }

    @Test
    fun aStoreAlreadyFullSaysNothingAboutFilling() {
        val s = producing(2)
        s.storage[logs().id] = 1_000
        val row = storageRow(s)
        assertFalse("a full store says when it will be full: $row", row.contains("full in"))
        assertTrue("the row lost the store: $row", row.contains("0 free"))
    }

    // ---- P2: the away report ends with the two times that matter -----------------------------

    @Test
    fun theAwayReportEndsWithTheStoreFillingAndTheFirstAutomationEnding() {
        val s = producing(2, automationMinutes = 6)
        val report = AwayReport.build(s, now, now - 3_600_000L, finished = 0)!!.text()
        assertTrue("the report does not say when the store fills: $report", report.contains("The store fills in about 23 minutes."))
        assertTrue("the report does not say when the automation ends: $report", report.contains("The first automation ends in 6 minutes."))
        assertTrue("the two times are not at the end: $report", report.endsWith("The first automation ends in 6 minutes."))
    }

    @Test
    fun theReportStillSaysWhatHappenedWhileHeWasAway() {
        val s = producing(2, automationMinutes = 6)
        val report = AwayReport.build(s, now, now - 3_600_000L, finished = 2)!!.text()
        assertTrue("what happened while he was away went: $report", report.contains("2 finished"))
        assertTrue("the store he came back to went: $report", report.contains("100 in the store"))
        assertTrue("the automation count went: $report", report.contains("2 still automated"))
    }

    @Test
    fun withNoAutomationAndNothingProducingTheReportEndsWhereItDid() {
        val s = GameState()
        s.storageCap = 1_000
        s.storage[logs().id] = 100
        val report = AwayReport.build(s, now, now - 3_600_000L, finished = 2)!!.text()
        assertTrue("what happened while he was away went: $report", report.contains("100 in the store, worth 100"))
        assertTrue("the finished count went: $report", report.contains("2 finished"))
        assertFalse("a report with no automation and no production still gives times: $report", report.contains("The store fills"))
        assertFalse("an automation nothing is running still got a time: $report", report.contains("The first automation"))
    }

    @Test
    fun oneOfTheTwoTimesAloneStillEndsTheReport() {
        // an automation running with nothing producing: only its own time exists
        val s = GameState()
        s.storageCap = 1_000
        s.storage[logs().id] = 100
        s.locations["Lumberyard"] = LocState(
            owned = true,
            slots = mutableListOf(Slot(product = logs().id, start = 0L, durSec = 3, autoUntil = now + 6 * 60_000L))
        )
        val report = AwayReport.build(s, now, now - 3_600_000L, finished = 0)!!.text()
        assertTrue("the automation's time is missing: $report", report.contains("The first automation ends in 6 minutes."))
        assertFalse("a store nothing is filling got a fill time: $report", report.contains("The store fills"))
    }

    // ---- both languages, and no placeholders left -------------------------------------------

    @Test
    fun everyNewClauseFormatsInIndonesian() {
        val idn = ScreensStrings.load("src/main/res/values-in/strings.xml")
        val keys = listOf(
            "loc_price_have_hours",
            "loc_price_short_hours",
            "map_hours_many",
            "picker_rate_more",
            "picker_rate_less",
            "picker_rate_same",
            "picker_rate_only",
            "rate_per_minute",
            "city_storage_full_in",
            "away_report_times",
            "away_store_fills",
            "away_first_automation_ends"
        )
        for (key in keys) {
            val raw = idn[key]
            assertNotNull("Indonesian is missing $key", raw)
            val slots = Regex("%(\\d+)\\$([sd])").findAll(raw!!)
                .map { it.groupValues[1].toInt() to it.groupValues[2] }.toList()
            val args = Array(slots.maxOf { it.first }) { i ->
                val t = slots.firstOrNull { it.first == i + 1 }?.second ?: "s"
                if (t == "d") 7 else "tujuh"
            }
            val text = String.format(Locale("in", "ID"), raw, *args)
            assertFalse("$key still has a placeholder after formatting: $text", text.contains("%"))
            assertFalse("$key says nothing", text.isBlank())
        }
    }

    @Test
    fun theIndonesianRowsAreTheOnesTheGameWouldSay() {
        // the same rows in Indonesian, so a marker or a comparison cannot exist in one language only
        Texts.installResolver { id, args ->
            val raw = ScreensStrings.load("src/main/res/values-in/strings.xml")[idName(id)] ?: ""
            if (args.isEmpty()) raw else String.format(Locale("in", "ID"), raw, *args)
        }
        val s = allUnlocked(yard(logs().id))
        val row = rowFor(s, cart())
        assertTrue("the Indonesian picker row does not compare: $row", row.contains("lebih banyak daripada"))
        assertTrue("the Indonesian row does not say it is yours: $row", row.contains("milikmu"))
        assertTrue("the Indonesian row does not say what a minute is worth: $row", row.contains("emas per menit"))
        ScreensStrings.install()
    }

    private fun idName(id: Int): String =
        R.string::class.java.fields.first { it.type == Int::class.javaPrimitiveType && it.getInt(null) == id }.name
}
