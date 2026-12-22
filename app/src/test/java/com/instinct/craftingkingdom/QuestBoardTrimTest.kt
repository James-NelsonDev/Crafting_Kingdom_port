package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The shape of the quest board.
 *
 * Finished steps used to stay listed above the one in progress, so a mid-game board was over a
 * hundred rows and the endgame board was all 789. A claimed step now leaves the board at once. What
 * must not change: the reroll trick, a claim paying once, the next step counting from zero, and the
 * header's count of what is ready to claim.
 */
class QuestBoardTrimTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun state(): GameState {
        val s = GameState()
        s.gold = 10_000_000
        Engine.openLocation(s, "Lumberyard")
        Engine.ensureBaselines(s)
        return s
    }

    private fun board(s: GameState, category: String = "All") = Engine.questBoard(s, category)

    private fun rows(s: GameState, category: String = "All"): List<String> = castleRows(
        s = s,
        questCategory = category,
        ascendArmed = false,
        act = { },
        navigate = { },
        selectCategory = { },
        ascendTap = { },
        ascendCancel = { }
    ).map { it.text }

    @Test
    fun oneRowPerChainAndItIsTheStepHeIsOn() {
        val s = state()
        val rows = board(s)
        val groups = rows.map { it.first.group }
        assertEquals("a chain is on the board twice", groups.distinct().size, groups.size)
        for ((q, _) in rows) {
            val chain = Data.questsByGroup[q.group]!!.sortedBy { it.index }
            val expected = chain.firstOrNull { !s.claims.contains(it.id) && Engine.chainUnlocked(s, it) }
            assertEquals("${q.group} shows a step it is not on", expected?.id, q.id)
        }
    }

    @Test
    fun aClaimedStepLeavesTheBoardAtOnce() {
        val s = state()
        val logs = Data.productNamed("Logs")!!
        s.sold[logs.id] = 100
        val first = board(s, "Selling").first { it.first.group == "Sell_Logs_" }.first
        val desc = Engine.describeQuest(s, first)
        assertTrue("the claim row is missing", rows(s, "Selling").any { it.startsWith(desc) })

        Engine.claim(s, first.id)

        assertTrue("the claimed step is still on the board", board(s).none { it.first.id == first.id })
        assertTrue("the claimed step is still drawn", rows(s, "Selling").none { it.startsWith(desc) })
        val next = board(s, "Selling").filter { it.first.group == "Sell_Logs_" }
        assertEquals("the chain lost its place", 1, next.size)
        assertEquals(1, next[0].first.index)
    }

    @Test
    fun aStepHeCannotActOnYetStaysOnTheBoardMarked() {
        // a fresh game owns no site, so the selling chains are on the board but out of reach: they
        // stay, marked, instead of disappearing until the site is bought
        val s = GameState()
        s.gold = 10_000_000
        Engine.ensureBaselines(s)
        val selling = board(s, "Selling")
        assertTrue("the selling chains vanished", selling.isNotEmpty())
        assertTrue("an out of reach step is not marked", selling.all { it.second })
        val texts = rows(s, "Selling")
        val blocked = Texts.s(R.string.quest_blocked, Engine.describeQuest(s, selling.first().first))
        assertTrue("the marked line is not drawn: ${texts.take(4)}", texts.contains(blocked))
        // and once the site is his, the same step is a normal row again
        Engine.openLocation(s, "Lumberyard")
        val after = board(s, "Selling").filter { it.first.taskProduct == "Logs" }
        assertEquals(1, after.size)
        assertTrue("the step is still marked after the site was bought", !after[0].second)
    }

    @Test
    fun theEndgameBoardIsEmpty() {
        val s = state()
        s.claims.addAll(Data.quests.map { it.id })
        assertTrue("the endgame board still has ${board(s).size} rows", board(s).isEmpty())
    }

    @Test
    fun theCategoryFilterFollowsTheShorterBoard() {
        val s = state()
        s.sold[Data.productNamed("Logs")!!.id] = 100
        val all = board(s)
        val selling = board(s, "Selling")
        assertTrue("the selling board is empty", selling.isNotEmpty())
        assertTrue("the selling board is not all selling quests", selling.all { it.first.taskType == "MinSold" })
        assertTrue("the all board does not hold the selling board", all.containsAll(selling))
        assertEquals("the selling board is missing from the count", selling.size, all.count { it.first.taskType == "MinSold" })
    }

    @Test
    fun theHeaderStillCountsWhatIsReadyToClaim() {
        val s = state()
        s.gold = 1_000_000_000_000L
        s.storageCap = 1_000_000
        val ready = board(s).count { (q, _) -> Engine.isComplete(s, q) }
        assertTrue("nothing is ready to claim", ready > 0)
        val header = rows(s).first()
        assertTrue("the header does not say how many: $header", header.contains(ready.toString()))
    }

    @Test
    fun aRerollOnlyOffersAStepHeCanActOn() {
        // a move onto a product whose site he does not own, or whose recipe he has not unlocked,
        // used to take the step off the board altogether
        val s = GameState()
        s.gold = 1_000_000_000_000L
        for (loc in Data.locations) Engine.openLocation(s, loc.name)
        Engine.ensureBaselines(s)
        var offered = 0
        for ((q, _) in board(s).filter { it.first.taskType == "MinSold" }) {
            for (target in Engine.rerollPool(s, q)) {
                offered++
                val p = Data.productNamed(target.taskProduct) ?: continue
                assertTrue("${target.id} is at a site he does not own", s.locations[p.location]?.owned == true)
                assertTrue("${target.id} needs a recipe he has not unlocked", !p.needsRecipe || s.recipes.contains(p.id))
            }
        }
        assertTrue("nothing was offered to check", offered > 0)
    }

    @Test
    fun theRerollTrickStillWorks() {
        // claim, reroll, leave the castle, come back: the rerolled step is still there, about the
        // new product, counting from zero, and nothing is paid twice
        val s = state()
        // a reroll moves a step to another chain's step of the same shape, and that chain's
        // product has to be one he can actually make, so he owns every site and every recipe here
        s.gold = 10_000_000_000_000L
        for (loc in Data.locations) Engine.openLocation(s, loc.name)
        for (p in Data.products.filter { it.needsRecipe && it.recipePrice > 0 }) {
            Engine.unlockRecipe(s, p.location, p.id)
        }
        Engine.ensureBaselines(s)
        val logs = Data.productNamed("Logs")!!
        s.sold[logs.id] = 100
        val first = board(s, "Selling").first { it.first.group == "Sell_Logs_" }.first
        Engine.claim(s, first.id)
        // the chain a reroll can move it to has to be on the same step, so claim its first step too
        val partnerGroup = Data.quests.filter { it.index == 1 && it.taskType == "MinSold" }
            .map { it.group }.distinct().first { it != "Sell_Logs_" }
        val partnerFirst = Data.questsByGroup[partnerGroup]!!.first { it.index == 0 }
        s.sold[Data.productNamed(partnerFirst.taskProduct)!!.id] = partnerFirst.taskValue
        Engine.claim(s, partnerFirst.id)
        val salesBefore = s.salesPct("Lumberyard")
        assertTrue("the claimed steps pay no sales bonus", salesBefore > 0)

        val next = board(s, "Selling").first { it.first.group == "Sell_Logs_" }.first
        assertEquals(1, next.index)
        val reroll = Engine.reroll(s, next.id)
        assertTrue("the reroll did not happen: ${reroll.text()}", s.rerolled.containsKey(next.id))
        val moved = s.rerolled[next.id]!!
        assertTrue("the reroll did not move it to another product", moved != next.taskProduct)

        // leave the castle and come back
        val back = board(s, "Selling").filter { it.first.group == "Sell_Logs_" }
        assertEquals("the chain came back with more than one row", 1, back.size)
        assertEquals("the rerolled step is not the one on the board", next.id, back[0].first.id)
        assertEquals("the rerolled step kept its count", 0L, Engine.questProgress(s, back[0].first))
        assertTrue(
            "the board still speaks the old product",
            Engine.describeQuest(s, back[0].first).contains(Data.displayOf(moved))
        )
        assertEquals("a claimed step's bonus was taken away", salesBefore, s.salesPct("Lumberyard"))

        // and claiming it pays its own reward once, and never the first one again
        // a big number, because the count started from zero when the reroll moved it and the
        // product may already have a few sold against it
        s.sold[Data.productNamed(moved)!!.id] = 10_000_000L
        val claimsBefore = s.claims.size
        Engine.claim(s, next.id)
        assertEquals("the claim was counted more than once", claimsBefore + 1, s.claims.size)
        assertEquals("the reward was paid twice", 1, s.claims.count { it == next.id })
        assertTrue("the first step's reward was taken back", s.claims.contains(first.id))
    }
}
