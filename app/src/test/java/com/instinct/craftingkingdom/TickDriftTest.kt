package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The clock is the one part of the game that runs forever, so it must not drift. A minute of gold
 * paid in sixty ticks has to be the same minute paid in one, and an automated slot ticking once a
 * second for five minutes has to make exactly the batches its cycle allows, no more and no fewer.
 */
class TickDriftTest {

    private val now = 1_000_000_000_000L
    private val minute = 60_000L

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun withBagOfGold(): GameState {
        val s = GameState()
        s.claims.addAll(Data.quests.filter { it.taskType == "MinMoneyInBank" && it.rewardType == "InstantMoney" }.map { it.id })
        val b = Data.boosts.first { it.rewardType == "InstantMoney" }
        // an activation now costs a minute of the rate, so give him that much before he buys one
        s.gold = Engine.boostCost(s)
        Engine.activateBoost(s, 0, b.id, now)
        s.gold = 0
        return s
    }

    @Test
    fun aMinuteOfGoldPaidInSixtyTicksIsTheSameMinutePaidInOne() {
        val inOne = withBagOfGold()
        Engine.tickBoosts(inOne, now + minute)

        val inSixty = withBagOfGold()
        for (t in 1..60) Engine.tickBoosts(inSixty, now + t * 1_000L)

        assertEquals("sixty ticks paid a different amount than one", inOne.gold, inSixty.gold)
        assertEquals("a minute at the top rate is not exact", 209_715_200L, inSixty.gold)
    }

    @Test
    fun theWholeTenMinutesIsPaidExactlyHoweverItIsTicked() {
        val s = withBagOfGold()
        val minutePaid = 209_715_200L
        for (t in 1..3600) Engine.tickBoosts(s, now + t * 1_000L)
        assertEquals("the ten minutes of the boost drifted", minutePaid * 10, s.gold)

        val inOne = withBagOfGold()
        Engine.tickBoosts(inOne, now + 10 * minute)
        assertEquals("one big tick paid a different ten minutes", inOne.gold, s.gold)
    }

    @Test
    fun anAutomatedSlotMakesExactlyTheBatchesItsCycleAllows() {
        val s = GameState()
        s.gold = 10_000_000
        Engine.openLocation(s, "Lumberyard")
        s.storageCap = 1_000_000
        Engine.selectProduct(s, "Lumberyard", 0, 1) // Logs
        val slot = s.loc("Lumberyard").slots[0]
        Engine.automate(s, "Lumberyard", 0, now)
        slot.autoUntil = now + 10 * minute
        val cycle = slot.durSec
        val seconds = 300
        for (t in 1..seconds) Engine.tick(s, now + t * 1_000L)
        assertEquals("the batches drifted", seconds / cycle, s.storage[1] ?: 0)
    }

    @Test
    fun twoSlotsOnDifferentCyclesBothStayExact() {
        val s = GameState()
        s.gold = 10_000_000
        s.storageCap = 1_000_000
        Engine.openLocation(s, "Lumberyard")
        Engine.openLocation(s, "Quarry")
        Engine.selectProduct(s, "Lumberyard", 0, Data.productNamed("Logs")!!.id)
        Engine.selectProduct(s, "Quarry", 0, Data.productNamed("Coal")!!.id)
        Engine.automate(s, "Lumberyard", 0, now)
        Engine.automate(s, "Quarry", 0, now)
        s.loc("Lumberyard").slots[0].autoUntil = now + 10 * minute
        s.loc("Quarry").slots[0].autoUntil = now + 10 * minute
        val logsCycle = s.productionTimeSec(Data.productNamed("Logs")!!)
        val coalCycle = s.productionTimeSec(Data.productNamed("Coal")!!)
        val seconds = 240
        for (t in 1..seconds) Engine.tick(s, now + t * 1_000L)
        assertEquals("Logs drifted", seconds / logsCycle, s.storage[Data.productNamed("Logs")!!.id] ?: 0)
        assertEquals("Coal drifted", seconds / coalCycle, s.storage[Data.productNamed("Coal")!!.id] ?: 0)
    }

    @Test
    fun sellingBetweenTicksNeverLosesOrDuplicatesAGood() {
        val s = GameState()
        s.gold = 10_000_000
        Engine.openLocation(s, "Lumberyard")
        s.storageCap = 1_000_000
        Engine.selectProduct(s, "Lumberyard", 0, 1)
        Engine.automate(s, "Lumberyard", 0, now)
        s.loc("Lumberyard").slots[0].autoUntil = now + 10 * minute
        var made = 0L
        for (t in 1..120) {
            Engine.tick(s, now + t * 1_000L)
            val have = s.storage[1] ?: 0
            if (have > 0) {
                made += have
                Engine.sell(s, 1, have)
            }
        }
        made += s.storage[1] ?: 0
        assertEquals("the goods made and the goods counted differ", s.sold[1], made)
    }
}
