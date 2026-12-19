package com.instinct.craftingkingdom

import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Loading a save from the clipboard replaces the whole round, and it used to happen on a single tap
 * with the old save not kept anywhere. It now takes two taps, the same way ascending does, and the
 * row says what it replaces before the first one.
 */
class ImportGuardTest {

    private val src = File("src/main/java/com/instinct/craftingkingdom/MainActivity.kt").readText()

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    @Test
    fun loadingASaveIsBehindTheGuard() {
        assertTrue("the load is not behind the guard", src.contains("if (importGuard.tap()) act(importSave())"))
    }

    @Test
    fun theFirstTapOnlyAsks() {
        assertTrue("the confirm row is missing", src.contains("R.string.import_save_ask"))
        assertTrue("the way out is missing", src.contains("R.string.import_save_cancel"))
    }

    @Test
    fun walkingAwayCancelsIt() {
        assertTrue("leaving the screen does not cancel a half pressed load", src.contains("importGuard.cancel()"))
    }

    @Test
    fun theRowSaysWhatItReplacesBeforeHeTouchesIt() {
        val row = Texts.s(R.string.import_save)
        assertTrue("the row does not say what it replaces: $row", row.contains("replaces everything"))
        val ask = Texts.s(R.string.import_save_ask)
        assertTrue("the second tap does not say what it does: $ask", ask.contains("replace everything"))
    }
}
