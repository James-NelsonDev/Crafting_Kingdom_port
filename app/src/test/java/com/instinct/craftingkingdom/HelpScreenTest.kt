package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * The help screen: there was no way inside the game to learn how to move around it, or what each
 * screen holds. Both have to be here, in short lines, under headings he can jump between.
 */
class HelpScreenTest {

    @Before
    fun setUp() {
        ScreensStrings.install()
    }

    @Test
    fun theHelpSaysHowToMove() {
        val items = helpRows {}
        val all = items.joinToString(" | ") { it.text }
        assertTrue("no swipe: $all", all.contains("Swipe"))
        assertTrue("no double tap: $all", all.contains("Double tap"))
        assertTrue("no headings: $all", all.contains("headings"))
    }

    @Test
    fun theHelpSaysWhatEveryScreenHolds() {
        val all = helpRows {}.joinToString(" | ") { it.text }
        for (screen in listOf(
            R.string.help_screen_map,
            R.string.help_screen_options,
            R.string.help_screen_city,
            R.string.help_screen_castle,
            R.string.help_screen_boosts,
            R.string.help_screen_princess,
            R.string.help_screen_estate,
            R.string.help_screen_site,
            R.string.help_screen_picker,
            R.string.help_screen_codex,
            R.string.help_screen_statistics,
            R.string.help_screen_help
        )) {
            assertTrue("a screen is missing: ${Texts.s(screen)}", all.contains(Texts.s(screen)))
        }
    }

    @Test
    fun theHelpIsBrokenUpByHeadings() {
        val items = helpRows {}
        val headings = items.count { it.isHeading }
        assertTrue("no headings to jump between", headings >= 3)
        // nothing is one long list: a heading comes before the movement, and another before the screens
        assertTrue(items.any { it.isHeading && it.text == Texts.s(R.string.help_heading_moving) })
        assertTrue(items.any { it.isHeading && it.text == Texts.s(R.string.help_heading_screens) })
    }

    @Test
    fun everyLineIsShortEnoughToHear() {
        for (item in helpRows {}) {
            val words = item.text.split(" ").count { it.isNotBlank() }
            assertTrue("${item.text} is $words words", words <= 45)
        }
    }

    @Test
    fun theHelpHeadsUpAndGoesBack() {
        val items = helpRows {}
        assertTrue("no heading", items.first().isHeading)
        assertTrue("no way back", items.any { it.text == Texts.s(R.string.back_to_map) })
        for (item in items) {
            assertFalse("a row is empty", item.text.isBlank())
            assertFalse("a placeholder was left in: ${item.text}", item.text.contains("%1$"))
        }
        // only the way back does anything: the rest is for reading
        assertEquals(1, items.count { it.action != null })
    }
}
