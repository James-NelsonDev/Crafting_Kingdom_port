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
    /** where he was looking, kept here because it is about him and not about the round */
    private const val QUEST_CATEGORY = "questCategory"
    private const val CODEX_SECTION = "codexSection"
    private const val CODEX_SITE = "codexSite"
    /** when the watcher last looked, written by the service and read by Options */
    private const val WATCH_BEAT = "watchBeat"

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

    /**
     * The castle's category filter, remembered so he does not re-pick it every session.
     *
     * Written the moment he changes it, never on the way out: a process killed in the background
     * never reaches a close, and the one thing he would notice losing is the row he just chose.
     */
    fun questCategory(ctx: Context): String =
        Remembered.category(prefs(ctx).getString(QUEST_CATEGORY, null))
    fun setQuestCategory(ctx: Context, category: String) =
        prefs(ctx).edit().putString(QUEST_CATEGORY, category).apply()

    /** the codex's section, and the site whose goods were open, kept the same way */
    fun codexSection(ctx: Context): String =
        Remembered.section(prefs(ctx).getString(CODEX_SECTION, null))
    fun setCodexSection(ctx: Context, section: String) =
        prefs(ctx).edit().putString(CODEX_SECTION, section).apply()

    fun codexSite(ctx: Context, section: String = codexSection(ctx)): String =
        Remembered.site(prefs(ctx).getString(CODEX_SITE, null), section)
    fun setCodexSite(ctx: Context, site: String) =
        prefs(ctx).edit().putString(CODEX_SITE, site).apply()

    /**
     * When the watcher last looked at the store, in milliseconds, or 0 when it never has. Written
     * by [WatchService]'s own loop and by nothing else: an app that could write this would be the
     * toggle again, and Options would claim a watcher that is not running.
     */
    fun watchBeat(ctx: Context): Long = prefs(ctx).getLong(WATCH_BEAT, 0L)
    fun setWatchBeat(ctx: Context, at: Long) = prefs(ctx).edit().putLong(WATCH_BEAT, at).apply()

    /** "" means follow the phone's own language */
    fun language(ctx: Context): String = prefs(ctx).getString(LANGUAGE, "") ?: ""
    fun setLanguage(ctx: Context, tag: String) = prefs(ctx).edit().putString(LANGUAGE, tag).apply()
}
