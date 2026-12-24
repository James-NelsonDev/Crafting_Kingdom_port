package com.instinct.craftingkingdom

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * The screen that puts an older round back.
 *
 * He cannot open a JSON file, so this is the only way he can reach a copy of the save: the copies
 * are named by the day they were taken, and each one says the round, the gold and the estate level
 * it held, in the same words the map uses.
 *
 * A restore throws away the round he is in, so it takes two taps. The first one turns the copy's
 * row into the question, which says both sides in his terms: what the copy holds, and what he has
 * now that will go. Nothing is armed by walking onto the screen and nothing restores on one tap.
 */
fun restoreRows(
    s: GameState,
    copies: List<Engine.DailyCopy>,
    armed: String?,
    locale: Locale,
    tap: (Engine.DailyCopy) -> Unit,
    cancel: () -> Unit,
    navigate: (Screen) -> Unit
): List<Item> {
    val items = mutableListOf<Item>()
    items.add(Item(Texts.s(R.string.restore_header), isHeading = true))
    if (copies.isEmpty()) items.add(Item(Texts.s(R.string.restore_none)))
    for (copy in copies) {
        val day = copyDate(copy.day, locale)
        when {
            copy.problem == Engine.CopyProblem.Newer ->
                items.add(Item(Texts.s(R.string.restore_copy_newer, day)))
            copy.problem != null ->
                items.add(Item(Texts.s(R.string.restore_copy_unreadable, day)))
            armed == copy.day -> {
                items.add(Item(restoreAskText(copy, s, locale)) { tap(copy) })
                items.add(Item(Texts.s(R.string.restore_cancel)) { cancel() })
            }
            else -> items.add(Item(restoreLine(copy, locale)) { tap(copy) })
        }
    }
    items.add(Item(Texts.s(R.string.back)) { navigate(Screen.Options) })
    return items
}

/** What the screen hands the item builder, so the wiring stays out of the rows. */
class RestoreNav(
    val copies: List<Engine.DailyCopy> = emptyList(),
    val armed: String? = null,
    val locale: Locale = Locale.ENGLISH,
    val tap: (Engine.DailyCopy) -> Unit = {},
    val cancel: () -> Unit = {}
)

/** one copy, with the three numbers he judges it by */
fun restoreLine(copy: Engine.DailyCopy, locale: Locale): String = Texts.s(
    R.string.restore_copy,
    copyDate(copy.day, locale),
    copy.round,
    Engine.fmt(copy.gold),
    copy.estateLevel
)

/**
 * The question the first tap turns into: what the copy holds, and what goes if he goes back to it.
 * It is one sentence he can act on, and the same words are said out loud when he arms it.
 */
fun restoreAskText(copy: Engine.DailyCopy, s: GameState, locale: Locale): String = Texts.s(
    R.string.restore_ask,
    copyDate(copy.day, locale),
    copy.round,
    Engine.fmt(copy.gold),
    copy.estateLevel,
    s.ascensions + 1,
    Engine.fmt(s.gold),
    s.estateLevel
)

/** the day a copy was taken, written out the way the language writes dates */
fun copyDate(day: String, locale: Locale): String = runCatching {
    LocalDate.parse(day).format(DateTimeFormatter.ofPattern("d MMMM yyyy", locale))
}.getOrElse { day }

/** the language a date is written in: the one the game is speaking, not the phone's */
fun copyLocale(tag: String): Locale =
    if (tag == LANG_INDONESIAN) Locale.forLanguageTag("id-ID") else Locale.ENGLISH
