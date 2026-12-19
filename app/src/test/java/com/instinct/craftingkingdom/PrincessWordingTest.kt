package com.instinct.craftingkingdom

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The princess screen said "Stamp 3", which is a word from the port rather than anything he can
 * place, and then said what favour does twice in a row. The number is the gifts he has taken so far,
 * and the second row now carries only the rule the first one does not.
 */
class PrincessWordingTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    @Test
    fun theHeaderSaysWhatTheNumberIs() {
        val header = Texts.s(R.string.princess_header, 30, 4)
        assertTrue("the header lost the favour: $header", header.contains("30"))
        assertTrue("the header does not say what the number is: $header", header.contains("Gifts taken so far: 4"))
        assertFalse("the header still says stamp: $header", header.contains("Stamp"))
    }

    @Test
    fun theSecondRowDoesNotRepeatTheFirst() {
        val header = Texts.s(R.string.princess_header, 30, 4)
        val note = Texts.s(R.string.princess_favour_note)
        assertFalse("the note repeats the favour the header already said: $note", header.contains(note))
        assertTrue("the note lost the rule about missing a day: $note", note.contains("miss a day"))
    }
}
