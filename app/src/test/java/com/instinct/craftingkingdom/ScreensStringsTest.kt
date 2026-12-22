package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/**
 * The codex, statistics and help words live in their own resource file. This is the same promise
 * LocalisationTest keeps for strings.xml, kept for that file: both languages carry every key, with
 * the same placeholders, and each one formats.
 */
class ScreensStringsTest {

    private fun placeholders(text: String): Set<String> =
        Regex("%(\\d+)\\$[sd]").findAll(text).map { it.groupValues[1] }.toSortedSet()

    @Test
    fun bothLanguagesCarryTheSameKeys() {
        val en = ScreensStrings.load("src/main/res/values/strings_screens.xml")
        val idn = ScreensStrings.load("src/main/res/values-in/strings_screens.xml")
        assertTrue("the screens have no words", en.size > 40)
        assertTrue("Indonesian is missing: ${en.keys - idn.keys}", (en.keys - idn.keys).isEmpty())
        assertTrue("Indonesian has keys we do not use: ${idn.keys - en.keys}", (idn.keys - en.keys).isEmpty())
    }

    @Test
    fun bothLanguagesUseTheSamePlaceholders() {
        val en = ScreensStrings.load("src/main/res/values/strings_screens.xml")
        val idn = ScreensStrings.load("src/main/res/values-in/strings_screens.xml")
        for ((k, v) in en) {
            assertEquals("$k uses different placeholders in Indonesian", placeholders(v), placeholders(idn[k] ?: ""))
        }
    }

    @Test
    fun everyIndonesianSentenceFormats() {
        val idn = ScreensStrings.load("src/main/res/values-in/strings_screens.xml")
        for ((k, v) in idn) {
            val slots = Regex("%(\\d+)\\$([sd])").findAll(v)
                .map { it.groupValues[1].toInt() to it.groupValues[2] }.toList()
            if (slots.isEmpty()) continue
            val args = Array(slots.maxOf { it.first }) { i ->
                val t = slots.firstOrNull { it.first == i + 1 }?.second ?: "s"
                if (t == "d") 7 else "tujuh"
            }
            val text = String.format(Locale("in", "ID"), v, *args)
            assertFalse("$k still has a placeholder after formatting: $text", text.contains("%"))
        }
    }

    @Test
    fun everyKeyTheScreensUseIsInBothFiles() {
        val en = ScreensStrings.load("src/main/res/values/strings_screens.xml")
        val idn = ScreensStrings.load("src/main/res/values-in/strings_screens.xml")
        val mine = R.string::class.java.fields.map { it.name }
            .filter { it.startsWith("codex_") || it.startsWith("stats_") || it.startsWith("help_") || it.startsWith("chain_") }
        assertTrue("no keys were found at all", mine.size > 40)
        for (key in mine) {
            assertTrue("$key is missing from English", en.containsKey(key))
            assertTrue("$key is missing from Indonesian", idn.containsKey(key))
        }
    }
}
