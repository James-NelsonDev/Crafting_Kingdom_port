package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The sell ladders used to end in a wall of years.
 *
 * Every one of the 52 chains asked for the same 2,000,000 units at its top step whatever the good,
 * so at the best factory the game allows the last step of Reliquary was 1,993 days of continuous
 * production, Throne 1,607, Crown 810. Targets like that are not long, they are unreachable, and he
 * was grinding toward them.
 *
 * Each step now asks for what the factory can make in a budget of hours, and never for more than it
 * asked before, so every target that was reachable still is. The numbers are written by
 * scripts/sell_caps.py; these tests hold the generator, the game's own rate model and the shipped
 * data to each other.
 */
class SellLadderCapTest {

    /**
     * The ten steps above step 3, as a multiple of it. Every chain carried this same ladder at one
     * of five scales (step 3 at 10,000, 12,500, 15,000, 17,500 or 20,000), which is what "never
     * raise a target" is measured against here.
     */
    private val ladderAboveStepThree =
        listOf(2.5, 5.0, 7.5, 12.5, 35.0, 50.0, 75.0, 100.0, 150.0, 200.0)

    private val firstStep = Tuning.SELL_CAP_FROM_STEP
    private val lastStep = Tuning.SELL_CAP_FROM_STEP + Tuning.SELL_CAP_HOURS.size - 1

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun chains(): Map<String, List<QuestDef>> =
        Data.quests
            .filter { it.taskType == "MinSold" }
            .groupBy { it.group }
            .mapValues { entry -> entry.value.sortedBy { it.index } }

    @Test
    fun everyChainIsFourteenSteps() {
        assertEquals("a chain went missing", 52, chains().size)
        for ((group, steps) in chains()) {
            assertEquals("$group is not fourteen steps", 14, steps.size)
            assertEquals("$group has a gap", (0..13).toList(), steps.map { it.index })
        }
    }

    @Test
    fun noStepAsksForMoreThanItDidBefore() {
        for ((group, steps) in chains()) {
            val base = steps[3].taskValue
            for (step in firstStep..lastStep) {
                val was = Math.round(base * ladderAboveStepThree[step - firstStep])
                assertTrue(
                    "$group step $step asks for ${steps[step].taskValue}, more than the $was it asked before",
                    steps[step].taskValue <= was
                )
            }
        }
    }

    @Test
    fun theStepsRiseAsTheyGo() {
        for ((group, steps) in chains()) {
            for (step in 1..lastStep) {
                assertTrue(
                    "$group step $step asks for ${steps[step].taskValue}, no more than step ${step - 1} at ${steps[step - 1].taskValue}",
                    steps[step].taskValue > steps[step - 1].taskValue
                )
            }
        }
    }

    /**
     * The four goods the game makes out of the Crown chain keep its ladder at their own scale, which
     * is how the game has always scaled them and what NewGoodsQuestsTest pins. The other chains end
     * on their own cap, or on the top step they already had when that was lower.
     */
    @Test
    fun theTopStepIsTheCapOrTheLadderItAlreadyHad() {
        val s = GameState()
        val scaled = mapOf(
            "Regalia" to (5L to 4L), "Sceptre" to (3L to 2L),
            "Throne" to (7L to 4L), "Reliquary" to (2L to 1L)
        )
        val crownTop = chains()["Sell_Crown_"]!![lastStep].taskValue
        for ((group, steps) in chains()) {
            val product = steps[lastStep].taskProduct
            val was = Math.round(steps[3].taskValue * ladderAboveStepThree.last())
            val scale = scaled[product]
            val expected = if (scale == null) {
                minOf(was, s.sellCap(product, lastStep)!!)
            } else {
                crownTop * scale.first / scale.second
            }
            assertEquals("${steps[lastStep].id} does not end where it should", expected, steps[lastStep].taskValue)
        }
    }

    @Test
    fun theFirstFourStepsAreExactlyWhatTheyWere() {
        for ((group, steps) in chains()) {
            val first = steps[0].taskValue
            assertTrue(
                "$group starts at $first, which is not one of the five scales",
                first in listOf(100L, 125L, 150L, 175L, 200L)
            )
            assertEquals("$group step 1 moved", 10 * first, steps[1].taskValue)
            assertEquals("$group step 2 moved", 50 * first, steps[2].taskValue)
            assertEquals("$group step 3 moved", 100 * first, steps[3].taskValue)
        }
    }

    @Test
    fun theTopStepIsReachableWithinItsBudget() {
        val s = GameState()
        val hours = Tuning.SELL_CAP_HOURS.last()
        assertEquals("the budget is not the 422 hours the brief asks for", 422, Tuning.SELL_CAP_HOURS.sum())
        for ((group, steps) in chains()) {
            val top = steps[lastStep]
            val rate = s.maxRatePerHour(top.taskProduct)
            assertTrue("$group has no rate", rate > 0.0)
            // the four goods made of the Crown chain carry its ladder at their own scale, so their
            // top step is the Crown one times that scale and the Crown chain is checked on its own
            if (top.taskProduct in listOf("Regalia", "Sceptre", "Throne", "Reliquary")) continue
            val allowed = hours + 1
            assertTrue(
                "${top.id} asks for ${top.taskValue}, which is ${top.taskValue / rate} hours at $rate an hour",
                top.taskValue / rate <= allowed
            )
        }
    }

    @Test
    fun theCrownChainIsInsideItsBudget() {
        val s = GameState()
        val crown = chains()["Sell_Crown_"]!!
        val hours = crown[lastStep].taskValue / s.maxRatePerHour("Crown")
        assertTrue("the Crown chain ends in $hours hours", hours <= Tuning.SELL_CAP_HOURS.last() + 1)
    }

    @Test
    fun theDeepestChainIsNoLongerYearsOfProduction() {
        val s = GameState()
        val reliquary = chains()["Sell_Reliquary_"]!!
        val rate = s.maxRatePerHour("Reliquary")
        assertEquals("the rate moved", 41.8, Math.round(rate * 10) / 10.0, 0.001)
        // the Crown chain's own top step is the brief's 13,171, and the game scales Reliquary off it
        assertEquals("the top step is not the brief's", 26_342L, reliquary[lastStep].taskValue)
        val days = reliquary[lastStep].taskValue / rate / 24
        assertTrue("the last step is still $days days", days < 40)
    }

    @Test
    fun theRawGoodsKeepTheirTwoMillionBecauseTheCapIsAboveIt() {
        val s = GameState()
        val logs = chains()["Sell_Logs_"]!!
        assertEquals("Logs lost a target it could reach", 2_000_000L, logs[lastStep].taskValue)
        assertTrue("Logs no longer beats the cap", s.sellCap("Logs", lastStep)!! > 2_000_000L)
    }

    @Test
    fun theGameWorksOutARateForEveryGood() {
        val s = GameState()
        assertEquals("the products did not load", 52, Data.products.size)
        for (p in Data.products) {
            assertTrue("${p.name} has no rate", s.maxRatePerHour(p.name) > 0.0)
            assertEquals("${p.name} needs something other than itself", 1.0, s.unitsNeededPer(p.name)[p.name]!!, 0.0)
        }
    }

    /**
     * A save that has already sold more of a good than a lowered step asks for: the step is open, its
     * target is now below what he has sold since it opened, so it reads ready and pays. It pays once,
     * and the second tap is refused, which is the rule every quest in the game follows.
     */
    @Test
    fun aSaveAlreadyPastALoweredTargetShowsTheStepReadyAndPaysOnce() {
        val s = GameState()
        val crown = chains()["Sell_Crown_"]!!
        // the four steps below it are claimed, which is what opens step 4
        s.claims.addAll(crown.filter { it.index < firstStep }.map { it.id })
        val quest = crown[firstStep]
        assertEquals("step 4 of Crown was not lifted above step 3", 10_001L, quest.taskValue)

        val crownId = Data.productNamed("Crown")!!.id
        s.sold[crownId] = 20_000L
        s.questBaseline[quest.id] = 9_000L

        assertEquals("the step does not read ready", quest.taskValue, Engine.questProgress(s, quest))
        assertTrue("the step does not count as finished", Engine.isComplete(s, quest))

        val first = Engine.claim(s, quest.id)
        assertTrue("the claim was refused: ${first.text()}", first.sound != "error")
        assertEquals("the step did not claim once", 1, s.claims.count { it == quest.id })

        val again = Engine.claim(s, quest.id)
        assertEquals("the second claim was not refused", R.string.quest_already_claimed, again.id)
        assertEquals("the step claimed twice", 1, s.claims.count { it == quest.id })
    }
}
