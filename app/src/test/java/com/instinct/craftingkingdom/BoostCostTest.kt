package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * What a boost costs to start.
 *
 * The payout doubles with every have-gold quest he claims, so the price follows that same count:
 * one minute of what the boost pays. It used to follow sites and recipes instead and came to about
 * three thousand gold, while a single activation at the top of the ladder paid two hundred and nine
 * million, so one boost row was worth the whole game.
 */
class BoostCostTest {

    private val now = 1_000_000_000_000L

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun rungs(): List<QuestDef> = Data.quests
        .filter { it.taskType == "MinMoneyInBank" && it.rewardType == "InstantMoney" }
        .sortedBy { it.taskValue }

    private fun rich(): GameState {
        val s = GameState()
        s.gold = 1_000_000_000_000L
        return s
    }

    private fun goldBoost(): BoostDef = Data.boosts.first { it.rewardType == "InstantMoney" }

    @Test
    fun itCostsOneMinuteOfWhatItPays() {
        val s = rich()
        assertEquals("the first activation is not two hundred gold", 200L, Engine.boostCost(s))
        assertEquals(Engine.bagOfGoldRate(s), Engine.boostCost(s))
    }

    @Test
    fun thePriceClimbsWithEveryRung() {
        val s = rich()
        for (q in rungs()) {
            Engine.claim(s, q.id)
            assertEquals("the price did not follow ${q.id}", Engine.bagOfGoldRate(s), Engine.boostCost(s))
        }
    }

    @Test
    fun theTopRungCostsAMinuteOfTheTopRate() {
        val s = rich()
        for (q in rungs()) Engine.claim(s, q.id)
        assertEquals("the top price is not one minute of the top rate", 209_715_200L, Engine.boostCost(s))
    }

    @Test
    fun sitesAndRecipesNoLongerSetThePrice() {
        val s = rich()
        for (loc in Data.locations) Engine.openLocation(s, loc.name)
        for (p in Data.products.filter { it.needsRecipe && it.recipePrice > 0 }) {
            Engine.unlockRecipe(s, p.location, p.id)
        }
        assertEquals("the price still follows sites and recipes", 200L, Engine.boostCost(s))
    }

    @Test
    fun anActivationStillPaysForItself() {
        val s = rich()
        for (q in rungs()) Engine.claim(s, q.id)
        val cost = Engine.boostCost(s)
        val before = s.gold
        Engine.activateBoost(s, 0, goldBoost().id, now)
        assertEquals("activating did not charge the price", before - cost, s.gold)
        val paid = Engine.tickBoosts(s, now + Engine.boostDurationMinutes(s) * 60_000L)
        assertTrue("an activation at the top rung paid $paid for a price of $cost", paid > cost)
    }

    @Test
    fun ascensionsStillMultiplyIt() {
        val s = rich()
        s.ascensions = 2
        assertEquals("an ascension did not raise the price", 600L, Engine.boostCost(s))
    }
}
