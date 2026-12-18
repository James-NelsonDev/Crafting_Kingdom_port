package com.instinct.craftingkingdom

import android.content.Context
import android.content.res.Resources
import androidx.annotation.StringRes

/** Every word the game says comes from resources, so another language drops straight in. */
object Texts {
    private var res: Resources? = null
    private var resolver: ((Int, Array<out Any>) -> String)? = null

    fun install(ctx: Context) { res = ctx.resources }

    /** the unit tests have no Android resources, so they read the same strings.xml themselves */
    fun installResolver(f: (Int, Array<out Any>) -> String) { resolver = f }

    fun s(@StringRes id: Int, vararg args: Any): String {
        res?.let { r ->
            return if (args.isEmpty()) r.getString(id) else r.getString(id, *args)
        }
        val f = resolver ?: error("Texts was never installed")
        return f(id, args)
    }
}

/**
 * A sentence to speak, with the sound that belongs to it. The sound used to be guessed from the
 * English words in the sentence, which would have gone wrong the moment it spoke anything else.
 */
data class Msg(
    @StringRes val id: Int,
    val args: List<Any> = emptyList(),
    val sound: String = "button_tap"
) {
    fun text(): String = Texts.s(id, *args.toTypedArray())
}
