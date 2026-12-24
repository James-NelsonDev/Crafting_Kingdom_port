package com.instinct.craftingkingdom

/**
 * Time until something, in the words he hears. A countdown is the one form of time that needs no
 * timezone arithmetic from him: "after midnight UTC" made him work out what that was in his own
 * day, "in 7 hours 12 minutes" does not.
 */
object Durations {

    /**
     * A moment on the clock in the phone's own time zone, in the language the game is speaking.
     *
     * The gift resets at midnight UTC, which is eight in the morning where he lives, so "in 7 hours
     * 12 minutes" answered how long and nothing answered when. This is the when.
     */
    fun clockAt(epochMs: Long, locale: java.util.Locale): String = runCatching {
        java.time.Instant.ofEpochMilli(epochMs)
            .atZone(java.time.ZoneId.systemDefault())
            .format(
                java.time.format.DateTimeFormatter
                    .ofLocalizedTime(java.time.format.FormatStyle.SHORT)
                    .withLocale(locale)
            )
    }.getOrElse { "" }

    /**
     * How long until [ms] milliseconds from now. Rounded up, so it never promises something sooner
     * than it comes.
     */
    /** A length of time he is told about: "45 seconds", "5 minutes", "1 hour 10 minutes" */
    fun spoken(seconds: Long): String = when {
        // "1 seconds" was one of the things he had to hear past
        seconds == 1L -> Texts.s(R.string.duration_second)
        seconds < 60L -> Texts.s(R.string.duration_seconds, seconds)
        else -> until(seconds * 1000L)
    }

    fun until(ms: Long): String {
        if (ms <= 0L) return Texts.s(R.string.duration_less_minute)
        val minutes = (ms + 59_999L) / 60_000L
        return when {
            minutes < 1L -> Texts.s(R.string.duration_less_minute)
            minutes == 1L -> Texts.s(R.string.duration_minute)
            minutes < 60L -> Texts.s(R.string.duration_minutes, minutes)
            minutes == 60L -> Texts.s(R.string.duration_hour)
            minutes % 60L == 0L -> Texts.s(R.string.duration_hours, minutes / 60L)
            else -> Texts.s(R.string.duration_hours_minutes, minutes / 60L, minutes % 60L)
        }
    }
}
