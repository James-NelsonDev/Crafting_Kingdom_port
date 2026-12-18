package com.instinct.craftingkingdom

import android.content.Context

object Settings {
    private const val FILE = "ck_settings"
    private const val MUSIC = "musicVolume"
    private const val SFX = "sfxVolume"
    private const val MUSIC_MUTED = "musicMuted"
    private const val SFX_MUTED = "sfxMuted"
    private const val NOTIF = "notifications"
    private const val LANGUAGE = "language"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /** 0..100, defaults: music on but modest, effects clear */
    fun musicVolume(ctx: Context): Int = prefs(ctx).getInt(MUSIC, 40)
    fun setMusicVolume(ctx: Context, v: Int) = prefs(ctx).edit().putInt(MUSIC, v.coerceIn(0, 100)).apply()

    fun sfxVolume(ctx: Context): Int = prefs(ctx).getInt(SFX, 80)
    fun setSfxVolume(ctx: Context, v: Int) = prefs(ctx).edit().putInt(SFX, v.coerceIn(0, 100)).apply()

    /**
     * Muting is its own switch, never a slider pulled to zero, so the level he chose is still
     * there when he unmutes.
     */
    fun musicMuted(ctx: Context): Boolean = prefs(ctx).getBoolean(MUSIC_MUTED, false)
    fun setMusicMuted(ctx: Context, muted: Boolean) =
        prefs(ctx).edit().putBoolean(MUSIC_MUTED, muted).apply()

    fun sfxMuted(ctx: Context): Boolean = prefs(ctx).getBoolean(SFX_MUTED, false)
    fun setSfxMuted(ctx: Context, muted: Boolean) =
        prefs(ctx).edit().putBoolean(SFX_MUTED, muted).apply()

    /** what actually reaches the speakers: zero when muted, whatever the slider says otherwise */
    fun musicLevel(ctx: Context): Int = if (musicMuted(ctx)) 0 else musicVolume(ctx)
    fun sfxLevel(ctx: Context): Int = if (sfxMuted(ctx)) 0 else sfxVolume(ctx)

    fun notifications(ctx: Context): Boolean = prefs(ctx).getBoolean(NOTIF, true)
    fun setNotifications(ctx: Context, on: Boolean) = prefs(ctx).edit().putBoolean(NOTIF, on).apply()

    /** "" means follow the phone's own language */
    fun language(ctx: Context): String = prefs(ctx).getString(LANGUAGE, "") ?: ""
    fun setLanguage(ctx: Context, tag: String) = prefs(ctx).edit().putString(LANGUAGE, tag).apply()
}
