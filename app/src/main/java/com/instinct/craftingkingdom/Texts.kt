package com.instinct.craftingkingdom

import android.content.Context
import android.content.res.Resources
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes

/** Every word the game says comes from resources, so another language drops straight in. */
object Texts {
    private var res: Resources? = null
    private var resolver: ((Int, Array<out Any>) -> String)? = null
    private var pluralResolver: ((Int, Int) -> String)? = null

    fun install(ctx: Context) { res = ctx.resources }

    /** the unit tests have no Android resources, so they read the same strings.xml themselves */
    fun installResolver(f: (Int, Array<out Any>) -> String) { resolver = f }

    /** the same for plurals: the tests read plurals.xml and apply the English rule themselves */
    fun installPluralResolver(f: (Int, Int) -> String) { pluralResolver = f }

    fun s(@StringRes id: Int, vararg args: Any): String {
        res?.let { r ->
            return if (args.isEmpty()) r.getString(id) else r.getString(id, *args)
        }
        val f = resolver ?: error("Texts was never installed")
        return f(id, args)
    }

    /**
     * A counted noun, in the form the language uses for that number: "1 slot", "3 slots".
     *
     * Android picks the form from the language's own plural rules, so Indonesian answers every
     * count with its one form and English answers one and the rest differently.
     */
    fun plural(@PluralsRes id: Int, count: Int): String {
        res?.let { r -> return r.getQuantityString(id, count, count) }
        val f = pluralResolver ?: error("Texts was never installed")
        return f(id, count)
    }
}

/**
 * A sentence to speak, with the sound that belongs to it. The sound used to be guessed from the
 * English words in the sentence, which would have gone wrong the moment it spoke anything else.
 */
/**
 * How much a message is allowed to interrupt. Something he did himself is said at once; something
 * that happened on its own waits for a quiet moment, so a production finishing never cuts him off
 * in the middle of a quest line he is reading.
 */
enum class Urgency { NOW, LATER }

data class Msg(
    @StringRes val id: Int,
    val args: List<Any> = emptyList(),
    val sound: String = "button_tap",
    val urgency: Urgency = Urgency.NOW,
    /**
     * True only for a sale and for the undo itself, the two things that may leave the last sale
     * standing. Every other action is said through this one object, so this is where the undo is
     * put out of reach without a second list of what counts as an action.
     */
    val keepsLastSale: Boolean = false,
    /**
     * What is said out loud when it is not the whole line. Only the two lines that read out the
     * store use it: the row keeps every stack and the ear gets the total and the biggest.
     */
    val spoken: String? = null
) {
    fun text(): String = Texts.s(id, *args.toTypedArray())

    /** the words he hears: the short form when there is one, and the row's words otherwise */
    fun spokenText(): String = spoken ?: text()
}
