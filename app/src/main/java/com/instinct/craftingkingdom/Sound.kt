package com.instinct.craftingkingdom

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool

/**
 * The original game's own sounds, extracted from the APK.
 * Effects go through SoundPool on the sound effect stream, music through MediaPlayer on the
 * music stream, so each slider is independent and Android's own volume keys still work.
 *
 * Every effect plays at its own gain from [Levels], and the finish cue plays as two streams, so
 * nothing is far louder than its neighbour and the quiet sounds can be heard over the music.
 */
class Sound(private val ctx: Context) {

    private var pool: SoundPool? = null
    private var music: MediaPlayer? = null
    private val ids = mutableMapOf<String, Int>()
    private var loaded = false
    private var productionStream = 0
    private var productionName = ""
    private var chestStream = 0
    private var visible = true

    private val effects = Levels.EFFECTS

    fun start() {
        if (pool == null) {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            pool = SoundPool.Builder().setMaxStreams(6).setAudioAttributes(attrs).build()
            for (name in effects) {
                val resId = ctx.resources.getIdentifier(name, "raw", ctx.packageName)
                if (resId != 0) {
                    ids[name] = pool!!.load(ctx, resId, 1)
                }
            }
            pool!!.setOnLoadCompleteListener { _, _, _ -> loaded = true }
        }
        startMusic()
    }

    private fun startMusic() {
        if (music != null) return
        val resId = ctx.resources.getIdentifier("bg_music", "raw", ctx.packageName)
        if (resId == 0) return
        music = MediaPlayer.create(ctx, resId)?.apply {
            isLooping = true
            setVolume(vol(Settings.musicLevel(ctx)), vol(Settings.musicLevel(ctx)))
            runCatching { start() }
        }
    }

    private fun vol(percent: Int): Float = (percent.coerceIn(0, 100) / 100f)

    fun play(name: String) {
        if (!visible) return
        val p = pool ?: return
        val level = vol(Settings.sfxLevel(ctx))
        if (level <= 0f) return
        // the finish cue is two streams started together: the chime, and its tick underneath
        for (layer in Levels.layers(name)) {
            val id = ids[layer.name] ?: continue
            val v = level * layer.gain
            if (v <= 0f) continue
            p.play(id, v, v, 1, 0, 1f)
        }
    }

    /** keeps a production sound going for as long as the slot is producing */
    fun startProductionLoop(name: String) {
        if (!visible) return
        if (productionName == name && productionStream != 0) return
        stopProductionLoop()
        val p = pool ?: return
        val id = ids[name] ?: return
        val v = vol(Settings.sfxLevel(ctx)) * Levels.loopGain(name)
        if (v <= 0f) return
        productionStream = p.play(id, v, v, 1, -1, 1f)
        productionName = name
    }

    fun stopProductionLoop() {
        if (productionStream != 0) pool?.stop(productionStream)
        productionStream = 0
        productionName = ""
    }

    /** a chest on the map announces itself continuously, on its own stream */
    fun startChestLoop() {
        if (!visible) return
        if (chestStream != 0) return
        val p = pool ?: return
        val id = ids["treasurechest_accessible"] ?: return
        val v = vol(Settings.sfxLevel(ctx)) * Levels.loopGain("treasurechest_accessible")
        if (v <= 0f) return
        chestStream = p.play(id, v, v, 1, -1, 1f)
    }

    fun stopChestLoop() {
        if (chestStream != 0) pool?.stop(chestStream)
        chestStream = 0
    }

    fun applyVolumes() {
        val v = vol(Settings.musicLevel(ctx))
        music?.setVolume(v, v)
        // a muted effects channel silences the loops that are already running
        if (v >= 0f && Settings.sfxLevel(ctx) <= 0) {
            stopProductionLoop()
            stopChestLoop()
        }
    }

    /** his standing rule: sound stops when he leaves the app */
    fun pauseAll() {
        visible = false
        stopProductionLoop()
        stopChestLoop()
        runCatching { if (music?.isPlaying == true) music?.pause() }
        pool?.autoPause()
    }

    fun resumeAll() {
        visible = true
        startMusic()
        applyVolumes()
        runCatching { if (music?.isPlaying == false) music?.start() }
        pool?.autoResume()
    }

    fun release() {
        runCatching { music?.stop(); music?.release() }
        music = null
        pool?.release()
        pool = null
        ids.clear()
    }
}
