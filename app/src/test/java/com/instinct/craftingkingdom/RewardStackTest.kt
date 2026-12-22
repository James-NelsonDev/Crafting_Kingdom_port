package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Every percentage reward has to move a number.
 *
 * They were added together and the total clamped at -90 percent, and one site's automation
 * discounts alone come to -390 between them, so once the cap was reached every further reward
 * changed nothing: 124 automation rewards, 56 production-speed rewards, 32 slot rewards and two
 * storage rewards were dead. Each discount now applies to what is left, the way stacked discounts
 * do, so a reward is never lost however many are claimed before it.
 *
 * The probe is the most expensive thing a reward touches, because a reward is only really lost if
 * it changes nothing anywhere: a three second cycle cannot get faster than the one second floor.
 */
class RewardStackTest {

    private val percentageTypes = setOf(
        "SalesPrice", "ProductionSpeed", "AutomationCosts", "BuildingCosts",
        "ExpansionAndAutomationCosts", "RecipeCost", "StoragePrices"
    )

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun rewards(): List<QuestDef> =
        Data.quests.filter { it.rewardType in percentageTypes && it.rewardValue != 0 }

    /** the same reward's scope: a recipe reward is about one product, the rest about a site */
    private fun scopeOf(q: QuestDef): String =
        if (q.rewardType == "RecipeCost") q.affectedProduct else q.affectedLocation

    /** the number the reward promises to change, taken at its most expensive */
    private fun probe(s: GameState, q: QuestDef): Long {
        val at = q.affectedLocation
        return when (q.rewardType) {
            "SalesPrice" -> s.salePrice(
                Data.products.filter { at == "None" || it.location == at }.maxBy { it.sale }
            )
            "ProductionSpeed" -> s.productionTimeSec(
                Data.products.filter { at == "None" || it.location == at }.maxBy { it.timeSec }
            ).toLong()
            "AutomationCosts", "ExpansionAndAutomationCosts" ->
                s.automationPrice(at, topSlot(at))
            "BuildingCosts" -> s.slotPrice(at, topSlot(at))
            "RecipeCost" -> s.recipePrice(Data.productNamed(q.affectedProduct)!!)
            "StoragePrices" -> s.storageExtensionPrice()
            else -> error("no probe for ${q.rewardType}")
        }
    }

    /** the last slot the tables price, which is where a percentage is worth the most gold */
    private fun topSlot(site: String): Int = (Data.priceTables[site]?.buildingPrices?.size ?: 1) - 1

    @Test
    fun noPercentageRewardIsLostWithTheRestOfItsStackClaimed() {
        val dead = mutableListOf<String>()
        for (q in rewards()) {
            val without = GameState()
            // everything else of its kind in its scope is already claimed, so this is the last one
            without.claims.addAll(
                rewards().filter { it.id != q.id && it.rewardType == q.rewardType && scopeOf(it) == scopeOf(q) }
                    .map { it.id }
            )
            val with = GameState()
            with.claims.addAll(without.claims)
            with.claims.add(q.id)
            if (probe(without, q) == probe(with, q)) dead.add(q.id)
        }
        assertTrue("rewards that change nothing: ${dead.size} of ${rewards().size}, e.g. ${dead.take(5)}", dead.isEmpty())
    }

    @Test
    fun noPercentageRewardIsLostOnItsOwn() {
        val dead = rewards().filter { q ->
            val with = GameState()
            with.claims.add(q.id)
            probe(GameState(), q) == probe(with, q)
        }.map { it.id }
        assertTrue("rewards that change nothing on their own: ${dead.take(5)}", dead.isEmpty())
    }

    @Test
    fun twoHalvesLeaveAQuarterNotATenth() {
        // the old sum-then-clamp turned two fifty percent discounts into the ninety percent cap;
        // applied one after the other they leave a quarter, and every reward after them still counts
        val s = GameState()
        val twos = Data.quests.filter { it.rewardType == "AutomationCosts" && it.rewardValue == -50 }
        val site = twos.first().affectedLocation
        val base = Data.priceTables[site]!!.automationPrices.last()
        s.claims.add(twos.first { it.affectedLocation == site }.id)
        assertEquals("one discount is not half", base / 2, s.automationPrice(site, topSlot(site)))
        s.claims.add(twos.last { it.affectedLocation == site }.id)
        assertEquals("two discounts are not a quarter", base / 4, s.automationPrice(site, topSlot(site)))
    }

    @Test
    fun theAutomationLadderKeepsPayingAllTheWayUp() {
        // one site's automation rewards, claimed in order: every one of them has to lower the price
        val site = "Lumberyard"
        val ladder = Data.quests.filter {
            it.affectedLocation == site && it.rewardType in setOf("AutomationCosts", "ExpansionAndAutomationCosts")
        }
        assertTrue("no automation rewards at $site", ladder.size >= 12)
        val s = GameState()
        var last = s.automationPrice(site, topSlot(site))
        for (q in ladder) {
            s.claims.add(q.id)
            val now = s.automationPrice(site, topSlot(site))
            assertTrue("${q.id} did not lower the price: $last then $now", now < last)
            last = now
        }
        assertTrue("the price went below one gold", last >= 1)
    }

    @Test
    fun nothingIsEverFree() {
        // with every reward claimed, every price still costs at least one gold
        val s = GameState()
        s.claims.addAll(Data.quests.map { it.id })
        for (site in Data.locations.map { it.name }) {
            for (slot in 0 until 36) {
                assertTrue("a free slot at $site", s.slotPrice(site, slot) >= 1)
                assertTrue("free automation at $site", s.automationPrice(site, slot) >= 1)
            }
        }
        assertTrue("free storage", s.storageExtensionPrice() >= 1)
        for (p in Data.products.filter { it.recipePrice > 0 }) {
            assertTrue("a free recipe for ${p.name}", s.recipePrice(p) >= 1)
        }
        for (p in Data.products) {
            assertTrue("a free sale price for ${p.name}", s.salePrice(p) >= 1)
            assertTrue("a free cycle for ${p.name}", s.productionTimeSec(p) >= 1)
        }
    }

    @Test
    fun aRewardThatNamesEverySiteAppliesAtEverySite() {
        // the bank's five percent sale price reward names no site, and used to apply to none
        val q = Data.quest("Bank0")!!
        assertEquals("None", q.affectedLocation)
        val s = GameState()
        s.claims.add(q.id)
        for (site in Data.locations.map { it.name }) {
            val p = Data.productsFor(site).maxBy { it.sale }
            assertTrue("${q.id} pays nothing at $site", s.salePrice(p) > GameState().salePrice(p))
        }
    }
}
