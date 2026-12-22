package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Duration rewards name a site, so one total over the whole map told him the wrong number on every
 * site screen and in the codex.
 */
class AutomationMinutesTest {

    private val now = 1_000_000_000_000L

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    @Test
    fun everySiteIsToldWhatItIsPaid() {
        val s = GameState()
        val mine = Data.quests.first { it.rewardType == "AutomationDuration" && it.affectedLocation == "Farm" }
        s.claims.add(mine.id)
        s.invalidateSums()
        // a duration reward names the site whose minutes it buys, and the row says what
        // Engine.automate actually pays there, so the row and the purchase agree
        assertEquals(Tuning.AUTOMATION_MINUTES + mine.rewardValue, s.automationMinutesAt("Farm"))
        assertEquals(Tuning.AUTOMATION_MINUTES, s.automationMinutesAt("Quarry"))
    }

    @Test
    fun theAutomationHeBuysAtTheFarmRunsForTheFarmsMinutes() {
        val s = GameState()
        s.gold = 1_000_000L
        val mine = Data.quests.first { it.rewardType == "AutomationDuration" && it.affectedLocation == "Farm" }
        s.claims.add(mine.id)
        s.invalidateSums()
        Engine.openLocation(s, "Farm")
        val grain = Data.productNamed("Grain")!!
        Engine.selectProduct(s, "Farm", 0, grain.id)
        Engine.automate(s, "Farm", 0, now)
        val slot = s.loc("Farm").slots[0]
        assertEquals(now + (Tuning.AUTOMATION_MINUTES + mine.rewardValue) * 60_000L, slot.autoUntil)
    }

    @Test
    fun aRewardThatNamesNoSiteCountsEverywhere() {
        val s = GameState()
        val everywhere = Data.quests.firstOrNull { it.rewardType == "AutomationDuration" && it.affectedLocation == "None" }
        assertTrue("the data no longer has an every-site duration reward", everywhere != null)
        s.claims.add(everywhere!!.id)
        s.invalidateSums()
        assertEquals(Tuning.AUTOMATION_MINUTES + everywhere.rewardValue, s.automationMinutesAt("Farm"))
        assertEquals(Tuning.AUTOMATION_MINUTES + everywhere.rewardValue, s.automationMinutesAt("Mine"))
    }

    @Test
    fun theAutomationRowUsesTheSitesOwnMinutes() {
        val s = GameState()
        s.loc("Farm").owned = true
        s.loc("Farm").slots.add(Slot())
        val mine = Data.quests.first { it.rewardType == "AutomationDuration" && it.affectedLocation == "Farm" }
        s.claims.add(mine.id)
        s.invalidateSums()
        val row = AutomationLabel.of(s, 1, "Farm", 0)
        assertTrue(
            "the row does not say the Farm's minutes: $row",
            row.contains((Tuning.AUTOMATION_MINUTES + mine.rewardValue).toString())
        )
    }
}
