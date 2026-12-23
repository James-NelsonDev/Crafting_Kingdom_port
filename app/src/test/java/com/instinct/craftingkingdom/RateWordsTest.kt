package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The rate model's arithmetic as the words it turns into: which way a comparison goes, when a
 * question has no number and therefore no sentence, and the three figures the store row, the map
 * row and the away report divide by.
 *
 * Nothing here goes through a screen: this is the part that is not formatting.
 */
class RateWordsTest {

    private val now = 1_000_000_000_000L

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun logs() = Data.productNamed("Logs")!!
    private fun cart() = Data.productNamed("Cart")!!

    /** the Lumberyard he owns, with one slot on the good given, or empty when it is -1 */
    private fun yard(slot: Int = -1): GameState {
        val s = GameState()
        s.gold = 10_000
        s.locations["Lumberyard"] = LocState(owned = true, slots = mutableListOf(Slot(product = slot)))
        return s
    }

    /** every good the Lumberyard makes is unlocked, so a picker row is a row he can choose */
    private fun allUnlocked(s: GameState): GameState {
        s.recipes.addAll(Data.productsFor("Lumberyard").map { it.id })
        return s
    }

    // ---- D1: the picker's comparison ---------------------------------------------------------

    @Test
    fun aBetterGoodSaysItPaysMoreThanWhatIsThere() {
        val s = allUnlocked(yard(logs().id))
        val clause = RateWords.comparison(s, "Lumberyard", 0, cart())!!
        assertTrue("it does not name the good in the slot: $clause", clause.contains("more than your Logs"))
        assertTrue("it does not say what it pays: $clause", clause.contains("about 105 gold a minute"))
    }

    @Test
    fun aWorseGoodSaysItPaysLess() {
        val s = allUnlocked(yard(cart().id))
        val clause = RateWords.comparison(s, "Lumberyard", 0, logs())!!
        assertTrue("it does not name the good in the slot: $clause", clause.contains("less than your Cart"))
        assertTrue("it does not say what it pays: $clause", clause.contains("about 20 gold a minute"))
    }

    @Test
    fun theSameGoodInTheSameSlotSaysTheSame() {
        val s = allUnlocked(yard(logs().id))
        val clause = RateWords.comparison(s, "Lumberyard", 0, logs())!!
        assertTrue("it does not say the two are level: $clause", clause.contains("the same as your Logs"))
    }

    @Test
    fun anEmptySlotSaysWhatTheGoodPaysAndComparesItWithNothing() {
        val s = allUnlocked(yard())
        val clause = RateWords.comparison(s, "Lumberyard", 0, logs())!!
        assertEquals(Texts.s(R.string.picker_rate_only, Texts.s(R.string.rate_per_minute, "20")), clause)
        assertFalse("an empty slot is still compared with something: $clause", clause.contains("than your"))
    }

    @Test
    fun aSlotHeDoesNotOwnHasNoComparisonToMake() {
        assertNull(RateWords.comparison(GameState(), "Lumberyard", 0, logs()))
    }

    @Test
    fun aSlotPastTheEndOfTheSiteHasNoComparisonToMake() {
        assertNull(RateWords.comparison(yard(), "Lumberyard", 4, logs()))
    }

    @Test
    fun aGoodMadeSomewhereElseHasNoComparisonToMake() {
        // a wrong call: the picker only ever offers the goods the site makes
        assertNull(RateWords.comparison(yard(), "Lumberyard", 0, Data.productNamed("Cheese")!!))
    }

    @Test
    fun aRateUnderOneGoldAMinuteIsSaidAsSuchAndNotAsZero() {
        val clause = RateWords.perMinute(Rate.Earns(30L))
        assertEquals(Texts.s(R.string.rate_under_a_minute), clause)
        assertFalse("a real zero is written as a number: $clause", clause.contains("0"))
    }

    // ---- D2: what a site costs in hours of his own income ------------------------------------

    @Test
    fun aSitePriceIsHoursOfWhatTheFactoryEarns() {
        val s = yard(logs().id)
        val price = Data.location("Farm")!!.unlock
        val income = (Rates.factory(s) as Rate.Earns).perHour
        val hours = (price + income / 2L) / income
        assertEquals(Texts.s(R.string.map_hours_many, Engine.fmt(hours)), RateWords.siteHours(s, price))
    }

    @Test
    fun theNumberIsTheOneTheArithmeticGivesAndNotARoundedGuess() {
        // the Lumberyard on Logs earns 1,200 an hour, and the Farm is 15,000: twelve and a half
        // hours, which is nearer thirteen than twelve
        val s = yard(logs().id)
        assertEquals(1200L, (Rates.factory(s) as Rate.Earns).perHour)
        assertEquals(Texts.s(R.string.map_hours_many, "13"), RateWords.siteHours(s, 15_000L))
    }

    @Test
    fun aPriceUnderAnHourOfIncomeSaysLessThanAnHour() {
        val s = yard(logs().id)
        assertEquals(Texts.s(R.string.map_hours_under), RateWords.siteHours(s, 500L))
    }

    @Test
    fun exactlyOneHourSaysOneHour() {
        val s = yard(logs().id)
        assertEquals(Texts.s(R.string.map_hours_one), RateWords.siteHours(s, 1_200L))
    }

    @Test
    fun aFactoryThatEarnsNothingHasNoHoursToGive() {
        // no site of his makes anything the city will buy, which is Rate.NothingEarning's own case
        assertNull(RateWords.siteHours(GameState(), 15_000L))
    }

    // ---- P1 and P2: the store filling, the first automation ending ---------------------------

    /** the store part full, with one slot producing and one that has stopped */
    private fun producing(automationMinutes: Int = 0): GameState {
        val s = GameState()
        s.storageCap = 1_000
        s.storage[logs().id] = 100
        s.locations["Lumberyard"] = LocState(
            owned = true,
            slots = mutableListOf(
                Slot(product = logs().id, start = now - 1_000L, durSec = 3, autoUntil = now + automationMinutes * 60_000L),
                Slot(product = logs().id, start = 0L, durSec = 3)
            )
        )
        return s
    }

    @Test
    fun theStoreFillsInRoomTimesSixtyOverWhatTheSlotsTurnOut() {
        val s = producing()
        // 900 of room against the one slot that is producing: 54,000 units wanted, 1,200 an hour,
        // and the slot that has stopped is not counted
        assertEquals(1_200L, Rates.unitsPerHour(s))
        assertEquals("45 minutes", RateWords.storeFillPhrase(s))
    }

    @Test
    fun aStoreWithNothingProducingHasNoFillTime() {
        val s = producing()
        for (slot in s.locations["Lumberyard"]!!.slots) slot.start = 0L
        assertNull(RateWords.storeFillPhrase(s))
    }

    @Test
    fun aStoreAlreadyFullHasNoFillTime() {
        val s = producing()
        s.storage[logs().id] = 1_000
        assertNull(RateWords.storeFillPhrase(s))
    }

    @Test
    fun theFillTimeIsRoundedUpSoItNeverPromisesTheStoreEarly() {
        val s = producing()
        // 101 of room against 1,200 an hour is five and a little minutes, which is said as six
        s.storageCap = 201
        assertEquals("6 minutes", RateWords.storeFillPhrase(s))
    }

    @Test
    fun theFirstAutomationIsTheOneThatEndsSoonest() {
        val s = producing(automationMinutes = 6)
        val second = Slot(product = logs().id, start = now - 1_000L, durSec = 3, autoUntil = now + 40 * 60_000L)
        s.locations["Lumberyard"]!!.slots.add(second)
        assertEquals("6 minutes", RateWords.firstAutomationEnd(s, now))
    }

    @Test
    fun anAutomationThatHasAlreadyEndedIsNotTheNextOne() {
        val s = producing(automationMinutes = 0)
        s.locations["Lumberyard"]!!.slots[0].autoUntil = now - 1_000L
        assertNull(RateWords.firstAutomationEnd(s, now))
    }

    // ---- D3: which of the twenty would change nothing today ---------------------------------

    private fun boost(id: String) = Data.boosts.first { it.id == id }

    @Test
    fun aBoostForASiteHeDoesNotOwnChangesNothing() {
        val s = yard(logs().id)
        assertTrue(Engine.boostDoesNothing(s, boost("MasterSmelter")))
    }

    @Test
    fun aBoostForASiteHeOwnsChangesSomething() {
        val s = yard(logs().id)
        assertFalse(Engine.boostDoesNothing(s, boost("MasterLumberjack")))
    }

    @Test
    fun aBoostForAGoodNoSlotIsMakingChangesNothing() {
        val s = yard(logs().id)
        s.locations["Workshop"] = LocState(owned = true, slots = mutableListOf(Slot()))
        assertTrue("a boost for a good no slot makes is not marked", Engine.boostDoesNothing(s, boost("Loom")))
        assertFalse("the site's own boost is marked", Engine.boostDoesNothing(s, boost("MasterWorker")))
    }

    @Test
    fun aBoostForAGoodOneSlotIsMakingChangesSomething() {
        val s = yard(logs().id)
        assertFalse(Engine.boostDoesNothing(s, boost("SharpenedAxe")))
    }

    @Test
    fun aBoostThatNamesNothingReachesTheWholeGameAndIsNeverMarked() {
        val s = GameState()
        for (b in Data.boosts.filter { it.affectedLocation == "None" && it.affectedProduct == "None" }) {
            assertFalse("${b.id} is marked as doing nothing", Engine.boostDoesNothing(s, b))
        }
    }

    @Test
    fun aFreshGameHasNothingForAnyBoostToReach() {
        val s = GameState()
        assertTrue(Engine.boostDoesNothing(s, boost("MasterLumberjack")))
        assertTrue(Engine.boostDoesNothing(s, boost("SharpenedAxe")))
    }
}
