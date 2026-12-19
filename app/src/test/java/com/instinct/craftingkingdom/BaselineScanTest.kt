package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The baseline scan runs once a second for the whole time the app is open, and it used to walk all
 * 725 quests and, for each of them, all 725 again. It now only runs when a claim opens a new step,
 * and it looks at the dozen quests in a chain rather than all of them. Nothing about which steps
 * count from zero may change.
 */
class BaselineScanTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    @Test
    fun everyOpenAccumulatingQuestHasABaseline() {
        val s = GameState()
        Engine.openLocation(s, "Lumberyard")
        Engine.ensureBaselines(s)
        for (q in Engine.questBoard(s, "All").map { it.first }) {
            if (q.taskType !in setOf("MinSold", "MinProduced")) continue
            assertNotNull("${q.id} has no baseline", s.questBaseline[q.id])
        }
    }

    @Test
    fun aClaimOpensTheNextStepWithAFreshBaseline() {
        val s = GameState()
        Engine.openLocation(s, "Lumberyard")
        Engine.ensureBaselines(s)
        val first = Engine.questBoard(s, "All").map { it.first }
            .first { it.taskType == "MinSold" }
        s.sold[Data.productNamed(Engine.questProduct(s, first))!!.id] = first.taskValue
        assertTrue("the step would not claim", Engine.isComplete(s, first))
        Engine.claim(s, first.id)
        Engine.ensureBaselines(s)
        val next = Engine.questBoard(s, "All").map { it.first }
            .firstOrNull { it.group == first.group && it.index > first.index }
        assertNotNull("the next step did not open", next)
        assertNotNull("the next step has no baseline", s.questBaseline[next!!.id])
        assertEquals("the new step did not start from zero", 0L, Engine.questProgress(s, next))
    }

    @Test
    fun theScanStillRunsAfterAnAscendClearsTheBaselines() {
        val s = GameState()
        Engine.openLocation(s, "Lumberyard")
        Engine.ensureBaselines(s)
        s.sold[1] = 500
        Engine.ascend(s)
        assertTrue("the baselines were not cleared", s.questBaseline.isEmpty())
        Engine.ensureBaselines(s)
        assertTrue("the scan did not run again after an ascend", s.questBaseline.isNotEmpty())
    }

    @Test
    fun aChainIsOnlyAsOpenAsItsClaimedSteps() {
        val s = GameState()
        val deep = Data.quests.first { it.index >= 2 }
        assertTrue("a deep step is open with nothing claimed", !Engine.chainUnlocked(s, deep))
        for (q in Data.quests.filter { it.group == deep.group && it.index < deep.index }) s.claims.add(q.id)
        assertTrue("a step stays shut with everything below it claimed", Engine.chainUnlocked(s, deep))
    }
}
