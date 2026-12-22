package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Options belongs at the top of the map: for him that is the first thing he reaches when he
 * swipes from the top of the screen. Everything below it keeps the order he set.
 */
class MapOrderTest {

    private val now = 1_000_000_000_000L

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun rows(s: GameState): List<Item> = mapRows(s, now, act = { }, navigate = { })

    @Test
    fun optionsIsTheFirstRowAfterTheHeading() {
        val items = rows(GameState())
        assertTrue("the first row is no longer the heading", items[0].isHeading)
        assertEquals(Texts.s(R.string.nav_options), items[1].text)
    }

    @Test
    fun theRestOfTheMapKeepsHisOrder() {
        val items = rows(GameState())
        val spoken = items.drop(2).map { it.text }
        assertEquals(Texts.s(R.string.nav_city), spoken[0])
        assertEquals(Texts.s(R.string.nav_castle), spoken[1])
        assertTrue("boosts moved", spoken[2].startsWith("Boosts"))
        assertTrue("princess moved", spoken[3].startsWith("Princess"))
        assertTrue("estate moved", spoken[4].startsWith("Estate"))
        // then the codex, the statistics and the help, below the estate and above the sites
        assertEquals(Texts.s(R.string.nav_codex), spoken[5])
        assertEquals(Texts.s(R.string.nav_statistics), spoken[6])
        assertEquals(Texts.s(R.string.nav_help), spoken[7])
        // then the eight sites, in his order, and nothing after them
        assertEquals(16, spoken.size)
        assertTrue("options is still at the bottom as well", !spoken.drop(8).contains(Texts.s(R.string.nav_options)))
    }

    @Test
    fun aChestNeverLandsAboveOptions() {
        val s = GameState()
        s.chestAt = now - 1000L
        s.chestIndex = -1
        val items = rows(s)
        assertEquals(Texts.s(R.string.nav_options), items[1].text)
        assertEquals(Texts.s(R.string.nav_chest, Engine.fmt(Engine.chestValue(s))), items[2].text)
    }
}
