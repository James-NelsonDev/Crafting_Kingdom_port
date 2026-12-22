package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

/**
 * The save used to be written on the thread drawing the screen, once per action and once a second
 * for every production that finished. A burst of finishes meant a burst of whole save files while
 * the screen waited. These pin the writer down: one write for a burst, one failure said out loud,
 * and a save that keeps trying rather than losing the round in silence.
 */
class SaveWriterTest {

    private fun waitUntil(limitMs: Long = 2_000L, condition: () -> Boolean): Boolean {
        val until = System.currentTimeMillis() + limitMs
        while (System.currentTimeMillis() < until) {
            if (condition()) return true
            Thread.sleep(10)
        }
        return condition()
    }

    @Test
    fun aBurstOfChangesBecomesOneWrite() {
        val writes = AtomicInteger()
        val writer = SaveWriter(write = { writes.incrementAndGet(); true }, debounceMs = 40)
        try {
            repeat(20) { writer.markDirty() }
            assertTrue("nothing was ever written", waitUntil { writes.get() >= 1 })
            Thread.sleep(250)
            assertEquals("a burst was written more than once", 1, writes.get())
        } finally {
            writer.stop()
        }
    }

    @Test
    fun nothingIsWrittenWhenNothingChanged() {
        val writes = AtomicInteger()
        val writer = SaveWriter(write = { writes.incrementAndGet(); true }, debounceMs = 10)
        try {
            Thread.sleep(120)
            assertEquals(0, writes.get())
        } finally {
            writer.stop()
        }
    }

    @Test
    fun aChangeMadeWhileWritingIsWrittenAgain() {
        val writes = AtomicInteger()
        val writer = SaveWriter(
            write = {
                writes.incrementAndGet()
                if (writes.get() == 1) writerRef?.markDirty()
                true
            },
            debounceMs = 10
        )
        writerRef = writer
        try {
            writer.markDirty()
            assertTrue("the second change was lost", waitUntil { writes.get() >= 2 })
        } finally {
            writerRef = null
            writer.stop()
        }
    }

    @Test
    fun aFailedSaveIsSaidOnceAndKeepsTrying() {
        val attempts = AtomicInteger()
        val failures = AtomicInteger()
        val writer = SaveWriter(
            write = { attempts.incrementAndGet(); false },
            onFailure = { failures.incrementAndGet() },
            debounceMs = 20
        )
        try {
            writer.markDirty()
            assertTrue("it stopped trying after one failure", waitUntil { attempts.get() >= 2 })
            Thread.sleep(150)
            assertEquals("the failure was said more than once", 1, failures.get())
            assertTrue("the round was not kept as unsaved", writer.hasUnsavedWork())
        } finally {
            writer.stop()
        }
    }

    @Test
    fun aSaveThatWorksAgainSaysNothingMore() {
        val attempt = AtomicInteger()
        val failures = AtomicInteger()
        val writer = SaveWriter(
            write = { attempt.incrementAndGet() == 2 },
            onFailure = { failures.incrementAndGet() },
            debounceMs = 20
        )
        try {
            writer.markDirty()
            assertTrue(waitUntil { attempt.get() >= 2 })
            Thread.sleep(120)
            assertEquals(1, failures.get())
            assertFalse("a good save left the round marked", writer.hasUnsavedWork())
        } finally {
            writer.stop()
        }
    }

    @Test
    fun leavingTheAppWritesAtOnce() {
        val writes = AtomicInteger()
        val writer = SaveWriter(write = { writes.incrementAndGet(); true }, debounceMs = 5_000)
        try {
            writer.markDirty()
            assertEquals(0, writes.get())
            assertTrue(writer.saveNow())
            assertEquals("the pause did not write", 1, writes.get())
        } finally {
            writer.stop()
        }
    }

    companion object {
        @Volatile private var writerRef: SaveWriter? = null
    }
}
