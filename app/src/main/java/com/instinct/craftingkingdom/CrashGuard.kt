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
 *
 * Two rules it must not break: it never writes over a save that came from a newer build (that is
 * what [maySave] is for, and the choice screen depends on it), and it chains one handler per
 * process, however many times the screen is created again.
 */
object CrashGuard {

    private const val FILE = "last-problem.txt"

    /** the round being played, so the handler can write it without reaching into the screen */
    @Volatile var live: GameState? = null

    /** false while a newer build's save is on the phone: nothing may be written over it */
    @Volatile var maySave: Boolean = true

    private var save: ((GameState) -> Boolean)? = null
    private var write: ((String) -> Unit)? = null
    private var version: String = ""

    /** how many handlers this process has chained: one, however often the screen is created */
    @Volatile var chained: Int = 0
        private set

    fun install(save: (GameState) -> Boolean, version: String, write: (String) -> Unit) {
        this.save = save
        this.version = version
        this.write = write
        if (chained > 0) return
        chained = 1
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            handle(error)
            // the system still does what it would have done
            previous?.uncaughtException(thread, error)
        }
    }

    /** what the handler does with a crash, apart from handing it on */
    fun handle(error: Throwable) {
        runCatching {
            if (maySave) live?.let { save?.invoke(it) }
            write?.invoke(describe(error, version))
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
