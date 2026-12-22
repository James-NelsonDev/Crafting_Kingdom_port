package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The RefreshAll reward. There is one for each site, given for owning ten slots there, and until
 * now it was a spoken line and nothing else: nothing in the engine read the reward at all. Each one
 * now adds five minutes to every automation bought at the site it names, which is always worth
 * something, unlike a one-off restart of automations he may not have bought yet.
 */
class RefreshRewardTest {

    private val now = 1_000_000_000_000L

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun refreshQuests(): List<QuestDef> = Data.quests.filter { it.rewardType == "RefreshAll" }

    @Test
    fun thereIsOneForEachSite() {
        assertEquals(8, refreshQuests().size)
        assertEquals(Data.locations.map { it.name }.toSet(), refreshQuests().map { it.affectedLocation }.toSet())
    }

    @Test
    fun aRefreshRewardAddsFiveMinutesAtItsOwnSiteOnly() {
        val s = GameState()
        assertEquals(10, s.automationMinutesAt("Furnace"))
        assertEquals(10, s.automationMinutesAt("Farm"))
        s.claims.add(Data.quest("RefreshAll_Furnace")!!.id)
        assertEquals("the Furnace did not get its five minutes", 15, s.automationMinutesAt("Furnace"))
        assertEquals("the Farm got the Furnace's reward", 10, s.automationMinutesAt("Farm"))
        assertEquals("the reward leaked into the ladder's own minutes", 10, s.automationMinutes())
    }

    @Test
    fun theAutomationHeBuysRunsForThoseMinutes() {
        val s = GameState()
        s.gold = 1_000_000L
        s.claims.add(Data.quest("RefreshAll_Furnace")!!.id)
        Engine.openLocation(s, "Furnace")
        // Metal needs a recipe, but the original game made it a free one
        val metal = Data.productNamed("Metal")!!
        Engine.unlockRecipe(s, "Furnace", metal.id)
        Engine.selectProduct(s, "Furnace", 0, metal.id)
        Engine.automate(s, "Furnace", 0, now)
        val slot = s.loc("Furnace").slots[0]
        assertEquals(now + 15 * 60_000L, slot.autoUntil)
    }

    @Test
    fun everyRefreshRewardIsOnAQuestHeCanFinish() {
        // ten slots at one site, which the tables price
        for (q in refreshQuests()) {
            assertEquals("${q.id} is not a ten slot step", 10L, q.taskValue)
            assertEquals("MinStationCount", q.taskType)
            assertTrue("${q.id} names no site", q.affectedLocation != "None")
        }
    }
}
