package com.instinct.craftingkingdom

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Three rules the panel asked for: a chest is only news while he is off the map, the notices keep a
 * gap so a busy game cannot talk every few seconds, and the quest ladder is not walked on every tick.
 */
class NoticesRulesTest {

    private val now = 1_700_000_000_000L

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun state(): GameState = GameState().also { it.princessLastGiftDay = now / 86_400_000L }

    @Test
    fun aChestOnTheMapIsNotAnnounced() {
        val notices = Notices()
        val s = state()
        s.chestAt = now + 1_000L
        notices.diff(s, now, onMap = true)
        assertNull("a chest he can already hear was announced", notices.diff(s, now + 2_000L, onMap = true))
        // and the same chest is news the moment he is somewhere else
        val elsewhere = notices.diff(s, now + 3_000L, onMap = false)
        assertNotNull("a chest waiting off the map went unmentioned", elsewhere)
        assertTrue(elsewhere!!.text().contains(Texts.s(R.string.notice_chest)))
    }

    @Test
    fun noticesKeepAGapBetweenLines() {
        val notices = Notices()
        val s = state()
        s.chestAt = now + 1_000L
        notices.diff(s, now, onMap = false)
        assertNotNull(notices.diff(s, now + 2_000L, onMap = false))
        // the day turns straight after: the gift waits for the gap instead of talking over it
        s.princessLastGiftDay = 0L
        assertNull("a second line came straight after the first", notices.diff(s, now + 4_000L, onMap = false))
        val later = notices.diff(s, now + 30_000L, onMap = false)
        assertNotNull("what changed during the gap was lost", later)
        assertTrue(later!!.text().contains(Texts.s(R.string.notice_gift)))
    }

    @Test
    fun theQuestLadderIsNotWalkedEverySecond() {
        val notices = Notices()
        val s = state()
        notices.diff(s, now)
        // money changes, which would make more quests claimable, but the count is only taken again
        // when a claim changes or ten seconds have gone by
        s.gold = 1_000_000_000L
        assertNull("the ladder was walked again a second later", notices.diff(s, now + 1_000L))
        assertNotNull("the new claimable quests were never noticed", notices.diff(s, now + 12_000L))
    }
}
