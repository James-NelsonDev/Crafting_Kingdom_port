package com.instinct.craftingkingdom

import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

/**
 * A save with no version key could not be migrated or refused: a save written by a newer build
 * opened silently with everything this build did not know about dropped, and was then written over.
 */
class SaveVersionTest {

    private lateinit var dir: File
    private lateinit var main: File
    private lateinit var temp: File
    private lateinit var backup: File

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
        dir = Files.createTempDirectory("savever").toFile()
        main = File(dir, "game.json")
        temp = File(dir, "game.json.tmp")
        backup = File(dir, "game.json.bak")
    }

    @After
    fun tearDown() {
        dir.deleteRecursively()
    }

    @Test
    fun everySaveSaysWhichShapeItIsIn() {
        val s = GameState()
        s.gold = 1_234L
        assertEquals(GameState.SAVE_VERSION, s.toJson().getInt("version"))
        assertTrue(Engine.saveTo(main, temp, backup, s))
        assertEquals(GameState.SAVE_VERSION, JSONObject(main.readText()).getInt("version"))
    }

    @Test
    fun aSaveFromBeforeTheVersionKeyStillOpens() {
        // exactly what the old build wrote: no version at all
        main.writeText("{\"gold\": 4321, \"storageCap\": 300}")
        val loaded = Engine.loadFrom(main, backup) { }
        assertNull("an older save needs no word", loaded.note)
        assertNull("an older save is not a newer save", loaded.newerVersion)
        assertFalse(loaded.readOnly)
        assertEquals(4321L, loaded.state.gold)
        assertEquals(300, loaded.state.storageCap)
    }

    @Test
    fun theMigrationHookRunsAndStampsTheVersion() {
        val old = JSONObject("{\"gold\": 7}")
        assertEquals(1, GameState.versionOf(old))
        val now = GameState.migrate(old, GameState.versionOf(old))
        assertEquals(GameState.SAVE_VERSION, GameState.versionOf(now))
        assertEquals(7L, GameState.fromJson(now).gold)
    }

    @Test
    fun aSaveFromANewerBuildIsRefusedAndLeftAlone() {
        val newer = JSONObject()
            .put("version", GameState.SAVE_VERSION + 1)
            .put("gold", 999L)
            .put("somethingThisBuildHasNeverHeardOf", true)
        main.writeText(newer.toString())
        val before = main.readText()

        val loaded = Engine.loadFrom(main, backup) { error("a newer save must not be restored over") }
        assertNotNull("it did not notice the save came from a newer build", loaded.newerVersion)
        assertEquals(GameState.SAVE_VERSION + 1, loaded.newerVersion)
        assertTrue("it would have written over the newer save", loaded.readOnly)
        assertEquals("the newer save was touched", before, main.readText())
    }

    @Test
    fun aCopyOfTheSaveIsKeptForEachVersion() {
        Engine.saveTo(main, temp, backup, GameState().also { it.gold = 500L })
        val first = Engine.backupForVersion(main, "0.9.22")
        assertNotNull("no copy was kept", first)
        assertEquals(500L, JSONObject(first!!.readText()).getLong("gold"))

        // the save moves on, and the copy for that version is not written over a second time
        Engine.saveTo(main, temp, backup, GameState().also { it.gold = 900L })
        val again = Engine.backupForVersion(main, "0.9.22")
        assertEquals(first.path, again!!.path)
        assertEquals("the version copy was replaced", 500L, JSONObject(again.readText()).getLong("gold"))

        // a new version gets its own copy, of the save as it stands now
        val next = Engine.backupForVersion(main, "0.9.23")
        assertEquals(900L, JSONObject(next!!.readText()).getLong("gold"))
    }

    @Test
    fun aVersionNameThatIsNotAFilenameIsStillSafe() {
        Engine.saveTo(main, temp, backup, GameState())
        val copy = Engine.backupForVersion(main, "1.0 beta/2")
        assertNotNull(copy)
        assertTrue(copy!!.name.startsWith("game.json.v1.0_beta_2"))
    }

    @Test
    fun aSaveThatCannotBeWrittenSaysSo() {
        // a directory where the temporary file should go: the write cannot succeed
        val blocked = File(dir, "blocked")
        blocked.mkdirs()
        assertFalse(Engine.saveTo(main, blocked, backup, GameState()))
    }
}
