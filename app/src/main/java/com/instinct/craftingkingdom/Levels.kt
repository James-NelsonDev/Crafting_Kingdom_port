package com.instinct.craftingkingdom

/**
 * The gain each of the original game's effects plays at.
 *
 * The 24 files in res/raw were not mastered against each other: measured as RMS they spread 18.6 dB,
 * from `interact` at -11.3 dBFS to `treasurechest_accessible` at -33.0, and three of them already
 * sit within 0.1 dB of full scale, so two effects landing together can clip. SoundPool cannot
 * amplify past 1.0, so every entry here is attenuation: the loud files come down until they are at
 * about -18 dBFS RMS or -3 dBFS peak, whichever they reach first, and the quiet ones stay where they
 * are. Nothing in the game is more than a few dB away from its neighbour afterwards.
 *
 * The three files the loops use were re-levelled first with one limiter pass (`tools/relevel_sfx.py`
 * and the note in the README), because no attenuation can make a loop audible: those three get a
 * loop gain below instead, which is the level they play at while a slot is producing or a chest is
 * on the map.
 */
object Levels {

    /** the sound that says a production cycle has finished */
    const val FINISH_CUE = "production_finished"

    /**
     * The tick that plays under the finish cue.
     *
     * The cue itself is a 570 ms chime at -29.9 dBFS RMS with its peak at -3.9, so raising it would
     * clip before it became audible. `interact` is 40 ms, the loudest short file in the set, and was
     * loaded and never played: mixed under the front of the chime it puts a transient on the cue
     * without touching the chime's peak.
     *
     * Measured on the two files, chime at 1.0: at 0.22 the cue's opening 40 ms is 2.7 dB above the
     * chime alone and the whole cue is still -29.0 dBFS RMS, which is not enough to be heard 8 dB
     * under the music. At 0.8 the opening is 8.7 dB above the chime alone and the whole cue lands at
     * -23.6 dBFS RMS with its peak at -3.7, which is the level and the peak the brief asks for. The
     * peak moves by 0.2 dB either way, so the tick cannot clip the cue.
     */
    const val FINISH_TICK = "interact"
    const val FINISH_TICK_GAIN = 0.8f

    /** every effect SoundPool loads; the build fails if a name here has no file, or a file no name */
    val EFFECTS: List<String> = listOf(
        "automate_building", "boost_activated", "bounds_reached", "button_tap", "chargeup_sale",
        "click", "error", "focus_enter", "focus_leave", "gem", "interact", "new_building",
        "open_chest", "popup_close", "popup_open", "production", "production_farm",
        "production_finished", "production_lumberyard", "production_quarry", "selling_goods",
        "storage_up", "treasurechest_accessible", "whoosh"
    )

    /** one-shot gain per effect: the measured file brought to -18 dBFS RMS or -3 dBFS peak */
    private val GAINS: Map<String, Float> = mapOf(
        "automate_building" to 0.71f,
        "boost_activated" to 0.76f,
        "bounds_reached" to 0.64f,
        "button_tap" to 0.86f,
        "chargeup_sale" to 1.00f,
        "click" to 1.00f,
        "error" to 0.88f,
        "focus_enter" to 1.00f,
        "focus_leave" to 1.00f,
        "gem" to 1.00f,
        "interact" to 0.46f,
        "new_building" to 1.00f,
        "open_chest" to 0.86f,
        "popup_close" to 1.00f,
        "popup_open" to 1.00f,
        "production" to 1.00f,
        "production_farm" to 0.71f,
        "production_finished" to 1.00f,
        "production_lumberyard" to 1.00f,
        "production_quarry" to 0.71f,
        "selling_goods" to 0.75f,
        "storage_up" to 0.75f,
        "treasurechest_accessible" to 1.00f,
        "whoosh" to 0.87f
    )

    /**
     * The level the three re-levelled files play at as a loop.
     *
     * Each was brought to a -1.0 dBFS peak, which leaves it about 8 to 13 dB hotter than it was, so
     * each needs its own attenuation to sit about -22 dBFS RMS: roughly 4 dB over a button tap and
     * clear of the music bed. These are the loop levels only; the one-shot entry above still applies
     * when the same file is played as a single sound.
     */
    private val LOOP_GAINS: Map<String, Float> = mapOf(
        "production" to 0.38f,
        "production_lumberyard" to 0.77f,
        "treasurechest_accessible" to 0.81f
    )

    /** one stream of a sound: the file to play and the gain it plays at */
    data class Layer(val name: String, val gain: Float)

    /** the one-shot gain for an effect; 1.0 for a name that has no entry */
    fun gain(name: String): Float = GAINS[name] ?: 1f

    /** true when the table has an entry for this effect */
    fun hasGain(name: String): Boolean = name in GAINS

    /** the gain for a sound played as a loop: its re-levelled level if it has one, else its one-shot */
    fun loopGain(name: String): Float = LOOP_GAINS[name] ?: gain(name)

    /**
     * The streams one play of this sound starts.
     *
     * The finish cue is two: the chime, and the tick under it, started together. Everything else is
     * one stream. Keeping this here rather than in `Sound` is what lets a test say the cue is two.
     */
    fun layers(name: String): List<Layer> =
        if (name == FINISH_CUE) {
            listOf(Layer(FINISH_CUE, gain(FINISH_CUE)), Layer(FINISH_TICK, FINISH_TICK_GAIN))
        } else {
            listOf(Layer(name, gain(name)))
        }
}
