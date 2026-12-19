package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The automation row asked him to spend gold without saying what the gold buys. It now says how
 * long the automation runs, which is the number he needs before saying yes.
 */
class AutomationLabelTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun site(): GameState {
        val s = GameState()
        s.gold = 10_000_000
        Engine.openLocation(s, "Lumberyard")
        Engine.selectProduct(s, "Lumberyard", 0, 1)
        return s
    }

    @Test
    fun thePriceRowSaysHowLongItRuns() {
        val s = site()
        val line = AutomationLabel.of(s, 1, "Lumberyard", 0)
        assertTrue("no minutes: $line", line.contains(s.automationMinutes().toString()))
        assertTrue("no price: $line", line.contains(Engine.fmt(s.automationPrice("Lumberyard", 0))))
        assertTrue("no slot number: $line", line.contains("1"))
    }

    @Test
    fun theFreeRestartAlsoSaysHowLongItRuns() {
        val s = site()
        s.loc("Lumberyard").slots[0].automationOwned = true
        val line = AutomationLabel.of(s, 2, "Lumberyard", 0)
        assertTrue("it still asks for money: $line", line.contains("free"))
        assertTrue("no minutes: $line", line.contains(s.automationMinutes().toString()))
    }

    private fun longerAutomation(s: GameState): GameState {
        // a quest reward lengthens automation, so the number has to come from the game, not a constant
        val q = Data.quests.first { it.rewardType == "AutomationDuration" && it.rewardValue > 0 }
        s.claims.add(q.id)
        return s
    }

    @Test
    fun theMinutesFollowWhatHeHasEarned() {
        val s = site()
        s.loc("Lumberyard").slots[0].automationOwned = true
        val before = AutomationLabel.of(s, 1, "Lumberyard", 0)
        val after = AutomationLabel.of(longerAutomation(s), 1, "Lumberyard", 0)
        assertTrue("the row did not follow the longer automation: $before vs $after", before != after)
    }

    @Test
    fun theLongerAutomationIsTheOneThatIsSpoken() {
        val s = longerAutomation(site())
        val line = AutomationLabel.of(s, 1, "Lumberyard", 0)
        assertEquals(
            Texts.s(R.string.automation_buy, 1, Engine.fmt(s.automationPrice("Lumberyard", 0)), s.automationMinutes()),
            line
        )
        assertTrue("the minutes are wrong: $line", line.contains(s.automationMinutes().toString()))
    }

    @Test
    fun theSiteScreenUsesIt() {
        val src = File("src/main/java/com/instinct/craftingkingdom/MainActivity.kt").readText()
        assertTrue("the site screen does not use it", src.contains("AutomationLabel.of(s, index + 1, screen.name, index)"))
    }
}
