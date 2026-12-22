package com.instinct.craftingkingdom

import android.content.Context
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager

/**
 * Where a message that has just happened should be said.
 *
 * The screen reader gets an announcement event: it speaks straight away, without moving the
 * screen reader's focus and without taking him off the row he is on. With no screen reader running
 * the app speaks for itself, which is what it does everywhere else. When a screen reader is
 * running but would not take the event, nothing else speaks, so a message is never said twice.
 */
enum class AnnounceRoute { SCREEN_READER, SELF_VOICE, NONE }

object Announcement {

    /** how long a line about something that happened on its own waits for a quiet moment */
    const val ROUTINE_HOLD_MS = 3_000L

    fun holdMs(urgency: Urgency): Long = if (urgency == Urgency.LATER) ROUTINE_HOLD_MS else 0L

    fun route(text: String, screenReaderOn: Boolean): AnnounceRoute = when {
        text.isBlank() -> AnnounceRoute.NONE
        screenReaderOn -> AnnounceRoute.SCREEN_READER
        else -> AnnounceRoute.SELF_VOICE
    }
}

/**
 * Sends a transient message to the screen reader as an announcement.
 *
 * This is the accessibility announcement route, not a toast: toasts are read unreliably by screen
 * readers, and on newer Android they are not read at all unless the app happens to be in front.
 */
class Announcer(private val ctx: Context) {

    private val manager: AccessibilityManager? =
        ctx.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager

    /** true when a screen reader is running, whether or not it explores by touch */
    fun screenReaderOn(): Boolean = manager?.isEnabled == true

    /** true when the message went to a screen reader; false when there is none to take it */
    fun announce(text: String): Boolean {
        if (text.isBlank()) return false
        val m = manager ?: return false
        if (!m.isEnabled) return false
        return runCatching {
            val event = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_ANNOUNCEMENT)
            event.packageName = ctx.packageName
            event.className = "android.widget.TextView"
            event.text.add(text)
            m.sendAccessibilityEvent(event)
            true
        }.getOrDefault(false)
    }
}
