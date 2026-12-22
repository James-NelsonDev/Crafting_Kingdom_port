package com.instinct.craftingkingdom

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

/**
 * A crash had nothing behind it: no handler, no save, and the app simply stopped. What is kept now
 * is one short line naming the fault and the version, because a stack trace is not something he can
 * read out.
 */
class CrashGuardTest {

    private lateinit var dir: File

    @Before
    fun setUp() {
        TestStrings.install()
        dir = Files.createTempDirectory("crash").toFile()
    }

    @After
    fun tearDown() {
        dir.deleteRecursively()
    }

    @Test
    fun theLineNamesTheVersionAndTheFault() {
        val error = IllegalStateException("no such slot")
        val line = CrashGuard.describe(error, "0.9.22")
        assertTrue("no version: $line", line.contains("0.9.22"))
        assertTrue("no fault: $line", line.contains("IllegalStateException"))
        assertTrue("no message: $line", line.contains("no such slot"))
        assertTrue("no place: $line", line.contains("CrashGuardTest"))
        // one line, not a report
        assertEquals("it is not one line", 1, line.lines().size)
    }

    @Test
    fun aProblemIsKeptAndReadBack() {
        assertNull("a fresh install has nothing to say", CrashGuard.lastProblem(dir))
        CrashGuard.record(dir, "Version 1. Nothing.")
        assertEquals("Version 1. Nothing.", CrashGuard.lastProblem(dir))
    }

    @Test
    fun anEmptyProblemIsNotAProblem() {
        CrashGuard.record(dir, "   ")
        assertNull(CrashGuard.lastProblem(dir))
    }

    @Test
    fun aNewerSaveOnThePhoneIsNeverWrittenOverByACrash() {
        val writes = java.util.concurrent.atomic.AtomicInteger()
        CrashGuard.live = GameState()
        CrashGuard.maySave = false
        CrashGuard.install(save = { writes.incrementAndGet(); true }, version = "1.0", write = { })
        CrashGuard.handle(RuntimeException("boom"))
        assertEquals("a crash wrote over a newer build's save", 0, writes.get())
        // and when it is our save again, a crash writes it
        CrashGuard.maySave = true
        CrashGuard.handle(RuntimeException("boom"))
        assertEquals(1, writes.get())
    }

    @Test
    fun oneHandlerPerProcessHoweverOftenTheScreenIsCreated() {
        CrashGuard.install(save = { true }, version = "1.0", write = { })
        CrashGuard.install(save = { true }, version = "1.0", write = { })
        CrashGuard.install(save = { true }, version = "1.0", write = { })
        assertEquals("a handler was chained again on every screen", 1, CrashGuard.chained)
    }

    @Test
    fun theRoundBeingPlayedIsWhatTheHandlerWouldWrite() {
        // the handler writes whatever round it is pointed at, so a crash on a new screen does not
        // save the round from an old one
        val first = GameState().also { it.gold = 77L }
        CrashGuard.live = first
        assertEquals(77L, CrashGuard.live?.gold)
        val second = GameState().also { it.gold = 88L }
        CrashGuard.live = second
        assertEquals(88L, CrashGuard.live?.gold)
        CrashGuard.live = null
    }

    @Test
    fun theLineSurvivesBeingWrittenAndReadBack() {
        val line = CrashGuard.describe(RuntimeException("boom"), "9.9")
        CrashGuard.record(dir, line)
        assertTrue(CrashGuard.lastProblem(dir)!!.contains("9.9"))
        assertTrue(CrashGuard.lastProblem(dir)!!.contains("boom"))
    }
}
