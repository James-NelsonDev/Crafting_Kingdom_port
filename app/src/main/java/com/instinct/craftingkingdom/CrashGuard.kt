package com.instinct.craftingkingdom

import android.content.Context
import java.io.File

/**
 * A crash used to take the whole round with it. There was no handler anywhere, so nothing was
 * written, the app simply stopped, and the only thing left was everything since the last save.
 *
 * Now the round is written on the way down, and the first line of what went wrong is kept together
 * with the version he is running. It is one short line, not a report: he reads it out, or exports
 * it, and the fault can be found again.
 */
object CrashGuard {

    private const val FILE = "last-problem.txt"

    /** the round being played, so the handler can write it without reaching into the screen */
    @Volatile var live: GameState? = null

    /**
     * Takes over from whatever handler was there, and hands the crash on to it afterwards, so the
     * system still does what it would have done.
     */
    fun install(save: (GameState) -> Boolean, version: String, write: (String) -> Unit) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                live?.let { save(it) }
                write(describe(error, version))
            }
            previous?.uncaughtException(thread, error)
        }
    }

    /** the version and the line that names the fault: the rest of a stack trace is not something he can say */
    fun describe(error: Throwable, version: String): String {
        val head = error.javaClass.name + (error.message?.let { ": $it" } ?: "")
        val at = error.stackTrace.firstOrNull()?.toString().orEmpty()
        val line = if (at.isEmpty()) head else head + " at " + at
        return "Version " + version + ". " + line
    }

    fun record(dir: File, text: String) {
        runCatching { File(dir, FILE).writeText(text) }
    }

    fun lastProblem(dir: File): String? =
        runCatching { File(dir, FILE).takeIf { it.exists() }?.readText()?.trim() }
            .getOrNull()
            ?.takeIf { it.isNotEmpty() }

    fun record(ctx: Context, text: String) = record(ctx.filesDir, text)
    fun lastProblem(ctx: Context): String? = lastProblem(ctx.filesDir)
}
