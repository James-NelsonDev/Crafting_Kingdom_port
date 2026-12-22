package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The automation ladder counted the slots running automation at that moment, not the slots that own
 * it, so it fell back every time a timer ran out. The game has 296 slots in all, so the steps at
 * 150, 250, 500 and 1,000 could never be reached, and every one of them carries five more minutes
 * of automation: the top of the ladder was dead content. What counts now is Slot.automationOwned,
 * which the save already holds.
 */
class AutomationQuestTest {

    private val now = 1_000_000_000_000L
    private val minute = 60_000L

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun steps(): List<QuestDef> =
        Data.quests.filter { it.taskType == "MinAutomationCount" }.sortedBy { it.taskValue }

    /**
     * The state the ladder is measured in: [slots] lumberyard slots, every one of them owning
     * automation. The slots are put into the state rather than bought, because buying them is not
     * possible at any gold. Past the 36 prices a table names, each slot costs 1.5 times the one
     * below it until the price stops at Tuning.MAX_SLOT_PRICE, so the last 196 of the 296 slots
     * cost 1e18 each: the ladder totals 198,356,537,059,645,034,995, and a Long holds
     * 9,223,372,036,854,775,807. Automation follows the same tables and totals 189,898,118,634,897,211,622.
     *
     * This is a fixture for what the ladder counts, not a test of what a slot costs, so the slots go
     * in the way a loaded save holds them. The fill is a counted repeat, not a while around a
     * purchase that can be refused: a price change must fail a test, never hang one.
     */
    private fun stateWithSlots(slots: Int): GameState {
        val s = GameState()
        s.gold = 1_000_000_000_000L
        Engine.openLocation(s, "Lumberyard")
        val st = s.loc("Lumberyard")
        repeat(maxOf(0, slots - st.slots.size)) {
            st.slots.add(Slot(automationOwned = true))
            st.expansions++
        }
        assertEquals("the fixture did not reach its slot count", slots, st.slots.size)
        for (i in 0 until slots) {
            Engine.selectProduct(s, "Lumberyard", i, 1) // Logs
            // the automation is owned already, so this only restarts its timer and costs nothing
            Engine.automate(s, "Lumberyard", i, now)
        }
        return s
    }

    @Test
    fun twoHundredAndNinetySixSlotsCannotBeBoughtAtAnyGold() {
        // why the fixture fills the list instead of buying: the ladder past the table cannot sell
        // this many slots for any amount a Long can hold, so buying them could only ever fail, and
        // a loop around a failed purchase is how this test used to hang instead of failing
        val s = GameState()
        s.loc("Lumberyard").owned = true
        var total = 0.0
        for (index in 0 until 296) total += s.slotPrice("Lumberyard", index).toDouble()
        assertTrue(
            "the slot ladder now totals $total, which a Long can pay: the fixture could buy its slots again",
            total > Long.MAX_VALUE.toDouble()
        )
        assertEquals("the last slot is not at the cap", Tuning.MAX_SLOT_PRICE, s.slotPrice("Lumberyard", 295))
    }

    @Test
    fun aSlotThatOwnsAutomationCountsEvenWhenItsTimerHasRunOut() {
        val s = stateWithSlots(4)
        val q = steps().first()
        assertEquals("four automated slots should count", 4L, Engine.rawProgress(s, q))
        // every one of them stops: the minutes he bought are gone, the automation is not
        Engine.tick(s, now + 120 * minute)
        assertEquals("a stopped slot took its automation back off the ladder", 4L, Engine.rawProgress(s, q))
    }

    @Test
    fun aSlotProducingByHandIsNotAnAutomation() {
        val s = GameState()
        s.gold = 1_000_000L
        Engine.openLocation(s, "Lumberyard")
        Engine.selectProduct(s, "Lumberyard", 0, 1)
        Engine.startProduction(s, "Lumberyard", 0, now)
        val q = steps().first()
        assertEquals("a hand started cycle counted as automation", 0L, Engine.rawProgress(s, q))
    }

    @Test
    fun theSlotsOfEverySiteCount() {
        val s = GameState()
        s.gold = 1_000_000_000_000L
        for (site in listOf("Lumberyard", "Farm", "Quarry")) {
            Engine.openLocation(s, site)
            val st = s.loc(site)
            Engine.selectProduct(s, site, 0, Data.productsFor(site).first().id)
            Engine.automate(s, site, 0, now)
            assertEquals("the site was not automated", 1, st.slots.count { it.automationOwned })
        }
        assertEquals("the sites were not added up", 3L, Engine.rawProgress(s, steps().first()))
    }

    @Test
    fun everyStepOfTheLadderCanBeReached() {
        // the tables price 36 slots a site, 8 defaults plus 288 prices: 296 in all
        val priced = Data.priceTables.values.sumOf { it.buildingPrices.size } + Data.locations.size
        assertEquals("the priced slot count changed", 296, priced)
        val top = steps().maxBy { it.taskValue }
        assertEquals("the top step asks for more slots than the game prices", 296L, top.taskValue)
        val s = stateWithSlots(296)
        assertEquals(296L, Engine.rawProgress(s, top))
        // with a baseline recorded for every step, the way opening a step records one. Counting
        // from zero here would ask for another 296 automations on top of the 296 he owns.
        Engine.ensureBaselines(s)
        assertTrue("the top automation step is still out of reach", Engine.isComplete(s, top))
        for (q in steps()) assertTrue("${q.id} is out of reach", Engine.isComplete(s, q))
    }

    @Test
    fun aStepCountsWhatHeOwnsEvenAfterItsBaselineWasTaken() {
        // automation is a stock he owns, like storage and slots, not a tally of what he did: a step
        // that opened while he already had four automated slots is four slots done
        val s = stateWithSlots(4)
        Engine.ensureBaselines(s)
        val q = steps().first()
        assertEquals("a step counted from zero again", 4L, Engine.questProgress(s, q))
        assertTrue("four owned automations did not finish the five step? they should not", !Engine.isComplete(s, q))
        Engine.ensureBaselines(s)
        assertEquals(4L, Engine.questProgress(s, q))
    }

    @Test
    fun theLadderSitsInsideTheSlotsTheGamePrices() {
        // it used to end at 500 and 1,000, which meant buying a thousand slots to finish a ladder
        val priced = Data.priceTables.values.sumOf { it.buildingPrices.size } + Data.locations.size
        assertEquals(listOf(5L, 25L, 50L, 150L, 250L, 280L, 296L), steps().map { it.taskValue })
        assertTrue("a step asks for more slots than the game prices", steps().all { it.taskValue <= priced })
        // and every one of them is reachable at once, which is what the baselines used to break
        assertTrue("the steps add up to more than the game has", steps().maxOf { it.taskValue } <= priced)
    }
}
