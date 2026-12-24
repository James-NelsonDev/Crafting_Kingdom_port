package com.instinct.craftingkingdom

/**
 * Who may use the speakers, decided without Android so the tests can drive it.
 *
 * The game makes its own sound for as long as it is open: a music bed, the loop of whatever site
 * is producing and the chest on the map. In a phone that is doing other things that has to be a
 * negotiation, and Android delivers it as four unrelated events - the audio focus listener, the
 * becoming-noisy broadcast, the headset plug and the activity's own life - each of which has to
 * become the same small set of decisions. Those decisions live here; [Sound] only carries them out.
 *
 * The rule this class exists for is the one [pulled] enforces. A production loop playing in his
 * ears is the same loop the speaker would play to the bus, so the moment the headphones come out
 * the game goes quiet and lets the focus go - and it does not take either back on its own, however
 * often the tick asks, until the headphones are in again or he opens the game afresh.
 */
class SoundPolicy(headphonesOut: Boolean = false) {

    /** what to do about the audio focus on this step */
    enum class Focus { TAKE, DROP, KEEP }

    /** what to do about the sound itself on this step */
    enum class Output { PLAY, PAUSE, SILENT, KEEP }

    /**
     * One decision. [ducked] is the volume it plays at; [headphonesPulled] is the one thing worth
     * telling him about, and is only ever set on the step that stopped a sound he could hear.
     */
    data class Step(
        val focus: Focus,
        val output: Output,
        val ducked: Boolean = false,
        val headphonesPulled: Boolean = false
    )

    /** the game is in front and he has not taken the sound away */
    private var foreground = true

    /** the headphones came out, so nothing may reach the speaker until they are back */
    private var pulled = headphonesOut

    /** a call, another app, or a request the system has not granted yet: the speakers are not ours */
    private var yielding = false

    /** something wants to be heard over us: a prompt, another app's music, TalkBack speaking */
    private var ducked = false

    /** both sliders at nothing: there is nothing to hear, so there is nothing to hold */
    private var muted = false

    /** the focus this game asked for and was given */
    private var held = false

    /** true when the game may make a sound at all right now */
    val audible: Boolean get() = foreground && !pulled && !yielding && !muted

    /** true while the game holds the focus, which is the thing it owes back when it stops */
    val holdsFocus: Boolean get() = held

    /** true when the headphones are out and the game is therefore keeping quiet */
    val headphonesOut: Boolean get() = pulled

    /** true while the game is playing at [DUCKED_GAIN] instead of his own level */
    val isDucked: Boolean get() = ducked && audible

    /**
     * The multiplier on every level while something else is being heard. One duck is the whole
     * duck: two interruptions in a row do not stack a quieter game on top of a quiet one.
     */
    val gain: Float get() = if (isDucked) DUCKED_GAIN else 1f

    /**
     * The game is starting, or he has come back to it.
     *
     * [fresh] is him opening the game or returning to it, and it clears the headphones: the phone
     * is in his hand and he can hear what it does. A screen rebuilt under him is not that - a
     * language change rebuilds the whole activity - so it keeps the silence it had.
     */
    fun foreground(muted: Boolean, fresh: Boolean = true): Step {
        this.muted = muted
        foreground = true
        yielding = false
        ducked = false
        if (fresh) pulled = false
        return settle()
    }

    /** he left the app: the sound stops, and the factory keeps going in the watcher */
    fun left(): Step {
        foreground = false
        ducked = false
        return settle(giveBack = true)
    }

    /** the becoming-noisy broadcast, or the jack letting go: the headphones are out */
    fun headphonesPulled(): Step {
        val wasAudible = audible
        pulled = true
        ducked = false
        return settle(announce = wasAudible, giveBack = true)
    }

    /** a headset is in the jack again, or a Bluetooth one has reconnected */
    fun headphonesBack(): Step {
        if (!pulled) return Step(Focus.KEEP, Output.KEEP)
        pulled = false
        return settle()
    }

    /** the system gave the focus back: the call ended, or the other app is done */
    fun gained(): Step {
        yielding = false
        ducked = false
        return settle()
    }

    /**
     * A transient loss: a call, a navigation prompt, or the screen reader saying something.
     *
     * This one ducks rather than pausing, and for this player that is the difference between a
     * game with music and a game with a stutter: TalkBack asks for the focus every time it speaks,
     * which is all the time, so a pause here would stop and restart his music through the whole
     * session. A call is inaudible under a duck anyway, and the gain brings his own level back
     * without the music ever having stopped.
     */
    fun interrupted(): Step {
        ducked = true
        return settle()
    }

    /** the system's own may-duck request: the same quieter game, never a stopped one */
    fun duck(): Step {
        ducked = true
        return settle()
    }

    /** the speakers are somebody else's now: stop, and hand the focus over rather than sit on it */
    fun lost(): Step {
        yielding = true
        ducked = false
        return settle(giveBack = true)
    }

    /** the sliders moved */
    fun muted(muted: Boolean): Step {
        this.muted = muted
        return settle(giveBack = muted)
    }

    /** something in the game wants to make a sound, once more, a second later */
    fun tick(): Step = settle()

    /** the app is going away for good: nothing is left holding the speakers */
    fun released(): Step {
        foreground = false
        ducked = false
        return settle(giveBack = true)
    }

    /** the system granted the focus that was asked for */
    fun granted() {
        held = true
    }

    /**
     * It did not grant it. A call in progress is the usual reason, and the focus system will send
     * the gain when it is over, so the game waits instead of talking over it.
     */
    fun refused(): Step {
        held = false
        yielding = true
        return settle()
    }

    /** the focus has been given back to the system */
    fun dropped() {
        held = false
    }

    /**
     * [giveBack] is the difference between a pause and an end. A call keeps the focus this game
     * asked for, because the system sends the gain when the call is over and that is the only
     * thing that brings the sound back by itself; leaving the app, muting and the headphones
     * coming out all hand it over, because none of them ends on its own.
     */
    private fun settle(announce: Boolean = false, giveBack: Boolean = false): Step {
        if (audible) {
            val focus = if (held) Focus.KEEP else Focus.TAKE
            return Step(focus, Output.PLAY, ducked, announce)
        }
        // a duck only means anything while there is a sound to make, so it never outlives the
        // silence: muting during a TalkBack prompt and turning the sound back on must not leave
        // the game at a fifth of his level with nothing to bring it back
        ducked = false
        val focus = if (held && giveBack) Focus.DROP else Focus.KEEP
        // A permanent loss pauses the streams where they are rather than stopping them, so the
        // music carries on from the bar it stopped on when he opens the game again. Anything else
        // - leaving the app, muting, the headphones coming out - stops the game's sound.
        val output = if (yielding && foreground && !pulled && !muted) Output.PAUSE else Output.SILENT
        return Step(focus, output, false, announce)
    }

    companion object {
        /** how much of his own level is left while something else is being heard */
        const val DUCKED_GAIN = 0.2f
    }
}

/**
 * Whether the headphones are out and the game is therefore keeping quiet.
 *
 * It lives outside one [Sound] because a rebuilt activity is not a decision: changing the language
 * rebuilds the screen, and that must not put the production loop back on the speaker. A new
 * process starts with them in, which is what an open of the game means.
 */
object Headphones {
    @Volatile var out: Boolean = false
}
