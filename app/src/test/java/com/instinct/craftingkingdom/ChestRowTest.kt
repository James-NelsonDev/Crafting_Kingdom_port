package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The chest row said only "Treasure chest on the map. Open it", so he had no idea what was in it.
 * It now says what it holds, and the figure has to be the one opening it actually pays.
 */
class ChestRowTest {

    private val now = 1_000_000_000_000L

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun withChest(): GameState {
        val s = GameState()
        s.chestAt = now - 1_000L
        s.chestGold = 640L
        s.chestIndex = 3
        return s
    }

    @Test
    fun theRowSaysWhatTheChestHolds() {
        val s = withChest()
        val row = mapRows(s, now, act = { }, navigate = { }).first { it.text.startsWith("Treasure chest") }
        assertTrue("no amount in: ${row.text}", row.text.contains(Engine.fmt(Engine.chestValue(s))))
    }

    @Test
    fun theFigureIsWhatOpeningItPays() {
        val s = withChest()
        val promised = Engine.chestValue(s)
        val before = s.gold
        Engine.openChest(s, now)
        assertEquals("the row promised a different amount than it paid", promised, s.gold - before)
    }

    @Test
    fun aChestRewardIsInTheFigure() {
        // a quest reward raises what chests hold, so the row has to follow it
        val plain = withChest()
        val better = withChest()
        val q = Data.quests.first { it.rewardType == "TreasureChestValue" && it.rewardValue > 0 }
        better.claims.add(q.id)
        assertTrue("the reward did not raise the chest", Engine.chestValue(better) > Engine.chestValue(plain))
        val row = mapRows(better, now, act = { }, navigate = { }).first { it.text.startsWith("Treasure chest") }
        assertTrue("the row did not follow the reward: ${row.text}", row.text.contains(Engine.fmt(Engine.chestValue(better))))
    }

    @Test
    fun theRowIsStillPressable() {
        val s = withChest()
        val row = mapRows(s, now, act = { }, navigate = { }).first { it.text.startsWith("Treasure chest") }
        assertTrue("the chest cannot be opened any more", row.action != null)
    }
}
