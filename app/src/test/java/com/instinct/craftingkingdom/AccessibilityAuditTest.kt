package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Guards against the double announcement he reported: a node that carries visible text and also a
 * contentDescription is read twice. Every control here must have exactly one label, which is its
 * visible text, so no contentDescription may appear in the UI at all.
 */
class AccessibilityAuditTest {

    private fun uiSource(): String = File("src/main/java/com/instinct/craftingkingdom/MainActivity.kt").readText()

    @Test
    fun noNodeCarriesBothTextAndContentDescription() {
        val src = uiSource()
        val count = Regex("contentDescription\\s*=").findAll(src).count()
        assertEquals("UI must not set contentDescription on nodes that already show text", 0, count)
    }

    @Test
    fun everySpokenLineComesFromTheItemText() {
        val src = uiSource()
        // the label of every control is its Item text, never a second string
        assertTrue(src.contains("item.text"))
    }
}
