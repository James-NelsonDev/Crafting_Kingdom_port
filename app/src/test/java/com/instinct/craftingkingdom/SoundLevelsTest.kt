package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.log10
import kotlin.math.sqrt

/**
 * The levels the sounds play at.
 *
 * The 24 effects were not mastered against each other, so each one carries a gain from [Levels] and
 * the two sounds that have to be heard over the music carry a loop gain on top. These hold the table
 * to the files: every name has an entry and every file has a name, so renaming an asset without
 * touching the table fails here rather than in his ears.
 */
class SoundLevelsTest {

    private val raw = File("src/main/res/raw")

    /** the sample values of a 16-bit PCM wav, as a fraction of full scale */
    private class Wav(val peakDb: Double, val rmsDb: Double, val channels: Int, val rate: Float, val frames: Long)

    private fun read(name: String): Wav {
        val file = File(raw, "$name.wav")
        assertTrue("$name.wav is missing", file.isFile)
        val bytes = file.readBytes()
        assertEquals("$name.wav is not a RIFF file", "RIFF", String(bytes, 0, 4, Charsets.US_ASCII))
        assertEquals("$name.wav is not a WAVE file", "WAVE", String(bytes, 8, 4, Charsets.US_ASCII))
        var channels = 0
        var rate = 0f
        var bits = 0
        var dataStart = -1
        var dataSize = 0
        var at = 12
        while (at + 8 <= bytes.size) {
            val id = String(bytes, at, 4, Charsets.US_ASCII)
            val size = int32(bytes, at + 4)
            if (id == "fmt ") {
                channels = int16(bytes, at + 10)
                rate = int32(bytes, at + 12).toFloat()
                bits = int16(bytes, at + 22)
            } else if (id == "data") {
                dataStart = at + 8
                dataSize = minOf(size, bytes.size - dataStart)
            }
            at += 8 + size + (size and 1)
        }
        assertEquals("$name.wav is not 16-bit PCM", 16, bits)
        assertTrue("$name.wav has no data chunk", dataStart >= 0)
        var peak = 0
        var sum = 0.0
        var count = 0
        var i = dataStart
        val end = dataStart + dataSize
        while (i + 1 < end) {
            val lo = bytes[i].toInt() and 0xFF
            val hi = bytes[i + 1].toInt() and 0xFF
            val value: Int = (hi shl 8) or lo
            val sample: Int = value.toShort().toInt()
            val a: Int = if (sample < 0) -sample else sample
            if (a > peak) peak = a
            val d: Double = sample.toDouble()
            sum += d * d
            count++
            i += 2
        }
        // count is samples, not bytes: one frame is one sample per channel
        val frames: Long = if (channels > 0) (count / channels).toLong() else 0L
        return Wav(
            20.0 * log10(peak / 32768.0),
            20.0 * log10(sqrt(sum / count) / 32768.0),
            channels,
            rate,
            frames
        )
    }

    private fun int32(bytes: ByteArray, at: Int): Int =
        (bytes[at].toInt() and 0xFF) or
            ((bytes[at + 1].toInt() and 0xFF) shl 8) or
            ((bytes[at + 2].toInt() and 0xFF) shl 16) or
            ((bytes[at + 3].toInt() and 0xFF) shl 24)

    private fun int16(bytes: ByteArray, at: Int): Int =
        (bytes[at].toInt() and 0xFF) or ((bytes[at + 1].toInt() and 0xFF) shl 8)

    @Test
    fun everyEffectHasAGain() {
        for (name in Levels.EFFECTS) {
            assertTrue("$name has no gain in the table", Levels.hasGain(name))
        }
        assertEquals("the table is for the 24 effects, no more", 24, Levels.EFFECTS.size)
        assertEquals(24, Levels.EFFECTS.toSet().size)
    }

    @Test
    fun everyGainIsAttenuationAndWithinTheTable() {
        for (name in Levels.EFFECTS) {
            val g = Levels.gain(name)
            assertTrue("$name plays at $g, above the 1.0 SoundPool can do", g <= 1f)
            assertTrue("$name plays at $g, which is further down than the table allows", g >= 0.4f)
        }
    }

    @Test
    fun theTableIsExactlyTheFilesInRaw() {
        val files = raw.listFiles().orEmpty()
            .filter { it.isFile && it.extension == "wav" }
            .map { it.nameWithoutExtension }
            .toSet()
        assertEquals(
            "the gain table and res/raw disagree about which effects exist",
            files.sorted(),
            Levels.EFFECTS.sorted()
        )
    }

    @Test
    fun theFinishCueStartsTwoStreams() {
        val layers = Levels.layers(Levels.FINISH_CUE)
        assertEquals("the finish cue must start the chime and the tick", 2, layers.size)
        assertEquals("production_finished", layers[0].name)
        assertEquals(1f, layers[0].gain, 0f)
        assertEquals("interact", layers[1].name)
        assertEquals(Levels.FINISH_TICK_GAIN, layers[1].gain, 0f)
        assertEquals("the tick has to be loud enough to be heard under the music", 0.8f, layers[1].gain, 0f)
        // the tick has to be a file that is loaded, or the second stream never starts
        assertTrue(Levels.FINISH_TICK in Levels.EFFECTS)
    }

    @Test
    fun everythingElseStartsOneStream() {
        for (name in Levels.EFFECTS - setOf(Levels.FINISH_CUE)) {
            val layers = Levels.layers(name)
            assertEquals("$name should start one stream", 1, layers.size)
            assertEquals(name, layers[0].name)
            assertEquals(Levels.gain(name), layers[0].gain, 0f)
        }
    }

    @Test
    fun theLoopsPlayAtTheirOwnLevel() {
        assertEquals(0.38f, Levels.loopGain("production"), 0f)
        assertEquals(0.77f, Levels.loopGain("production_lumberyard"), 0f)
        assertEquals(0.81f, Levels.loopGain("treasurechest_accessible"), 0f)
        for (name in listOf("production", "production_lumberyard", "treasurechest_accessible")) {
            assertTrue("$name plays too loud as a loop", Levels.loopGain(name) < 1f)
        }
        // a sound with no loop level of its own loops at its one-shot gain
        assertEquals(Levels.gain("production_farm"), Levels.loopGain("production_farm"), 0f)
    }

    @Test
    fun theThreeLoopsWereReLevelledToMinusOne() {
        for (name in listOf("production", "production_lumberyard", "treasurechest_accessible")) {
            val wav = read(name)
            assertTrue("$name peaks at ${wav.peakDb} dBFS, above the -1.0 ceiling", wav.peakDb <= -1.0)
            assertTrue("$name peaks at ${wav.peakDb} dBFS, so the limiter pass is missing", wav.peakDb > -1.3)
            assertEquals("$name was re-levelled into more than one channel", 1, wav.channels)
        }
        // sample rate and length are untouched by the pass
        val production = read("production")
        assertEquals(44100f, production.rate, 0f)
        assertEquals(131265L, production.frames)
        val lumberyard = read("production_lumberyard")
        assertEquals(44100f, lumberyard.rate, 0f)
        assertEquals(153669L, lumberyard.frames)
        val chest = read("treasurechest_accessible")
        assertEquals(48000f, chest.rate, 0f)
        assertEquals(207283L, chest.frames)
    }

    @Test
    fun aLoopSitsAboveTheMusicAndATap() {
        // measured, not assumed: the three loops land about -22 dBFS RMS once their gain is applied
        for (name in listOf("production", "production_lumberyard", "treasurechest_accessible")) {
            val wav = read(name)
            val level = wav.rmsDb + 20.0 * log10(Levels.loopGain(name).toDouble())
            assertTrue("$name plays at $level dBFS RMS as a loop, under the music bed", level > -23.0)
            assertTrue("$name plays at $level dBFS RMS as a loop, which is too hot", level < -21.0)
        }
    }
}
