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
        // Engine.automate pays the whole-map total, so the row has to say the same number
        assertEquals(s.automationMinutes(), s.automationMinutesAt("Farm"))
        assertEquals(s.automationMinutes(), s.automationMinutesAt("Quarry"))
        assertEquals(Tuning.AUTOMATION_MINUTES + mine.rewardValue, s.automationMinutesAt("Quarry"))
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
