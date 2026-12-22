package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The new goods played for real in a round: own the Jeweler, unlock the recipes up the chain, put the
 * ingredients in, make one, sell it, and claim the quest that asked for it. This is the check that
 * they are not just data that loads but goods that can be made, sold and counted.
 */
class NewGoodsRoundTest {

    private val now = 1_000_000_000_000L
    private val chain = listOf("Crown", "Regalia", "Sceptre", "Throne", "Reliquary")

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun richState(): GameState {
        val s = GameState()
        s.gold = 100_000_000_000L
        s.storageCap = 100_000
        Engine.openLocation(s, "Jeweler")
        return s
    }

    private fun stock(s: GameState, name: String, count: Int) {
        s.storage[Data.productNamed(name)!!.id] = count
    }

    @Test
    fun everyGoodInTheChainCanBeUnlockedMadeAndSold() {
        val s = richState()
        for (name in chain) {
            val p = Data.productNamed(name)!!
            // unlock the recipe the way he would
            if (!s.recipes.contains(p.id)) {
                val m = Engine.unlockRecipe(s, name, p.id)
                assertTrue("$name could not be unlocked: ${m.text()}", s.recipes.contains(p.id))
            }
            // put its ingredients in the store
            for ((ing, count) in p.ingredients) stock(s, ing, count)
            val slot = s.loc("Jeweler").slots.getOrNull(0) ?: run { Engine.buySlot(s, "Jeweler"); s.loc("Jeweler").slots[0] }
            val sel = Engine.selectProduct(s, "Jeweler", 0, p.id)
            assertTrue("$name could not be selected: ${sel.text()}", s.loc("Jeweler").slots[0].product == p.id)
            val start = Engine.startProduction(s, "Jeweler", 0, now)
            assertTrue("$name could not be started: ${start.text()}", s.loc("Jeweler").slots[0].producing)
            Engine.tick(s, now + p.timeSec * 1000L + 1_000L)
            assertEquals("$name was not made", 1, s.storage[p.id] ?: 0)
            val goldBefore = s.gold
            val sold = Engine.sell(s, p.id, 1)
            assertTrue("$name could not be sold: ${sold.text()}", s.gold > goldBefore)
            assertEquals("$name was not counted as sold", 1L, s.sold[p.id])
            slot.product = -1
        }
    }

    @Test
    fun theQuestThatAsksForANewGoodCanBeClaimedFromASale() {
        val s = richState()
        val q = Data.quests.first { it.group == "Sell_Regalia_" && it.index == 0 }
        val p = Data.productNamed("Regalia")!!
        s.recipes.add(p.id)
        Engine.ensureBaselines(s)
        s.sold[p.id] = q.taskValue
        assertTrue("the first Regalia quest does not complete", Engine.isComplete(s, q))
        val m = Engine.claim(s, q.id)
        assertTrue("it would not claim: ${m.text()}", s.claims.contains(q.id))
        assertTrue("the claim does not name the good: ${m.text()}", m.text().contains(p.display))
    }

    @Test
    fun aNewGoodQuestIsMarkedUntilHeCanActuallyMakeTheGood() {
        // it used to be hidden outright, which made a chain vanish the moment the step under it was
        // claimed; it now stays on the board, marked, until the site and the recipe are his
        val s = GameState() // nothing owned, no recipes
        fun reliquary(): Pair<QuestDef, Boolean>? =
            Engine.questBoard(s, "All").firstOrNull { it.first.taskProduct == "Reliquary" }
        assertTrue("a Reliquary quest is not on the board at all", reliquary() != null)
        assertTrue("a Reliquary quest is not marked before he can make one", reliquary()!!.second)
        s.gold = 100_000_000_000L
        Engine.openLocation(s, "Jeweler")
        assertTrue("the Jeweler was not opened", s.loc("Jeweler").owned)
        assertTrue("a Reliquary quest is not marked with the recipe still locked", reliquary()!!.second)
        s.recipes.add(Data.productNamed("Reliquary")!!.id)
        assertTrue("the Reliquary quest is still marked once he can make it", !reliquary()!!.second)
    }

    @Test
    fun theReliquarySellsForWhatTheDataSaysAfterEveryBonus() {
        val s = richState()
        val p = Data.productNamed("Reliquary")!!
        assertEquals("the plain price is wrong", 40_000L, s.salePrice(p))
        // with the whole Reliquary chain claimed, the price only goes up
        s.claims.addAll(Data.quests.filter { it.group == "Sell_Reliquary_" }.map { it.id })
        assertTrue("the chain's own rewards do not raise the price", s.salePrice(p) > 40_000L)
    }
}
