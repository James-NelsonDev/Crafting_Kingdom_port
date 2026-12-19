package com.instinct.craftingkingdom

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Automation used to announce every cycle it finished, so a three second product talked every three
 * seconds for the whole ten minutes. It is quiet now: the one thing he hears about is the store
 * filling up, and that says what is in there so he knows what to sell.
 */
class QuietAutomationTest {

    private val now = 1_000_000_000_000L

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun automated(): GameState {
        val s = GameState()
        s.gold = 10_000_000
        Engine.openLocation(s, "Lumberyard")
        s.storageCap = 1_000
        Engine.selectProduct(s, "Lumberyard", 0, 1) // Logs, no ingredients
        Engine.automate(s, "Lumberyard", 0, now)
        return s
    }

    @Test
    fun aCycleAutomationFinishesByItselfSaysNothing() {
        val s = automated()
        val r = Engine.tick(s, now + 10_000)
        assertNotNull("the tick did not run at all", r)
        assertNull("automation announced its cycle: ${r?.message?.text()}", r?.message)
        assertTrue("the cycle did not happen", (s.storage[1] ?: 0) > 0)
    }

    @Test
    fun tenSecondsOfAutomationStaysSilent() {
        val s = automated()
        var spoke = 0
        for (t in 1..10) if (Engine.tick(s, now + t * 1_000L)?.message != null) spoke++
        assertTrue("it spoke $spoke times in ten seconds of automation", spoke == 0)
    }

    @Test
    fun aProductionHeStartedStillSaysItIsDone() {
        val s = GameState()
        Engine.openLocation(s, "Lumberyard")
        s.storageCap = 1_000
        Engine.selectProduct(s, "Lumberyard", 0, 1)
        Engine.startProduction(s, "Lumberyard", 0, now)
        val r = Engine.tick(s, now + 10_000)
        assertNotNull("a finished production said nothing", r?.message)
        assertTrue("it does not say what is done", r!!.message!!.text().contains(Data.displayOf("Logs")))
    }

    @Test
    fun aFullStoreIsAnnouncedOnceWithWhatIsInIt() {
        val s = automated()
        // two kinds in a store with room for exactly two: the next cycle cannot land
        s.storage[1] = 1
        s.storage[5] = 1
        s.storageCap = 2
        val first = Engine.tick(s, now + 10_000)
        assertNotNull("the full store was not announced", first?.message)
        val said = first!!.message!!.text()
        assertTrue("it does not name the Logs: $said", said.contains(Data.displayOf("Logs")))
        assertTrue("it does not name the Grain: $said", said.contains(Data.displayOf("Grain")))
        assertTrue("it does not give a count: $said", said.contains("1"))

        val again = Engine.tick(s, now + 11_000)
        assertNull("the full store was announced twice: ${again?.message?.text()}", again?.message)
    }

    @Test
    fun pressingASlotWithAFullStoreSaysWhatIsInThere() {
        val s = automated()
        s.storageCap = 2
        s.storage[1] = 1
        s.storage[5] = 1
        val m = Engine.startProduction(s, "Lumberyard", 0, now)
        assertTrue("the refusal does not name the Logs: ${m.text()}", m.text().contains(Data.displayOf("Logs")))
        assertFalse("the refusal says nothing about room: ${m.text()}", m.text().isEmpty())
    }
}
