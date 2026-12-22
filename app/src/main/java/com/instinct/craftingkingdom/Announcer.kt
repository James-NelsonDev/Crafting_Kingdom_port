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

    /**
     * How long he has to have left the screen alone before a routine line is spoken.
     *
     * Every line goes out as an announcement, and a screen reader says announcements one after
     * another, so a line being spoken is a tap's answer queued behind it. A routine line is 42 to
     * 100 characters, which is two and a half to seven seconds of waiting for the answer to his own
     * tap. The line about something that happened on its own is therefore held while he is still
     * playing, instead of being said three seconds after the event whatever he is doing.
     */
    const val QUIET_MS = 5_000L

    /** the longest a routine line is allowed to be when it is spoken; the row keeps all of it */
    const val ROUTINE_MAX_CHARS = 60

    /**
     * How long this line still has to wait, given how long he has been quiet. Anything he did
     * himself waits for nothing. A routine line waits out the rest of [QUIET_MS], and with no
     * activity to go on it waits the flat [ROUTINE_HOLD_MS].
     */
    fun holdMs(urgency: Urgency, quietMs: Long = ROUTINE_HOLD_MS): Long =
        if (urgency == Urgency.NOW) 0L else (QUIET_MS - quietMs).coerceIn(0L, QUIET_MS)

    /**
     * The spoken form of a routine line: the whole line when it fits, and the part of it that does
     * when it does not, cut at a sentence, then a clause, then a word, and closed with a short
     * marker so he knows the row above holds the rest. A line is only ever shortened for speaking:
     * the row keeps every word of it, so nothing is lost.
     */
    fun cap(text: String, max: Int = ROUTINE_MAX_CHARS): String {
        if (text.length <= max) return text
        val head = text.take(max)
        val more = Texts.s(R.string.line_more)
        val sentence = head.lastIndexOf(". ").takeIf { it > 0 }?.plus(1)
        if (sentence != null) return head.substring(0, sentence).trimEnd() + " " + more
        val clause = maxOf(head.lastIndexOf("; "), head.lastIndexOf(", ")).takeIf { it > 0 }
        if (clause != null) {
            return head.substring(0, clause).trimEnd(' ', ',', ';', ':') + ". " + more
        }
        val word = head.lastIndexOf(' ')
        val body = if (word > 0) head.substring(0, word) else head
        return body.trimEnd(' ', ',', ';', ':') + ". " + more
    }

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
