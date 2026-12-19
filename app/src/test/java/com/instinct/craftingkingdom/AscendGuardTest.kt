package com.instinct.craftingkingdom

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Ascending wipes a round, so it takes two taps and anything else disarms it. */
class AscendGuardTest {

    @Test
    fun theFirstTapOnlyArmsIt() {
        val g = AscendGuard()
        assertFalse("the first tap must not ascend", g.tap())
        assertTrue("the first tap should arm the guard", g.armed)
    }

    @Test
    fun theSecondTapAscendsAndDisarms() {
        val g = AscendGuard()
        g.tap()
        assertTrue("the second tap should ascend", g.tap())
        assertFalse("the guard must be disarmed after ascending", g.armed)
    }

    @Test
    fun aThirdTapStartsOverRatherThanAscendingAgain() {
        val g = AscendGuard()
        g.tap()
        g.tap()
        assertFalse("after ascending, the next tap only arms it again", g.tap())
        assertTrue(g.armed)
    }

    @Test
    fun cancellingDisarmsIt() {
        val g = AscendGuard()
        g.tap()
        g.cancel()
        assertFalse(g.armed)
        assertFalse("after a cancel the next tap must only arm it", g.tap())
    }

    @Test
    fun theScreenCannotAscendWithoutTheGuard() {
        val src = listOf(
            File("src/main/java/com/instinct/craftingkingdom/MainActivity.kt"),
            File("src/main/java/com/instinct/craftingkingdom/CastleScreen.kt")
        ).joinToString("\n") { it.readText() }
        // one call site only, and it sits behind the guard's tap
        assertTrue("ascend is called more than once", Regex("Engine\\.ascend\\(").findAll(src).count() == 1)
        assertTrue("the ascend call is not behind the guard", src.contains("if (ascendGuard.tap()) act(Engine.ascend(state))"))
        assertTrue("the confirm row is missing", src.contains("R.string.ascend_ask"))
        assertTrue("the cancel row is missing", src.contains("R.string.ascend_cancel"))
    }
}
