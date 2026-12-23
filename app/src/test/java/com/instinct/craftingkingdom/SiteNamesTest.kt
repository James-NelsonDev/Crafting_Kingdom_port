package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * The ore site is a mine and the stone site is not.
 *
 * In Indonesian the Mine was "Ranjau", which means landmine, and the word a mine should have,
 * "Tambang", was on the Quarry: an Indonesian player was told his ore came out of a bomb, and the
 * stone site was carrying the ore site's name.
 */
class SiteNamesTest {

    private val english = ScreensStrings.load("src/main/res/values/strings.xml")
    private val indonesian = ScreensStrings.load("src/main/res/values-in/strings.xml")

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(java.io.File("src/main/assets/gamedata.json").readText())
    }

    @Test
    fun theMineIsCalledAMineInIndonesian() {
        assertEquals("Tambang", indonesian["site_Mine"])
        assertEquals("Penggalian", indonesian["site_Quarry"])
    }

    @Test
    fun theMineIsNoLongerALandmine() {
        assertNotEquals("Ranjau", indonesian["site_Mine"])
    }

    @Test
    fun theTwoNamesAreDifferent() {
        val mine = indonesian["site_Mine"] ?: ""
        val quarry = indonesian["site_Quarry"] ?: ""
        assertNotEquals("the Mine and the Quarry share a name", mine, quarry)
        // and neither is the other with a word in front of it, which is the confusion being fixed
        assertFalse("the Quarry is the Mine with a prefix: $quarry", quarry.startsWith(mine))
        assertFalse("the Mine is the Quarry with a prefix: $mine", mine.startsWith(quarry))
    }

    @Test
    fun theTwoEnglishNamesAreDifferentToo() {
        val mine = english["site_Mine"] ?: ""
        val quarry = english["site_Quarry"] ?: ""
        assertNotEquals(mine, quarry)
        assertFalse(quarry.startsWith(mine))
        assertFalse(mine.startsWith(quarry))
    }

    @Test
    fun theMapSaysTheResourceRatherThanTheSiteId() {
        // the names reach the map through Data.siteName, so the rename has to be visible there
        assertEquals("Mine", Data.siteName("Mine"))
        assertEquals("Quarry", Data.siteName("Quarry"))
        assertTrue(Data.siteName("Mine") != Data.siteName("Quarry"))
    }
}
