package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The picker listed every good with its price, time and ingredients and marked nothing: not the one
 * the slot was already set to, and not whether choosing one would run or stall. He picked, went
 * back, and the slot told him why it was idle.
 *
 * Each row now says whether it can run or how much it is short of, and the slot's own good says so.
 * The order is the data's, because that is the order he learned.
 */
class PickerChoiceTest {

    private val site = "Lumberyard"

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun logs() = Data.productNamed("Logs")!!
    private fun timber() = Data.productNamed("Timber")!!
    private fun ladder() = Data.productNamed("Ladder")!!

    /** a Lumberyard with one slot and every recipe of the site unlocked, so the list is full */
    private fun site(products: List<Prod> = Data.productsFor(site)): GameState {
        val s = GameState()
        s.loc(site).owned = true
        for (p in products) if (p.needsRecipe) s.recipes.add(p.id)
        s.loc(site).slots.add(Slot(product = logs().id))
        return s
    }

    private fun rows(s: GameState, slot: Int = 0): List<Item> =
        pickerRows(s, site, slot, act = { }, navigate = { })

    private fun row(s: GameState, p: Prod): Item = rows(s).first { it.text.contains(p.display) }

    @Test
    fun theSlotsOwnProductIsMarked() {
        val s = site()
        assertTrue("the slot's product is not marked: ${row(s, logs()).text}", row(s, logs()).text.contains("Chosen"))
        assertFalse("a good the slot is not on is marked: ${row(s, timber()).text}", row(s, timber()).text.contains("Chosen"))
    }

    @Test
    fun aChoiceThatWouldRunSaysSo() {
        val s = site()
        assertTrue("it does not say it can run: ${row(s, logs()).text}", row(s, logs()).text.contains("can run now"))
    }

    @Test
    fun aChoiceThatWouldStallSaysHowMuchItIsShortOf() {
        val s = site()
        // nothing in storage, and timber wants three logs
        val line = row(s, timber()).text
        assertTrue("it does not say what it is short of: $line", line.contains("3 more Logs"))
        assertFalse("it still promises it can run: $line", line.contains("can run now"))
    }

    @Test
    fun onlyWhatIsMissingIsNamed() {
        val s = site()
        s.storage[logs().id] = 0
        s.storage[Data.productNamed("Timber")!!.id] = 2
        // the ladder wants two timber and two leather: the timber is there, the leather is not
        val line = row(s, ladder()).text
        assertTrue("the missing leather is not named: $line", line.contains("2 more Leather"))
        assertFalse("a good he has is called missing: $line", line.contains("more Timber"))
    }

    @Test
    fun havingEnoughSaysItCanRun() {
        val s = site()
        s.storage[logs().id] = 3
        assertTrue("it does not notice the logs: ${row(s, timber()).text}", row(s, timber()).text.contains("can run now"))
    }

    @Test
    fun theOrderIsTheDataOrder() {
        val s = site()
        val expected = Data.productsFor(site).map { it.display }
        // every product row is a button, and the way back is the last of them
        val seen = rows(s).drop(1).filter { it.action != null }.dropLast(1).map { it.text }
        assertEquals("the picker reordered the goods", expected.size, seen.size)
        for (i in expected.indices) {
            assertTrue("row $i is not ${expected[i]}: ${seen[i]}", seen[i].contains(expected[i]))
        }
    }

    @Test
    fun aLockedGoodKeepsItsUnlockRowAndSaysNothingAboutRunning() {
        val s = GameState()
        s.loc(site).owned = true
        s.loc(site).slots.add(Slot(product = logs().id))
        // no recipes: timber is still locked
        val line = row(s, timber()).text
        assertTrue("the unlock row lost its price: $line", line.contains("unlock for"))
        assertFalse("a locked good talks about running: $line", line.contains("can run now"))
    }

    @Test
    fun choosingARowStillSetsTheSlot() {
        val s = site()
        row(s, timber()).action!!.invoke()
        assertEquals("the slot was not set", timber().id, s.loc(site).slots[0].product)
    }

    @Test
    fun theScreenBuildsItFromThisFunction() {
        val src = File("src/main/java/com/instinct/craftingkingdom/MainActivity.kt").readText()
        assertTrue("the picker is not built from its own rows", src.contains("pickerRows(s, screen.location, screen.slot, act, navigate, spendArmed, spendTap)"))
    }
}
