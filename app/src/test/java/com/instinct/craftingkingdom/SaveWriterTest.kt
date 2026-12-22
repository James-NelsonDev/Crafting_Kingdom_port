package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

/**
 * The save used to be written on the thread drawing the screen, once per action and once a second
 * for every production that finished, and the round was serialised from that writer thread while
 * the clock changed it. These pin down what replaced it: one write for a burst, a snapshot taken on
 * the drawing thread, no two writes close together, one failure said out loud, and a pause that
 * cannot write over a write already in flight.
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

    private fun writer(
        writes: AtomicInteger,
        failures: AtomicInteger = AtomicInteger(),
        debounceMs: Long = 40L,
        minIntervalMs: Long = 0L,
        ok: () -> Boolean = { true }
    ): SaveWriter = SaveWriter(
        snapshot = { "{\"gold\":1}" },
        write = { writes.incrementAndGet(); ok() },
        onFailure = { failures.incrementAndGet() },
        debounceMs = debounceMs,
        minIntervalMs = minIntervalMs
    )

    @Test
    fun aBurstOfChangesBecomesOneWrite() {
        val writes = AtomicInteger()
        val w = writer(writes)
        try {
            repeat(20) { w.markDirty() }
            assertTrue("nothing was ever written", waitUntil { writes.get() >= 1 })
            Thread.sleep(250)
            assertEquals("a burst was written more than once", 1, writes.get())
        } finally {
            w.stop()
        }
    }

    @Test
    fun nothingIsWrittenWhenNothingChanged() {
        val writes = AtomicInteger()
        val w = writer(writes, debounceMs = 10L)
        try {
            Thread.sleep(150)
            assertEquals(0, writes.get())
        } finally {
            w.stop()
        }
    }

    @Test
    fun noTwoWritesAreCloserTogetherThanTheInterval() {
        val writes = AtomicInteger()
        // an interval of a second, with something changing every 20ms
        val w = writer(writes, debounceMs = 10L, minIntervalMs = 400L)
        try {
            repeat(40) {
                w.markDirty()
                Thread.sleep(20)
            }
            Thread.sleep(500)
            assertTrue("nothing was written at all", writes.get() >= 1)
            assertTrue("it wrote ${writes.get()} times in a second", writes.get() <= 3)
        } finally {
            w.stop()
        }
    }

    @Test
    fun theRoundIsReadOnTheDrawingThreadNotTheWriter() {
        val drawing = Executors.newSingleThreadExecutor { r -> Thread(r, "ck-drawing") }
        val seen = AtomicReference<String>("")
        val w = SaveWriter(
            snapshot = { seen.set(Thread.currentThread().name); "{}" },
            write = { true },
            post = { block -> drawing.execute(block) },
            debounceMs = 10L,
            minIntervalMs = 0L
        )
        try {
            w.markDirty()
            assertTrue("nothing was written", waitUntil { seen.get().isNotEmpty() })
            assertEquals("the round was read off the drawing thread", "ck-drawing", seen.get())
        } finally {
            w.stop()
            drawing.shutdown()
        }
    }

    @Test
    fun leavingTheAppWritesAtOnce() {
        val writes = AtomicInteger()
        val w = writer(writes, debounceMs = 5_000L, minIntervalMs = 5_000L)
        try {
            w.markDirty()
            assertEquals(0, writes.get())
            assertTrue(w.saveNow())
            assertEquals("the pause did not write", 1, writes.get())
        } finally {
            w.stop()
        }
    }

    @Test
    fun aFailedSaveIsSaidOnceAndKeepsTrying() {
        val writes = AtomicInteger()
        val failures = AtomicInteger()
        val w = writer(writes, failures, debounceMs = 20L, ok = { false })
        try {
            w.markDirty()
            assertTrue("it stopped trying after one failure", waitUntil { writes.get() >= 2 })
            assertEquals("the failure was said more than once", 1, failures.get())
            assertTrue("the round was not kept as unsaved", w.hasUnsavedWork())
        } finally {
            w.stop()
        }
    }

    @Test
    fun aSnapshotThatCannotBeBuiltIsAFailureNotASilentSuccess() {
        val failures = AtomicInteger()
        val w = SaveWriter(
            snapshot = { error("no round to write") },
            write = { true },
            onFailure = { failures.incrementAndGet() },
            debounceMs = 10L,
            minIntervalMs = 0L
        )
        try {
            w.markDirty()
            assertTrue("a snapshot that threw was taken as a good save", waitUntil { failures.get() >= 1 })
        } finally {
            w.stop()
        }
    }

    @Test
    fun aChangeMadeWhileWritingIsWrittenAgain() {
        val writes = AtomicInteger()
        var w: SaveWriter? = null
        w = SaveWriter(
            snapshot = { "{}" },
            write = {
                writes.incrementAndGet()
                if (writes.get() == 1) w?.markDirty()
                true
            },
            debounceMs = 10L,
            minIntervalMs = 0L
        )
        try {
            w.markDirty()
            assertTrue("the second change was lost", waitUntil { writes.get() >= 2 })
        } finally {
            w.stop()
        }
    }
}
