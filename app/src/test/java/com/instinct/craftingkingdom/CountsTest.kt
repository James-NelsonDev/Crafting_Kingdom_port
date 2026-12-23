package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * A count of one reads as one thing.
 *
 * There was no plural resource in the project at all, so a fresh game said "1 slots" on the map,
 * "1 quests in this category" on the castle and "1 minutes longer automation" on a quest. Each row
 * that carries a count now goes through [Counts], and these tests render a count of one through
 * every one of those builders: a helper that nothing calls would be dead code, and this is what
 * proves each one calls it.
 */
class CountsTest {

    private val now = 1_000_000_000_000L

    @Before
    fun setUp() {
        ScreensStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun assertOneOf(thing: String, line: String) {
        assertTrue("the line does not say one $thing: $line", line.contains("1 $thing"))
        assertFalse("the line says a plural for one: $line", line.contains("1 ${thing}s"))
    }

    @Test
    fun theMapRowOfASiteWithOneSlotSaysOneSlot() {
        val line = siteRowText("Lumberyard", 1, 1)
        assertOneOf("slot", line)
        assertTrue("the row lost the site: $line", line.contains("Lumberyard"))
        assertTrue("the row lost the count that is producing: $line", line.contains("1 producing"))
    }

    @Test
    fun theMapRowStillCountsPastOne() {
        assertTrue(siteRowText("Lumberyard", 3, 2).contains("3 slots"))
    }

    @Test
    fun aCategoryHoldingOneQuestSaysOneQuest() {
        // every chest quest is one chain, so the chests board holds exactly one step
        val rows = castleRows(GameState(), "Chests", false, { }, { }, { }, { }, { })
        val line = rows.first { it.text == Texts.s(R.string.quests_in_category, Counts.quests(1)) }.text
        assertOneOf("quest", line)
    }

    @Test
    fun theNoticeForOneQuestSaysOneQuest() {
        val notices = Notices()
        val s = quietState()
        notices.diff(s, now)
        // enough gold finishes the first step of the bank ladder, and one step is one quest
        s.gold = 1_000_000_000L
        val msg = notices.diff(s, now + 12_000L)
        assertNotNull("a claimable quest went unmentioned", msg)
        val text = msg!!.text()
        assertOneOf("quest", text)
        assertTrue("the notice lost what to do about it: $text", text.contains("ready to claim"))
    }

    @Test
    fun aRewardOfOneMinuteSaysOneMinute() {
        val quest = QuestDef(
            id = "CountsTest_Automation", group = "CountsTest", index = 0,
            taskType = "MinSold", taskProduct = "Logs", taskValue = 10L,
            rewardType = "AutomationDuration", rewardValue = 1,
            affectedProduct = "", affectedLocation = "None"
        )
        val line = Engine.describeQuest(GameState(), quest)
        assertOneOf("minute", line)
        assertTrue("the reward lost its noun: $line", line.contains("longer automation"))
    }

    @Test
    fun aBoostRewardOfOneMinuteSaysOneMinute() {
        val quest = QuestDef(
            id = "CountsTest_Boost", group = "CountsTest", index = 0,
            taskType = "MinSold", taskProduct = "Logs", taskValue = 10L,
            rewardType = "QuickBoostDuration", rewardValue = 1,
            affectedProduct = "", affectedLocation = "None"
        )
        val line = Engine.describeQuest(GameState(), quest)
        assertOneOf("minute", line)
        assertTrue("the reward lost its noun: $line", line.contains("longer boosts"))
    }

    @Test
    fun theCodexHeadersSayOneOfEach() {
        assertEquals("Codex. Estate, 1 level.", codexHeading(Codex.ESTATE, "", 1, 1, 0, 1, 1))
        assertEquals(
            "Codex. Chains, 1 good that ends a chain, deepest first.",
            codexHeading(Codex.CHAINS, "", 1, 1, 0, 1, 1)
        )
        assertEquals(
            "Codex. Products, 1 good at 1 site. Choose a site.",
            codexHeading(Codex.PRODUCTS, "", 1, 1, 0, 1, 1)
        )
        assertEquals("Codex. Lumberyard, 1 product.", codexHeading(Codex.PRODUCTS, "Lumberyard", 1, 1, 1, 1, 1))
    }

    @Test
    fun theCodexHeadersStillCountPastOne() {
        val line = codexHeading(Codex.ESTATE, "", 48, 8, 6, 14, 52)
        assertTrue(line, line.contains("14 levels"))
    }

    /** the quiet state the notices tests use: nothing to say until something changes */
    private fun quietState(): GameState {
        val s = GameState()
        s.storageCap = 10_000
        s.gold = 1_000L
        return s
    }
}
