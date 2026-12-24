package com.instinct.craftingkingdom

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Build
import android.os.Handler
import android.os.Looper

/**
 * The original game's own sounds, extracted from the APK.
 * Effects go through SoundPool on the sound effect stream, music through MediaPlayer on the
 * music stream, so each slider is independent and Android's own volume keys still work.
 *
 * Every effect plays at its own gain from [Levels], and the finish cue plays as two streams, so
 * nothing is far louder than its neighbour and the quiet sounds can be heard over the music.
 *
 * The game asks for the speakers and gives them back, rather than using them for the life of the
 * process: it takes the audio focus when it starts making a sound, hands it over the moment it
 * stops, pauses where it is when a call arrives, plays quieter when another app only wants to be
 * heard over it, and goes quiet the moment the headphones come out. What that means in each case
 * is decided by [SoundPolicy]; this class only does it.
 */
class Sound(private val ctx: Context, freshStart: Boolean = true) {

    init {
        // opening the game is a fresh decision about the speakers; a rebuilt screen is not
        if (freshStart) Headphones.out = false
    }

    /** opening the game, rather than a screen rebuilt under him: only an open clears the silence */
    private val freshEntry = freshStart

    private val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val policy = SoundPolicy(headphonesOut = Headphones.out)
    private val main = Handler(Looper.getMainLooper())

    private var pool: SoundPool? = null
    private var music: MediaPlayer? = null
    private val ids = mutableMapOf<String, Int>()
    private var loaded = false
    private var productionStream = 0
    private var productionName = ""
    private var chestStream = 0
    private var listening = false

    /** the gain everything is multiplied by while another app is being listened to */
    private var duck = 1f

    /**
     * Said when the headphones come out and the game goes quiet. It is the only word about any of
     * this: a line through the same announcement as every other message, never a row to dismiss.
     */
    var onHeadphonesPulled: (() -> Unit)? = null

    private val effects = Levels.EFFECTS

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change -> onFocus(change) }

    private val focusRequest: AudioFocusRequest =
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            // the game ducks by itself, so the system must not pause it on a may-duck request
            .setWillPauseWhenDucked(false)
            // a call is answered with silence now and the sound when the call is over
            .setAcceptsDelayedFocusGain(true)
            .setOnAudioFocusChangeListener(focusListener)
            .build()

    /** the jack letting go, and the jack taking a headset back */
    private val plug = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                AudioManager.ACTION_AUDIO_BECOMING_NOISY -> apply(policy.headphonesPulled())
                AudioManager.ACTION_HEADSET_PLUG ->
                    if (intent.getIntExtra("state", 0) == 1) apply(policy.headphonesBack())
            }
        }
    }

    /** a Bluetooth headset coming back sends no plug broadcast, only a device of its own */
    private val devices = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
            if (addedDevices.any { it.isSink && it.type in HEADSETS }) {
                apply(policy.headphonesBack())
            }
        }
    }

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
        listen(true)
        apply(policy.foreground(muted = nothingToHear(), fresh = freshEntry))
    }

    private fun nothingToHear(): Boolean =
        Settings.musicLevel(ctx) <= 0 && Settings.sfxLevel(ctx) <= 0

    private fun startMusic() {
        if (music != null) return
        val resId = ctx.resources.getIdentifier("bg_music", "raw", ctx.packageName)
        if (resId == 0) return
        music = MediaPlayer.create(ctx, resId)?.apply {
            isLooping = true
            val v = vol(Settings.musicLevel(ctx)) * duck
            setVolume(v, v)
            runCatching { start() }
        }
    }

    private fun vol(percent: Int): Float = (percent.coerceIn(0, 100) / 100f)

    fun play(name: String) {
        if (!policy.audible) return
        val p = pool ?: return
        val level = vol(Settings.sfxLevel(ctx)) * duck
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
        if (!policy.audible) return
        if (productionName == name && productionStream != 0) return
        stopProductionLoop()
        val p = pool ?: return
        val id = ids[name] ?: return
        val v = vol(Settings.sfxLevel(ctx)) * Levels.loopGain(name) * duck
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
        if (!policy.audible) return
        if (chestStream != 0) return
        val p = pool ?: return
        val id = ids["treasurechest_accessible"] ?: return
        val v = vol(Settings.sfxLevel(ctx)) * Levels.loopGain("treasurechest_accessible") * duck
        if (v <= 0f) return
        chestStream = p.play(id, v, v, 1, -1, 1f)
    }

    fun stopChestLoop() {
        if (chestStream != 0) pool?.stop(chestStream)
        chestStream = 0
    }

    /** a slider or a mute toggle moved */
    fun applyVolumes() {
        val nothing = nothingToHear()
        // moving a slider in Options is him asking to hear the game again, so it is also the way
        // back from the headphones having gone quiet
        if (!nothing && policy.headphonesOut) apply(policy.headphonesBack())
        apply(policy.muted(nothing))
        // a muted effects channel silences the loops that are already running
        if (Settings.sfxLevel(ctx) <= 0) {
            stopProductionLoop()
            stopChestLoop()
        }
        applyLevels()
    }

    /** his standing rule: sound stops when he leaves the app, and the factory does not */
    fun pauseAll() {
        apply(policy.left())
    }

    /** he is back in front of the game, or a rebuilt screen is showing */
    fun resumeAll(fresh: Boolean = true) {
        apply(policy.foreground(muted = nothingToHear(), fresh = fresh))
    }

    fun release() {
        apply(policy.released())
        listen(false)
        runCatching { music?.stop(); music?.release() }
        music = null
        pool?.release()
        pool = null
        ids.clear()
    }

    // ---- the focus, and the sound that follows it ----

    private fun onFocus(change: Int) {
        when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> apply(policy.gained())
            // a call, a prompt or the screen reader: quieter, never stopped
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> apply(policy.interrupted())
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> apply(policy.duck())
            AudioManager.AUDIOFOCUS_LOSS -> apply(policy.lost())
        }
    }

    private fun apply(step: SoundPolicy.Step) {
        var s = step
        when (s.focus) {
            SoundPolicy.Focus.TAKE -> {
                if (am.requestAudioFocus(focusRequest) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
                    policy.granted()
                } else {
                    // a call in progress, or an app that will hand the focus over when it is done:
                    // the game stays quiet and is given the gain when the speakers are free
                    s = policy.refused()
                }
            }
            SoundPolicy.Focus.DROP -> {
                am.abandonAudioFocusRequest(focusRequest)
                policy.dropped()
            }
            SoundPolicy.Focus.KEEP -> Unit
        }
        when (s.output) {
            SoundPolicy.Output.PLAY -> resumeSound()
            SoundPolicy.Output.PAUSE -> pauseInPlace()
            SoundPolicy.Output.SILENT -> silence()
            SoundPolicy.Output.KEEP -> Unit
        }
        setDuck(s.ducked)
        Headphones.out = policy.headphonesOut
        if (s.headphonesPulled) onHeadphonesPulled?.invoke()
    }

    private fun resumeSound() {
        startMusic()
        runCatching { if (music?.isPlaying == false) music?.start() }
        pool?.autoResume()
        applyLevels()
    }

    /**
     * A permanent loss: the streams stay where they are, so the music carries on from the bar it
     * stopped on when he opens the game again rather than starting from the top.
     */
    private fun pauseInPlace() {
        runCatching { if (music?.isPlaying == true) music?.pause() }
        pool?.autoPause()
    }

    private fun silence() {
        stopProductionLoop()
        stopChestLoop()
        runCatching { if (music?.isPlaying == true) music?.pause() }
        pool?.autoPause()
    }

    private fun setDuck(ducked: Boolean) {
        duck = if (ducked) SoundPolicy.DUCKED_GAIN else 1f
        applyLevels()
    }

    private fun applyLevels() {
        val m = vol(Settings.musicLevel(ctx)) * duck
        music?.setVolume(m, m)
        if (productionStream != 0 && productionName.isNotEmpty()) {
            val p = vol(Settings.sfxLevel(ctx)) * Levels.loopGain(productionName) * duck
            pool?.setVolume(productionStream, p, p)
        }
        if (chestStream != 0) {
            val c = vol(Settings.sfxLevel(ctx)) * Levels.loopGain(CHEST) * duck
            pool?.setVolume(chestStream, c, c)
        }
    }

    // ---- hearing the phone ----

    private fun listen(on: Boolean) {
        runCatching {
            if (on && !listening) {
                val filter = IntentFilter().apply {
                    addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
                    addAction(AudioManager.ACTION_HEADSET_PLUG)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    ctx.registerReceiver(plug, filter, Context.RECEIVER_NOT_EXPORTED)
                } else {
                    ctx.registerReceiver(plug, filter)
                }
                am.registerAudioDeviceCallback(devices, main)
                listening = true
            } else if (!on && listening) {
                ctx.unregisterReceiver(plug)
                am.unregisterAudioDeviceCallback(devices)
                listening = false
            }
        }
    }

    companion object {
        private const val CHEST = "treasurechest_accessible"

        /** the outputs that are his ears and not the room */
        private val HEADSETS = setOf(
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_USB_HEADSET,
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
            AudioDeviceInfo.TYPE_BLE_HEADSET,
            AudioDeviceInfo.TYPE_HEARING_AID
        )
    }
}
