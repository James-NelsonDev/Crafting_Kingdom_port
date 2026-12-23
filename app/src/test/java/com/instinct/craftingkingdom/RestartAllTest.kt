package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * One row restarts every automation he already owns. It calls Engine.automate, the same call the
 * automation row under each slot makes, so a restart is exactly what pressing each row does, and it
 * never reaches a slot that has no automation, so it can never buy one or spend gold.
 */
class RestartAllTest {

    private val now = 1_000_000_000_000L
    private val later = now + 20 * 60_000L

    @Before
    fun setUp() {
        ScreensStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    /** three slots at the Lumberyard and one at the Farm; two at the Lumberyard own automation */
    private fun state(): GameState {
        val s = GameState()
        s.gold = 100_000_000L
        Engine.openLocation(s, "Lumberyard")
        Engine.buySlot(s, "Lumberyard")
        Engine.buySlot(s, "Lumberyard")
        Engine.openLocation(s, "Farm")
        val logs = Data.productNamed("Logs")!!.id
        for (i in 0 until s.loc("Lumberyard").slots.size) Engine.selectProduct(s, "Lumberyard", i, logs)
        val grain = Data.productsFor("Farm").first().id
        Engine.selectProduct(s, "Farm", 0, grain)
        Engine.automate(s, "Lumberyard", 0, now)
        Engine.automate(s, "Lumberyard", 1, now)
        // the ten minutes run out, which is the moment he has to restart them
        s.loc("Lumberyard").slots[0].autoUntil = 0L
        s.loc("Lumberyard").slots[1].autoUntil = 0L
        return s
    }

    @Test
    fun restartingAllNeverBuysAutomationAndSpendsNoGold() {
        val s = state()
        val gold = s.gold
        val owned = s.locations.mapValues { (_, st) -> st.slots.map { it.automationOwned } }

        restartAll(s, null, later)

        assertEquals("gold was spent", gold, s.gold)
        for ((name, flags) in owned) {
            assertEquals("an automation was bought at $name", flags, s.locations[name]!!.slots.map { it.automationOwned })
        }
    }

    @Test
    fun itRestartsExactlyTheSlotsThatOwnIt() {
        val all = state()
        val oneByOne = state()

        restartAll(all, null, later)
        for ((name, index) in restartableSlots(oneByOne, null)) Engine.automate(oneByOne, name, index, later)

        for (name in listOf("Lumberyard", "Farm")) {
            val a = all.locations[name]!!.slots
            val b = oneByOne.locations[name]!!.slots
            assertEquals("$name has a different number of slots", b.size, a.size)
            for (i in a.indices) {
                assertEquals("$name slot ${i + 1} was restarted differently", b[i].autoUntil, a[i].autoUntil)
            }
        }
    }

    @Test
    fun aSlotWithNoAutomationIsUntouched() {
        val s = state()
        restartAll(s, null, later)
        // the third Lumberyard slot and the Farm slot were never bought automation
        assertEquals(0L, s.loc("Lumberyard").slots[2].autoUntil)
        assertEquals(0L, s.loc("Farm").slots[0].autoUntil)
        assertEquals(later + s.automationMinutesAt("Lumberyard") * 60_000L, s.loc("Lumberyard").slots[0].autoUntil)
    }

    @Test
    fun theSiteRowIsThirdAndSaysHowMany() {
        val s = state()
        val items = locationRows(s, "Lumberyard", now, act = { }, navigate = { })
        assertEquals("the way back is not first", Texts.s(R.string.back_to_map), items[1].text)
        assertEquals(Texts.s(R.string.restart_all_row, 2), items[2].text)
    }

    @Test
    fun theMapRowIsThirdAndCountsEverySite() {
        val s = state()
        Engine.automate(s, "Farm", 0, now)
        val items = mapRows(s, now, act = { }, navigate = { }, onboard = Onboarding.DONE)
        assertEquals("Options moved", Texts.s(R.string.nav_options), items[1].text)
        assertEquals(Texts.s(R.string.restart_all_map_row, 3), items[2].text)
    }

    @Test
    fun aSiteWithNoAutomationGetsNoRow() {
        val s = GameState()
        s.gold = 100_000_000L
        Engine.openLocation(s, "Lumberyard")
        Engine.selectProduct(s, "Lumberyard", 0, Data.productNamed("Logs")!!.id)
        val items = locationRows(s, "Lumberyard", now, act = { }, navigate = { })
        // the house-rule row also begins with "Restart", so this matches the restart-all row itself
        assertTrue(
            "a restart row is there with nothing to restart",
            items.none { it.text.startsWith("Restart all") || it.text == Texts.s(R.string.restart_all_row_one) }
        )
    }

    @Test
    fun theMapKeepsItsSixteenRowsWhenNoAutomationExists() {
        // MapOrderTest pins this, and a fresh map must not grow a row
        val items = mapRows(GameState(), now, act = { }, navigate = { })
        assertEquals(18, items.size)
    }
}
