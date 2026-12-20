package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Every message that has just happened goes one of three ways: the screen reader says it as an
 * announcement, the app says it itself when there is no screen reader, or it stays on the screen
 * without being spoken. It must never be said twice.
 */
class AnnouncementTest {

    @Test
    fun theScreenReaderSaysItWhenOneIsRunning() {
        assertEquals(
            AnnounceRoute.SCREEN_READER,
            Announcement.route("Bag of Gold has been activated.", screenReaderOn = true)
        )
    }

    @Test
    fun theAppSaysItWhenThereIsNoScreenReader() {
        assertEquals(
            AnnounceRoute.SELF_VOICE,
            Announcement.route("Bag of Gold has been activated.", screenReaderOn = false)
        )
    }

    @Test
    fun theAppNeverSpeaksOverAScreenReader() {
        // one voice only: with a screen reader running the announcement is the only thing that says it
        assertEquals(
            AnnounceRoute.SCREEN_READER,
            Announcement.route("Sold 10 Logs for 15 gold.", screenReaderOn = true)
        )
    }

    @Test
    fun anEmptyMessageIsNotSaidAtAll() {
        assertEquals(AnnounceRoute.NONE, Announcement.route("", screenReaderOn = true))
        assertEquals(AnnounceRoute.NONE, Announcement.route("   ", screenReaderOn = false))
    }
}
