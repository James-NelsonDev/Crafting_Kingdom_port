package com.instinct.craftingkingdom

/**
 * The last few things the game said, so a line can be heard again.
 *
 * A message used to live in one row at the top of the screen and nowhere else: a second message
 * overwrote the first, and that row is a one-pixel `Text` that TalkBack cannot focus, so a sale
 * total he half heard was gone. Every line that is said now lands here first, with the words the
 * row keeps and the words that were spoken, because a routine line is shortened for speaking and
 * the row above it is not.
 *
 * The buffer is a ring: the eleventh line pushes the first out. It is held in memory and never
 * saved, because a line about what just happened means nothing after a restart.
 */
object Messages {

    /** how many lines are kept: a sale, its undo and the two answers after it */
    const val KEPT = 10

    data class Line(val text: String, val spoken: String, val at: Long)

    private val lines = ArrayDeque<Line>()

    /** a line that has just been said, in the words the row keeps and the words he heard */
    fun note(text: String, spoken: String, at: Long) {
        if (text.isBlank()) return
        lines.addFirst(Line(text, spoken.ifBlank { text }, at))
        while (lines.size > KEPT) lines.removeLast()
    }

    /** newest first, which is the order the screen reads them in */
    fun all(): List<Line> = lines.toList()

    /** the line to say again: the last one, or null when nothing has been said yet */
    fun last(): Line? = lines.firstOrNull()

    /** a fresh visit starts with nothing said */
    fun clear() = lines.clear()
}

/**
 * The Messages screen: the last ten things the game said, and the row that says the last one again.
 *
 * It exists because the one row at the top of the screen is not reachable: it is drawn at one
 * scaled pixel so it never takes space, which also means TalkBack cannot put its focus on it. This
 * screen is the same words in rows he can reach, newest first, with the where-you-are hint at the
 * top when the game has one, so the nudge is no longer said once and lost.
 */
fun messageRows(
    nudge: String?,
    repeat: (String) -> Unit,
    navigate: (Screen) -> Unit
): List<Item> {
    val items = mutableListOf<Item>()
    items.add(Item(Texts.s(R.string.messages_header), isHeading = true))
    val last = Messages.last()
    if (last == null) {
        items.add(Item(Texts.s(R.string.messages_none_yet)))
    } else {
        items.add(Item(Texts.s(R.string.messages_repeat)) { repeat(last.text) })
    }
    if (nudge != null) items.add(Item(Texts.s(R.string.messages_where, nudge)))
    // newest first, and each one a row of its own so a screen reader can walk back through them
    for (line in Messages.all()) items.add(Item(line.text))
    items.add(Item(Texts.s(R.string.back)) { navigate(Screen.Map) })
    return items
}
