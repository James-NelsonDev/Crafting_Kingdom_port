package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** The Options screen has to offer a language choice, two real sliders and two mute switches. */
class OptionsTest {

    private val src = File("src/main/java/com/instinct/craftingkingdom/MainActivity.kt").readText()

    @Test
    fun languageCyclesThroughPhoneEnglishIndonesian() {
        assertEquals(LANG_ENGLISH, nextLanguage(LANG_FOLLOW))
        assertEquals(LANG_INDONESIAN, nextLanguage(LANG_ENGLISH))
        assertEquals(LANG_FOLLOW, nextLanguage(LANG_INDONESIAN))
    }

    @Test
    fun theTwoVolumesAreAdjustableSliders() {
        // a real slider is one node with a range and a setProgress action, not two buttons
        assertTrue("no adjustable range on the screen", src.contains("progressBarRangeInfo"))
        assertTrue("no adjustable action on the screen", src.contains("setProgress"))
        assertEquals("expected exactly two sliders, music and effects", 2, Regex("adjustable = Adjustable\\(").findAll(src).count())
    }

    @Test
    fun eachVolumeHasItsOwnMuteSwitch() {
        assertTrue(src.contains("setMusicMuted"))
        assertTrue(src.contains("setSfxMuted"))
        assertTrue(src.contains("music_row_muted"))
        assertTrue(src.contains("sfx_row_muted"))
    }

    @Test
    fun theOldVolumeButtonsAreGone() {
        assertTrue("the up button is still there", !src.contains("music_up"))
        assertTrue("the down button is still there", !src.contains("music_down"))
        assertTrue(!src.contains("sfx_up"))
        assertTrue(!src.contains("sfx_down"))
    }

    @Test
    fun mutingNeverZeroesTheStoredLevel() {
        // the switch is separate from the slider, so unmuting restores what he chose
        val settings = File("src/main/java/com/instinct/craftingkingdom/Settings.kt").readText()
        assertTrue(settings.contains("fun musicLevel(ctx: Context): Int = if (musicMuted(ctx)) 0 else musicVolume(ctx)"))
        assertTrue(settings.contains("fun sfxLevel(ctx: Context): Int = if (sfxMuted(ctx)) 0 else sfxVolume(ctx)"))
    }
}
