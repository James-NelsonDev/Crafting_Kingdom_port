package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/** The estate says how much of each required good he already has, in the order it asks for them. */
class EstateHeldTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    @Test
    fun itStartsWithNothingHeld() {
        val s = GameState()
        val held = Engine.estateHeld(s)
        assertEquals(2, held.size)
        assertTrue("a fresh game should hold none of what level 1 asks for", held.all { it == 0 })
    }

    @Test
    fun itReportsWhatIsInStorageInTheOrderAskedFor() {
        val s = GameState()
        val req = Engine.estateRequirements(s)!!.first
        s.storage[Data.productNamed(req[0].first)!!.id] = 40
        s.storage[Data.productNamed(req[1].first)!!.id] = 7
        assertEquals(listOf(40, 7), Engine.estateHeld(s))
    }

    @Test
    fun itFollowsTheLevelHeIsOn() {
        val s = GameState()
        s.estateLevelsBuilt = 1
        s.estateLevel = 1
        val req = Engine.estateRequirements(s)!!.first
        val id = Data.productNamed(req[0].first)!!.id
        s.storage[id] = 123
        assertEquals(123, Engine.estateHeld(s).first())
    }

    @Test
    fun aFinishedEstateHoldsNothingBecauseThereIsNothingLeft() {
        val s = GameState()
        s.estateLevelsBuilt = Data.homesteadLevels.size
        s.estateLevel = s.estateLevelsBuilt
        assertTrue(Engine.estateHeld(s).isEmpty())
    }

    @Test
    fun theScreenShowsIt() {
        // the estate rows live in their own file so they can be tested without a screen
        val src = File("src/main/java/com/instinct/craftingkingdom/EstateScreen.kt").readText()
        assertTrue(src.contains("Engine.estateHeld(s)"))
        assertTrue(src.contains("R.string.estate_have"))
    }
}
