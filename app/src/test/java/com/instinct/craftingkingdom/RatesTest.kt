package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * What a good, a slot and the factory earn a minute.
 *
 * The figures here are worked out by hand from the tables, not copied from the code, so a change to
 * a price or a cycle time has to be meant: if Coal stops paying 16 gold a minute at a fresh start,
 * something moved a number the game pays him, and this fails before he hears it.
 *
 * The other half of the class is the cases with no number for an answer. A screen has to tell
 * "nothing" from "no answer", so each of those is checked on its own, and the real zero is checked
 * too, to prove the two are not the same thing.
 */
class RatesTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun state(): GameState = GameState().also { it.gold = 100_000_000L }

    private fun buy(s: GameState, site: String) {
        Engine.openLocation(s, site)
        assertTrue("$site should be his", s.locations[site]!!.owned)
    }

    private fun rate(r: Rate): Rate.Earns {
        assertTrue("expected a rate, got $r", r is Rate.Earns)
        return r as Rate.Earns
    }

    // ---- the numbers ---------------------------------------------------------------------------

    @Test
    fun aGoodsRateIsItsPriceOverItsCycleTime() {
        val s = state()
        buy(s, "Quarry")
        val coal = Data.productNamed("Coal")!!
        assertEquals("four gold a unit", 4L, s.salePrice(coal))
        assertEquals("fifteen seconds a cycle", 15, s.productionTimeSec(coal))
        val r = rate(Rates.product(s, "Quarry", 0, coal.id))
        // 4 gold every 15 seconds is 16 a minute, 960 an hour
        assertEquals(960L, r.perHour)
        assertEquals(16L, r.perMinute)
    }

    @Test
    fun aDeepGoodIsPinnedToItsHandComputedFigure() {
        val s = state()
        buy(s, "Jeweler")
        val reliquary = Data.productNamed("Reliquary")!!
        // 40,000 gold for a 380 second cycle is 378,947 gold an hour before ingredients: the rate
        // is what the good sells for, not what its ingredients cost
        assertEquals(378_947L, rate(Rates.product(s, "Jeweler", 0, reliquary.id)).perHour)
        assertEquals(6_315L, rate(Rates.product(s, "Jeweler", 0, reliquary.id)).perMinute)
    }

    @Test
    fun theRateIsThePriceTheCityPaysToday() {
        val s = state()
        buy(s, "Quarry")
        val coal = Data.productNamed("Coal")!!
        // the princess's favour is half of what the city adds, so four gold becomes six
        s.princessFavour = 50
        assertEquals(6L, s.salePrice(coal))
        assertEquals(1_440L, rate(Rates.product(s, "Quarry", 0, coal.id)).perHour)
    }

    @Test
    fun aSlotsRateIsTheRateOfTheGoodItIsSetTo() {
        val s = state()
        buy(s, "Quarry")
        val copper = Data.productNamed("CopperOre")!!
        s.locations["Quarry"]!!.slots[0].product = copper.id
        assertEquals(
            Rates.product(s, "Quarry", 0, copper.id),
            Rates.slot(s, "Quarry", 0)
        )
    }

    @Test
    fun theFactoryRateIsTheEnginesOwnIncome() {
        val s = state()
        buy(s, "Lumberyard")
        // one slot making Logs, one gold every three seconds, is 1,200 gold an hour
        assertEquals(1_200L, s.incomePerHour())
        val r = rate(Rates.factory(s))
        assertEquals(1_200L, r.perHour)
        assertEquals(20L, r.perMinute)
    }

    @Test
    fun theUnitsAnHourAreWhatTheProducingSlotsTurnOut() {
        val s = state()
        buy(s, "Quarry")
        assertEquals("nothing is producing yet", 0L, Rates.unitsPerHour(s))
        val slot = s.locations["Quarry"]!!.slots[0]
        slot.product = Data.productNamed("Coal")!!.id
        slot.start = 1L
        slot.durSec = 15
        // one unit every fifteen seconds is 240 an hour
        assertEquals(240L, Rates.unitsPerHour(s))
    }

    @Test
    fun askingForARateNeverChangesTheSave() {
        val s = state()
        buy(s, "Quarry")
        buy(s, "Lumberyard")
        s.locations["Quarry"]!!.slots[0].product = Data.productNamed("Coal")!!.id
        val before = s.toJson().toString()
        Rates.product(s, "Quarry", 0, Data.productNamed("CopperOre")!!.id)
        Rates.slot(s, "Quarry", 0)
        Rates.factory(s)
        Rates.unitsPerHour(s)
        assertEquals(before, s.toJson().toString())
    }

    // ---- the cases with no number --------------------------------------------------------------

    @Test
    fun aSlotThatIsNotThereIsNotANumber() {
        val s = state()
        buy(s, "Quarry")
        assertEquals("the Quarry has one slot", Rate.NoSlot, Rates.slot(s, "Quarry", 1))
        assertEquals(Rate.NoSlot, Rates.product(s, "Quarry", 1, Data.productNamed("Coal")!!.id))
        assertEquals("a site he does not own", Rate.NoSlot, Rates.slot(s, "Farm", 0))
        assertEquals(Rate.NoSlot, Rates.product(s, "Farm", 0, Data.productNamed("Wool")!!.id))
    }

    @Test
    fun aSlotWithNothingChosenIsNotANumber() {
        val s = state()
        buy(s, "Quarry")
        assertEquals(Rate.NoProduct, Rates.slot(s, "Quarry", 0))
    }

    @Test
    fun aGoodMadeSomewhereElseIsNotThisSlotsRate() {
        val s = state()
        buy(s, "Quarry")
        assertEquals(Rate.WrongSite, Rates.product(s, "Quarry", 0, Data.productNamed("Logs")!!.id))
    }

    @Test
    fun aGoodWithNoPriceOrNoTimeHasNoRate() {
        val s = state()
        val coal = Data.productNamed("Coal")!!
        assertEquals(Rate.Worthless, Rates.rateOf(s, coal.copy(sale = 0L)))
        assertEquals(Rate.Worthless, Rates.rateOf(s, coal.copy(timeSec = 0)))
        assertEquals(Rate.Worthless, Rates.rateOf(s, coal.copy(sale = 0L, timeSec = 0)))
    }

    @Test
    fun aFactoryThatEarnsNothingIsNotANumber() {
        assertEquals(Rate.NothingEarning, Rates.factory(GameState()))
    }

    @Test
    fun aRateTooSmallToBeAWholeGoldAnHourIsStillANumber() {
        val s = state()
        val coal = Data.productNamed("Coal")!!
        // one gold every 100,000 seconds is a thirty-sixth of a gold an hour: nothing, but a real
        // zero, and a screen must be able to tell it from the refusals above
        val r = Rates.rateOf(s, coal.copy(sale = 1L, timeSec = 100_000))
        assertEquals(Rate.Earns(0L), r)
        assertEquals(0L, rate(r).perMinute)
    }
}
