package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The statistics: the numbers a player has run up. The quest ladder is the completion bar a blind
 * player can actually hear, so it has to be there and it has to be the whole ladder.
 */
class StatisticsScreenTest {

    @Before
    fun setUp() {
        ScreensStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun rows(s: GameState, best: Long = 0L, played: Long = 0L): List<Item> =
        statisticsRows(s, best, played) {}

    @Test
    fun theQuestBarIsTheWholeLadder() {
        val s = GameState()
        for (q in Data.quests.take(512)) s.claims.add(q.id)
        val items = rows(s)
        val quests = items.first { it.text.startsWith(Texts.s(R.string.stats_quests).substringBefore('%')) }
        assertTrue("no quests done: ${quests.text}", quests.text.contains("512"))
        assertTrue("not the whole ladder: ${quests.text}", quests.text.contains(Data.quests.size.toString()))
        // 512 of 789 is 64 percent, and it says so
        assertTrue("no percentage: ${quests.text}", quests.text.contains((512L * 100L / Data.quests.size).toString()))
    }

    @Test
    fun everyCounterHeWasPromisedIsOnTheScreen() {
        val s = GameState()
        s.chestsOpened = 12
        s.boostsUsed = 34
        s.ascensions = 2
        s.produced[1] = 1_000L
        s.sold[1] = 900L
        val items = rows(s, best = 42_000L, played = 3L * 60L * 60L * 1000L + 20L * 60L * 1000L)
        val all = items.joinToString(" | ") { it.text }
        for (want in listOf("12", "34", "1000", "900", "42000")) {
            assertTrue("$want is missing: $all", all.contains(want))
        }
        // the round, and the time played in words
        assertTrue("no round: $all", all.contains("3"))
        assertTrue("no hours played: $all", all.contains("3 hours"))
        assertTrue("no minutes played: $all", all.contains("20 minutes"))
    }

    @Test
    fun bigCountsAreWrittenInFullWords() {
        val s = GameState()
        s.produced[1] = 2_500_000L
        val all = rows(s).joinToString(" | ") { it.text }
        assertTrue("millions were abbreviated: $all", all.contains("2.5 million"))
    }

    @Test
    fun aFreshRoundStillSaysSomething() {
        val all = rows(GameState()).joinToString(" | ") { it.text }
        assertFalse("a counter came back empty", all.contains(",, "))
        for (item in rows(GameState())) {
            assertFalse("a row is empty", item.text.isBlank())
            assertFalse("a placeholder was left in: ${item.text}", item.text.contains("%1$"))
        }
        // nothing done yet, so nought of the ladder and nought percent
        assertTrue("the quests row is wrong: $all", all.contains("0 of ${Data.quests.size}"))
    }

    @Test
    fun theScreenHeadsUpAndGoesBack() {
        val items = rows(GameState())
        assertTrue("no heading", items.first().isHeading)
        assertTrue("no way back", items.any { it.text == Texts.s(R.string.back_to_map) })
        assertEquals(Data.quests.size, 789)
    }
}
