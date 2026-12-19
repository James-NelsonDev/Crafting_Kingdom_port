package com.instinct.craftingkingdom

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import java.io.File
import java.util.Locale

/**
 * Money is never formatted through a floating point value: the numbers he hears are worked out with
 * whole numbers, so nothing rounds silently at the top of the ladder, and the decimal point does not
 * turn into a comma when his phone is in another language.
 */
class MoneyFormatTest {

    private val original = Locale.getDefault()

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    @After
    fun tearDown() {
        Locale.setDefault(original)
    }

    @Test
    fun smallNumbersArePlain() {
        assertEquals("999", Engine.fmt(999))
        assertEquals("819200", Engine.fmt(819_200))
        assertEquals("0", Engine.fmt(0))
    }

    @Test
    fun millionsBillionsAndTrillionsReadAsBefore() {
        assertEquals("1.0 million", Engine.fmt(1_000_000))
        assertEquals("1.5 million", Engine.fmt(1_500_000))
        assertEquals("750.0 million", Engine.fmt(750_000_000))
        assertEquals("1.25 billion", Engine.fmt(1_250_000_000))
        assertEquals("819.20 billion", Engine.fmt(819_200_000_000))
        assertEquals("1.00 trillion", Engine.fmt(1_000_000_000_000))
    }

    @Test
    fun theTopOfTheLadderReadsExactly() {
        // the capped extension price, written out with no rounding at all
        assertEquals("1000.00 trillion", Engine.fmt(Tuning.MAX_STORAGE_PRICE))
    }

    @Test
    fun aFullStopStaysAFullStopInAnyLanguage() {
        Locale.setDefault(Locale("in", "ID"))
        assertEquals("1.5 million", Engine.fmt(1_500_000))
        assertEquals("1.25 billion", Engine.fmt(1_250_000_000))
        Locale.setDefault(Locale("de", "DE"))
        assertEquals("1.5 million", Engine.fmt(1_500_000))
    }

    @Test
    fun moneyNeverGoesThroughAFloatingPointValue() {
        val src = File("src/main/java/com/instinct/craftingkingdom/Game.kt").readText()
        assertFalse("Game.kt formats money through a double", src.contains("String.format"))
        assertFalse("Game.kt converts money to a double", src.contains("toDouble"))
        assertFalse("Game.kt divides money by a floating point value", src.contains(".0)"))
    }
}
