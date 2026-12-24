package com.instinct.craftingkingdom

import com.instinct.craftingkingdom.SoundPolicy.Focus
import com.instinct.craftingkingdom.SoundPolicy.Output
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Who gets the speakers, and what the game does when it is not this game.
 *
 * Three of these are the conditions the round was set: the focus is handed back when the game
 * stops rather than held for the life of the process, a becoming-noisy broadcast quiets the loops
 * without the game taking the speakers back a second later, and a call leaves the music running at
 * his own level rather than restarting it. A transient loss ducks and never pauses, because
 * TalkBack asks for the focus every time it speaks and a pause there would stutter his music
 * through the whole session; only a permanent loss and leaving the app stop the sound.
 */
class AudioFocusTest {

    /** a game that is open, has asked for the speakers and been given them */
    private fun playing(): SoundPolicy {
        val p = SoundPolicy()
        val start = p.foreground(muted = false, fresh = true)
        assertEquals("a game that starts making sound has to ask", Focus.TAKE, start.focus)
        assertEquals(Output.PLAY, start.output)
        p.granted()
        assertTrue(p.holdsFocus)
        return p
    }

    // ---- taking it, and giving it back ----

    @Test
    fun itAsksOnceAndThenKeepsWhatItHas() {
        val p = playing()
        repeat(60) {
            val again = p.tick()
            assertEquals("the focus is asked for once, not once a second", Focus.KEEP, again.focus)
            assertEquals(Output.PLAY, again.output)
        }
    }

    @Test
    fun leavingTheAppHandsTheFocusBack() {
        val p = playing()
        val left = p.left()
        assertEquals("nothing is playing, so nothing may be held", Focus.DROP, left.focus)
        assertEquals(Output.SILENT, left.output)
        p.dropped()
        assertFalse(p.holdsFocus)
        // and the tick that keeps running in the background cannot take it back
        val tick = p.tick()
        assertEquals(Focus.KEEP, tick.focus)
        assertEquals(Output.SILENT, tick.output)
        assertFalse(p.audible)
    }

    @Test
    fun nothingToHearIsNothingToHold() {
        val p = playing()
        val off = p.muted(true)
        assertEquals(Focus.DROP, off.focus)
        assertEquals(Output.SILENT, off.output)
        p.dropped()
        val on = p.muted(false)
        assertEquals(Focus.TAKE, on.focus)
        assertEquals(Output.PLAY, on.output)
    }

    @Test
    fun closingTheGameHandsItBackOnceAndOnlyOnce() {
        val p = playing()
        val first = p.released()
        assertEquals(Focus.DROP, first.focus)
        assertEquals(Output.SILENT, first.output)
        p.dropped()
        val second = p.released()
        assertEquals("there is nothing left to hand back", Focus.KEEP, second.focus)
    }

    // ---- a phone call ----

    @Test
    fun aCallMakesTheGameQuieterRatherThanStoppingIt() {
        val p = playing()
        val call = p.interrupted()
        assertEquals("the focus is kept through a call, or nothing brings the sound back", Focus.KEEP, call.focus)
        assertEquals("the music keeps playing, a fifth as loud, so it never restarts", Output.PLAY, call.output)
        assertTrue(call.ducked)
        assertTrue(p.holdsFocus)
        assertTrue(p.audible)
    }

    @Test
    fun theCallEndsAndHisOwnLevelComesBackExactly() {
        val p = playing()
        p.interrupted()
        val back = p.gained()
        assertEquals(Output.PLAY, back.output)
        assertEquals(Focus.KEEP, back.focus)
        assertFalse("nothing is quiet any more", back.ducked)
        assertTrue(p.audible)
        assertEquals(1f, p.gain, 0.0001f)
    }

    @Test
    fun twoInterruptionsInARowDoNotStackAQuieterGame() {
        val p = playing()
        p.interrupted()
        assertEquals(SoundPolicy.DUCKED_GAIN, p.gain, 0.0001f)
        val again = p.interrupted()
        assertTrue(again.ducked)
        assertEquals(Output.PLAY, again.output)
        assertEquals("one duck is the whole duck", SoundPolicy.DUCKED_GAIN, p.gain, 0.0001f)
    }

    @Test
    fun aPermanentLossWhileDuckedStillPausesAndHandsTheFocusOver() {
        val p = playing()
        p.interrupted()
        val lost = p.lost()
        assertEquals(Focus.DROP, lost.focus)
        assertEquals(Output.PAUSE, lost.output)
        assertFalse(lost.ducked)
        assertFalse(p.audible)
    }

    @Test
    fun aDuckDoesNotOutliveTheSilenceItHappenedIn() {
        // TalkBack speaks, so the game ducks; he mutes the game and turns it back on before the
        // prompt is over. Without this the game comes back at a fifth and stays there.
        val p = playing()
        p.interrupted()
        p.muted(true)
        val on = p.muted(false)
        assertFalse("the game came back ducked", on.ducked)
        assertEquals("the game came back at a fifth", 1f, p.gain, 0.0001f)
        assertEquals(Output.PLAY, on.output)
    }

    @Test
    fun anotherAppOnlyWantingToBeHeardMakesTheGameQuieterAndNotSilent() {
        val p = playing()
        val ducked = p.duck()
        assertEquals(Output.PLAY, ducked.output)
        assertTrue(ducked.ducked)
        assertEquals(Focus.KEEP, ducked.focus)
        assertTrue(p.audible)
        assertTrue(p.isDucked)
        val after = p.gained()
        assertFalse(after.ducked)
        assertFalse(p.isDucked)
        assertEquals(Output.PLAY, after.output)
    }

    @Test
    fun theScreenReadersOwnRequestIsTheSameDuckAsACall() {
        val p = playing()
        val spoken = p.interrupted()
        val mayDuck = p.duck()
        assertTrue(spoken.ducked)
        assertTrue(mayDuck.ducked)
        assertEquals("both are the same quieter game", SoundPolicy.DUCKED_GAIN, p.gain, 0.0001f)
        assertEquals(Output.PLAY, mayDuck.output)
        assertTrue(p.audible)
    }

    @Test
    fun aRequestTheSystemRefusesLeavesTheGameQuietWithoutHoldingAnything() {
        val p = SoundPolicy()
        p.foreground(muted = false, fresh = true)
        val refused = p.refused()
        assertEquals(Focus.KEEP, refused.focus)
        assertFalse(p.holdsFocus)
        assertFalse(p.audible)
        // and the gain, when it comes, is what starts the sound
        val granted = p.gained()
        assertEquals(Focus.TAKE, granted.focus)
        assertEquals(Output.PLAY, granted.output)
    }

    @Test
    fun aPermanentLossHandsTheFocusOverAndStaysQuiet() {
        val p = playing()
        val lost = p.lost()
        assertEquals(Focus.DROP, lost.focus)
        assertEquals("the music waits where it is for him", Output.PAUSE, lost.output)
        p.dropped()
        assertFalse(p.holdsFocus)
        assertFalse(p.audible)
        repeat(30) { assertEquals(Focus.KEEP, p.tick().focus) }
    }

    // ---- the headphones ----

    @Test
    fun theHeadphonesComingOutStopsTheSoundAndLetsGoOfTheFocus() {
        val p = playing()
        val pulled = p.headphonesPulled()
        assertEquals(Output.SILENT, pulled.output)
        assertEquals(Focus.DROP, pulled.focus)
        assertTrue("he is told why it went quiet", pulled.headphonesPulled)
        assertFalse(p.audible)
        assertTrue(p.headphonesOut)
    }

    @Test
    fun theGameNeverTakesTheSpeakersBackOnItsOwn() {
        val p = playing()
        p.headphonesPulled()
        p.dropped()
        // ten minutes of the once-a-second tick, the chest loop asking, the site loop asking
        repeat(600) {
            val step = p.tick()
            assertEquals("the focus must not be asked for again", Focus.KEEP, step.focus)
            assertEquals("nothing may reach the speaker", Output.SILENT, step.output)
        }
        assertFalse(p.audible)
        assertFalse(p.holdsFocus)
    }

    @Test
    fun nothingIsSaidWhenTheHeadphonesCameOutWhileTheGameWasSilent() {
        val p = playing()
        p.left()
        val pulled = p.headphonesPulled()
        assertFalse("there was no sound to stop, so there is nothing to explain", pulled.headphonesPulled)
        assertEquals(Output.SILENT, pulled.output)
    }

    @Test
    fun pluggingThemBackInBringsTheGameBack() {
        val p = playing()
        p.headphonesPulled()
        p.dropped()
        val back = p.headphonesBack()
        assertEquals(Focus.TAKE, back.focus)
        assertEquals(Output.PLAY, back.output)
        assertFalse(p.headphonesOut)
    }

    @Test
    fun aPlugEventWithNothingToUndoChangesNothing() {
        val p = playing()
        val step = p.headphonesBack()
        assertEquals(Focus.KEEP, step.focus)
        assertEquals(Output.KEEP, step.output)
        assertTrue(p.audible)
    }

    @Test
    fun aScreenRebuiltUnderHimKeepsTheSilence() {
        val p = playing()
        p.headphonesPulled()
        p.dropped()
        p.left()
        val rebuilt = p.foreground(muted = false, fresh = false)
        assertEquals("a rebuilt screen is not him opening the game", Focus.KEEP, rebuilt.focus)
        assertEquals(Output.SILENT, rebuilt.output)
        assertFalse(p.audible)
    }

    @Test
    fun openingTheGameAgainIsAFreshDecisionAboutTheSpeakers() {
        val p = playing()
        p.headphonesPulled()
        p.dropped()
        p.left()
        val opened = p.foreground(muted = false, fresh = true)
        assertEquals(Focus.TAKE, opened.focus)
        assertEquals(Output.PLAY, opened.output)
        assertFalse(p.headphonesOut)
    }

    @Test
    fun theHeadphonesComingOutDuringACallStillHandsTheFocusOver() {
        val p = playing()
        p.interrupted()
        val pulled = p.headphonesPulled()
        assertEquals(Focus.DROP, pulled.focus)
        assertEquals(Output.SILENT, pulled.output)
    }

    @Test
    fun aGameThatStartsQuietHoldsNothing() {
        val p = SoundPolicy()
        val start = p.foreground(muted = true, fresh = true)
        assertEquals(Focus.KEEP, start.focus)
        assertEquals(Output.SILENT, start.output)
        assertFalse(p.holdsFocus)
    }

    @Test
    fun aGameThatStartsWithTheHeadphonesOutHoldsNothing() {
        val p = SoundPolicy(headphonesOut = true)
        val start = p.foreground(muted = false, fresh = false)
        assertEquals(Focus.KEEP, start.focus)
        assertEquals(Output.SILENT, start.output)
        assertTrue(p.headphonesOut)
    }
}
