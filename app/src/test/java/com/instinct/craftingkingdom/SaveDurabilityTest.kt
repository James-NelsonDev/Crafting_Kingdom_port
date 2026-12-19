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
 * The save used to be written straight over the live file, and a file that could not be read was
 * replaced with a fresh game without a word. Both are how a whole round disappears. It is now
 * written to a temporary file and moved into place in one step, the file it replaces is kept as a
 * backup, and a save that cannot be read says so instead of quietly starting over.
 */
class SaveDurabilityTest {

    private lateinit var dir: File
    private lateinit var main: File
    private lateinit var temp: File
    private lateinit var backup: File

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
        dir = Files.createTempDirectory("save").toFile()
        main = File(dir, "game.json")
        temp = File(dir, "game.json.tmp")
        backup = File(dir, "game.json.bak")
    }

    @After
    fun tearDown() {
        dir.deleteRecursively()
    }

    private fun stateWith(gold: Long): GameState {
        val s = GameState()
        s.gold = gold
        s.storage[1] = 7
        return s
    }

    @Test
    fun aSavedRoundComesBackExactly() {
        Engine.saveTo(main, temp, backup, stateWith(4_321))
        val loaded = Engine.loadFrom(main, backup) { }
        assertEquals(4_321L, loaded.state.gold)
        assertEquals(7, loaded.state.storage[1])
        assertNull("a good save should not need a word", loaded.note)
    }

    @Test
    fun aFirstRunIsNotAFailure() {
        val loaded = Engine.loadFrom(main, backup) { }
        assertNull("a game that was never saved has nothing to recover", loaded.note)
        assertEquals(Tuning.START_GOLD, loaded.state.gold)
    }

    @Test
    fun aHalfWrittenSaveFallsBackToTheLastGoodOne() {
        Engine.saveTo(main, temp, backup, stateWith(1_000))
        Engine.saveTo(main, temp, backup, stateWith(2_000))
        // the kill happened mid write: the live file is now rubbish
        main.writeText("{\"gold\": 20")

        var restored = false
        val loaded = Engine.loadFrom(main, backup) { restored = true }
        assertEquals("the last good copy was not used", 1_000L, loaded.state.gold)
        assertNotNull("it did not say the save had to be recovered", loaded.note)
        assertTrue("the good copy was not put back in place", restored)
    }

    @Test
    fun aSaveThatCannotBeReadAndHasNoCopySaysSo() {
        main.writeText("not a save at all")
        val loaded = Engine.loadFrom(main, backup) { }
        assertNotNull("it started a fresh game without a word", loaded.note)
        assertEquals(Tuning.START_GOLD, loaded.state.gold)
    }

    @Test
    fun theTemporaryFileNeverBecomesTheSave() {
        Engine.saveTo(main, temp, backup, stateWith(500))
        assertTrue("the save itself is missing", main.exists())
        assertTrue("the temporary file was left behind", !temp.exists())
        assertTrue("the save is not readable", main.readText().trim().endsWith("}"))
    }

    @Test
    fun theBackupIsTheCopyBeforeTheLatestSave() {
        Engine.saveTo(main, temp, backup, stateWith(100))
        Engine.saveTo(main, temp, backup, stateWith(200))
        assertTrue("no backup was kept", backup.exists())
        val fromBackup = Engine.loadFrom(backup, File(dir, "none.json")) { }
        assertEquals(100L, fromBackup.state.gold)
    }
}
