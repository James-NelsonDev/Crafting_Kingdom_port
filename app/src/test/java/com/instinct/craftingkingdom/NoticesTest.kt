package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * A timer running out used to happen in silence, and a quest becoming claimable did too. Fifty two
 * chains finishing together must not become fifty two announcements, so everything that changed
 * since the last look is one line, with a count.
 */
class NoticesTest {

    private val now = 1_700_000_000_000L

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun quietState(): GameState = GameState().also { it.princessLastGiftDay = now / 86_400_000L }

    @Test
    fun theFirstLookSaysNothing() {
        val notices = Notices()
        val s = quietState()
        s.gold = 1_000_000_000L
        assertNull("the first look is not news", notices.diff(s, now))
    }

    @Test
    fun aQuestBecomingClaimableIsSaid() {
        val notices = Notices()
        val s = quietState()
        notices.diff(s, now)
        s.gold = 1_000_000_000L
        // the ladder is only walked again after a few seconds, so the look is a moment later
        val msg = notices.diff(s, now + 12_000L)
        assertNotNull("a claimable quest went unmentioned", msg)
        assertTrue("it did not say a quest is ready", msg!!.text().contains(Texts.s(R.string.notice_quests_ready, Counts.quests(1))))
    }

    @Test
    fun fiftyTwoChainsFinishingIsOneLine() {
        val notices = Notices()
        val s = quietState()
        notices.diff(s, now)
        // a big round: every site owned, every recipe unlocked, and every good sold in numbers, so
        // the first step of every chain finishes at the same moment
        for (loc in Data.locations) s.loc(loc.name).owned = true
        for (p in Data.products) {
            s.recipes.add(p.id)
            s.sold[p.id] = 1_000_000L
            s.produced[p.id] = 1_000_000L
        }
        val ready = notices.claimableCount(s)
        assertTrue("the test needs several quests to finish", ready > 1)
        val msg = notices.diff(s, now + 12_000L)!!
        assertEquals("more than one line was said", 1, msg.text().lines().size)
        assertTrue("the count is missing: ${msg.text()}", msg.text().contains(Texts.s(R.string.notice_quests_ready, Counts.quests(ready))))
    }

    @Test
    fun automationRunningOutIsSaid() {
        val notices = Notices()
        val s = quietState()
        s.loc("Lumberyard").owned = true
        s.loc("Lumberyard").slots.add(Slot(product = 1, start = now, durSec = 60, autoUntil = now + 5_000L))
        notices.diff(s, now)
        // the minutes he paid for are gone
        val msg = notices.diff(s, now + 10_000L)
        assertNotNull("automation running out went unmentioned", msg)
        assertTrue(msg!!.text().contains(Texts.s(R.string.notice_automation_done)))
    }

    @Test
    fun aBoostEndingIsSaid() {
        val notices = Notices()
        val s = quietState()
        val boost = Data.boosts.first()
        s.boostSlots[0].boostId = boost.id
        s.boostSlots[0].startedAt = now
        s.boostSlots[0].expiresAt = now + 5_000L
        notices.diff(s, now)
        val msg = notices.diff(s, now + 10_000L)
        assertNotNull("a boost ending went unmentioned", msg)
        assertTrue(msg!!.text().contains(Texts.s(R.string.notice_boost_ended)))
    }

    @Test
    fun aChestAppearingIsSaidOnce() {
        val notices = Notices()
        val s = quietState()
        s.chestAt = now + 1_000L
        notices.diff(s, now)
        val msg = notices.diff(s, now + 2_000L)
        assertNotNull("a waiting chest went unmentioned", msg)
        assertTrue(msg!!.text().contains(Texts.s(R.string.notice_chest)))
        // and it is not said again on the next look
        assertNull(notices.diff(s, now + 3_000L))
    }

    @Test
    fun theGiftOpeningIsSaidOnce() {
        val notices = Notices()
        val s = GameState()
        s.princessLastGiftDay = now / 86_400_000L
        notices.diff(s, now)
        // the day turns
        val msg = notices.diff(s, now + 86_400_000L)
        assertNotNull("the gift opening went unmentioned", msg)
        assertTrue(msg!!.text().contains(Texts.s(R.string.notice_gift)))
        assertNull(notices.diff(s, now + 86_400_000L + 1_000L))
    }

    @Test
    fun twoThingsAtOnceAreOneLine() {
        val notices = Notices()
        val s = quietState()
        s.loc("Lumberyard").owned = true
        s.loc("Lumberyard").slots.add(Slot(product = 1, start = now, durSec = 60, autoUntil = now + 5_000L))
        s.chestAt = now + 60_000L
        notices.diff(s, now)
        val msg = notices.diff(s, now + 70_000L)!!
        assertEquals("two things became two lines", 1, msg.text().lines().size)
        assertTrue(msg.text().contains(Texts.s(R.string.notice_automation_done)))
        assertTrue(msg.text().contains(Texts.s(R.string.notice_chest)))
    }

    @Test
    fun aNoticeWaitsItsTurn() {
        val notices = Notices()
        val s = quietState()
        s.chestAt = now + 1_000L
        notices.diff(s, now)
        assertEquals(Urgency.LATER, notices.diff(s, now + 2_000L)!!.urgency)
    }
}
