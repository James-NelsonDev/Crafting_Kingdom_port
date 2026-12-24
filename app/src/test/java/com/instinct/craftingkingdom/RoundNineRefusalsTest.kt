package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Round nine, branch three: the refusal that knows less than the row.
 *
 * `R8-J2`: tapping a stalled slot said "Not enough ingredients for Barrel" while the row he had just
 * tapped said "It needs 2 Oak Logs and you have 1". `R8-J3`: every boost slot busy said four words
 * and no time, when the screen holds every expiry.
 *
 * Both tests here would have failed before this branch: the old refusal named only the product, and
 * the old boost refusal had no time in it at all.
 */
class RoundNineRefusalsTest {

    private val now = 1_700_000_000_000L
    private val yard = "Lumberyard"

    @Before
    fun setUp() {
        ScreensStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun site(slots: Int = 1): GameState {
        val s = GameState()
        s.gold = 1_000_000L
        s.storageCap = 10_000
        Engine.openLocation(s, yard)
        val st = s.loc(yard)
        while (st.slots.size < slots) st.slots.add(Slot())
        return s
    }

    // ---- R8-J2: the stalled slot --------------------------------------------------------------

    @Test
    fun aStalledSlotRefusalNamesTheIngredientAndBothCounts() {
        val s = site()
        val barrel = Data.productNamed("Barrel")!!
        val missing = SlotStatus.missingIngredient(s, barrel)
        assertNotNull("this fixture is not short of anything, so the test proves nothing", missing)
        s.loc(yard).slots[0].product = barrel.id
        val msg = Engine.startProduction(s, yard, 0, now)
        val text = msg.text()
        // would have failed before this branch, which said only "Not enough ingredients for Barrel."
        assertTrue("the refusal does not name the product: $text", text.contains(barrel.display))
        assertTrue("the refusal does not name the ingredient: $text", text.contains(missing!!.name))
        assertTrue("the refusal does not say what it needs: $text", text.contains(missing.need.toString()))
        assertTrue("the refusal does not say what he holds: $text", text.contains(missing.held.toString()))
        assertFalse("the refusal is still the old sentence", text == Texts.s(R.string.not_enough_ingredients, barrel.display))
    }

    @Test
    fun theRefusalAndTheRowSayTheSameNumbers() {
        val s = site()
        val barrel = Data.productNamed("Barrel")!!
        s.loc(yard).slots[0].product = barrel.id
        val row = locationRows(s, yard, now, act = { }, navigate = { }).first { it.text.startsWith("Slot 1,") }.text
        val refusal = Engine.startProduction(s, yard, 0, now).text()
        val missing = SlotStatus.missingIngredient(s, barrel)!!
        // both carry the same three facts: the ingredient, what it needs, what he has
        for (fact in listOf(missing.name, missing.need.toString(), missing.held.toString())) {
            assertTrue("the row lost $fact: $row", row.contains(fact))
            assertTrue("the refusal lost $fact: $refusal", refusal.contains(fact))
        }
    }

    @Test
    fun aSlotWithEverythingItNeedsIsNotRefused() {
        val s = site()
        val logs = Data.productNamed("Logs")!!
        s.storage[logs.id] = 10
        s.loc(yard).slots[0].product = logs.id
        val msg = Engine.startProduction(s, yard, 0, now)
        assertTrue("a slot that could start was refused: ${msg.text()}", !msg.text().contains("Not enough"))
    }

    // ---- R8-J3: all boost slots busy ---------------------------------------------------------

    @Test
    fun allBoostSlotsBusySaysWhenTheFirstFrees() {
        val s = site()
        // every slot busy, the first of them freeing in four minutes. The expiries are set from
        // the real clock because the tap reads the real clock: the row is built with a fixed now,
        // the refusal is said when he presses it.
        val at = System.currentTimeMillis()
        for ((i, slot) in s.boostSlots.withIndex()) {
            val b = Data.boosts.first { it.rewardType == "SalesPrice" }
            slot.boostId = b.id
            slot.startedAt = at
            slot.expiresAt = at + (i + 1) * 4 * 60_000L
        }
        var acted: Msg? = null
        val rows = boostRows(s, now, act = { acted = it }, navigate = { })
        val row = rows.first { it.action != null }
        row.action!!.invoke()
        val text = acted!!.text()
        // would have failed before this branch: the refusal was four words with no time in it
        assertTrue("the refusal does not say when one frees: $text", text.contains("4 minutes"))
        assertEquals(
            "the refusal is not the new one",
            Texts.s(R.string.all_boost_slots_busy_until, "4 minutes"),
            text
        )
    }

    @Test
    fun aBusyBoostsRefusalWithNoExpiryStaysThePlainOne() {
        val s = site()
        // a slot marked busy with no expiry is not something the game can produce, but the refusal
        // must not print a time it does not have
        for (slot in s.boostSlots) {
            slot.boostId = "none-such"
            slot.expiresAt = 0L
        }
        var acted: Msg? = null
        val rows = boostRows(s, now, act = { acted = it }, navigate = { })
        val row = rows.firstOrNull { it.action != null } ?: return
        row.action!!.invoke()
        val text = acted?.text() ?: return
        assertFalse("a time was invented: $text", text.contains("frees in"))
    }
}
