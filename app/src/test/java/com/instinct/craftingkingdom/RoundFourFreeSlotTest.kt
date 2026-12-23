package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The estate hands him a free slot every level from twenty-one, and until now there was no way to
 * put one anywhere: the engine had placeFreeSlot, the build message named the slot, and no screen
 * offered the action. The row lives on the site's own screen, where he is already looking at the
 * slots it will join.
 */
class RoundFourFreeSlotTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun rows(s: GameState, site: String, act: (Msg) -> Unit = {}): List<Item> =
        locationRows(s, site, 0L, act = act, navigate = { })

    private fun freeRow(s: GameState, site: String, act: (Msg) -> Unit = {}): Item? =
        rows(s, site, act).firstOrNull { it.text.contains("free slot", ignoreCase = true) }

    @Test
    fun theRowIsThereOnlyWhenASlotIsWaiting() {
        val s = GameState()
        s.loc("Lumberyard").owned = true
        assertTrue("a row appeared with no free slot", freeRow(s, "Lumberyard") == null)
        s.freeSlots = 1
        assertTrue("a free slot is waiting and there is no row", freeRow(s, "Lumberyard") != null)
        s.freeSlots = 3
        val row = freeRow(s, "Lumberyard")!!
        assertTrue("the row does not say how many are waiting: ${row.text}", row.text.contains("3"))
    }

    @Test
    fun placingItRaisesThatSitesSlotsByOneAndSpendsTheFreeOne() {
        val s = GameState()
        s.loc("Lumberyard").owned = true
        val before = s.loc("Lumberyard").slots.size
        s.freeSlots = 1
        var said: Msg? = null
        val row = freeRow(s, "Lumberyard") { said = it }!!
        row.action!!.invoke()
        assertEquals("the site did not gain a slot", before + 1, s.loc("Lumberyard").slots.size)
        assertEquals("the free slot was not spent", 0, s.freeSlots)
        assertTrue("nothing was said", said != null)
        assertFalse("the row is still there with nothing waiting", freeRow(s, "Lumberyard") != null)
    }

    @Test
    fun thePlaceAtAnUnownedSiteIsRefusedAndKeepsTheSlot() {
        val s = GameState()
        s.freeSlots = 1
        val said = Engine.placeFreeSlot(s, "Lumberyard")
        assertEquals("the slot was spent on a site he does not own", 1, s.freeSlots)
        assertEquals("a slot was added to a site he does not own", 0, s.loc("Lumberyard").slots.size)
        assertTrue("nothing was said", said != null)
    }
}
