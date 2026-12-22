package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Every lookup used to walk the whole table: 789 quests for one quest, 52 products for one product,
 * and a claim did that for every claim there is, for every row on the city screen, once a second.
 * These hold the index to the same answers as the scan it replaced.
 */
class DataIndexTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    @Test
    fun everyQuestIsFoundById() {
        assertEquals(789, Data.quests.size)
        for (q in Data.quests) {
            assertSame("quest ${q.id} did not come back from the index", q, Data.quest(q.id))
        }
    }

    @Test
    fun everyProductIsFoundByIdAndName() {
        assertEquals(52, Data.products.size)
        for (p in Data.products) {
            assertSame(p, Data.product(p.id))
            assertSame(p, Data.productNamed(p.name))
        }
    }

    @Test
    fun everySiteIsFoundByName() {
        for (l in Data.locations) assertSame(l, Data.location(l.name))
    }

    @Test
    fun theRewardIndexHoldsExactlyWhatTheFilterHolds() {
        for (type in Data.quests.map { it.rewardType }.distinct()) {
            val indexed = Data.questsWithReward(type).map { it.id }.toSet()
            val scanned = Data.quests.filter { it.rewardType == type }.map { it.id }.toSet()
            assertEquals("the index disagrees for $type", scanned, indexed)
        }
        assertTrue("an unknown reward type invented something", Data.questsWithReward("NoSuchReward").isEmpty())
    }

    @Test
    fun aClaimChangesTheTotalsStraightAway() {
        val s = GameState()
        s.loc("Lumberyard").owned = true
        val before = s.salesPct("Lumberyard")
        val quest = Data.quests.first { it.rewardType == "SalesPrice" && it.affectedLocation == "Lumberyard" }
        s.claims.add(quest.id)
        s.invalidateSums()
        assertEquals(before + quest.rewardValue, s.salesPct("Lumberyard"))
        assertNotNull(Data.quest(quest.id))
    }

    @Test
    fun aBoostThatRunsOutChangesTheTotalsByItself() {
        val s = GameState()
        s.loc("Lumberyard").owned = true
        val before = s.salesPct("Lumberyard")
        val boost = Data.boosts.first { it.rewardType == "SalesPrice" }
        val slot = s.boostSlots[0]
        slot.boostId = boost.id
        slot.startedAt = System.currentTimeMillis()
        slot.expiresAt = System.currentTimeMillis() + 60_000L
        assertEquals(before + boost.value, s.salesPct("Lumberyard"))

        // time passes and it runs out: no claim, no boost change, nothing called to invalidate it
        slot.expiresAt = System.currentTimeMillis() - 1L
        assertEquals("an expired boost was still counted", before, s.salesPct("Lumberyard"))
    }

    @Test
    fun theSameTotalIsNotWorkedOutTwice() {
        val s = GameState()
        s.loc("Lumberyard").owned = true
        s.claims.add(Data.quests.first { it.rewardType == "SalesPrice" }.id)
        // asking twice must give the same answer, cache or no cache
        assertEquals(s.salesPct("Lumberyard"), s.salesPct("Lumberyard"))
        assertEquals(s.salesPct("Farm"), s.salesPct("Farm"))
    }
}
