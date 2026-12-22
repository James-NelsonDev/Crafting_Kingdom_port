package com.instinct.craftingkingdom

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Options says which version he is running. He has been testing build after build, and until now
 * there was nothing in the app that would tell him which one he had, so a report like "the boosts
 * screen is wrong" could not be tied to a build.
 */
class VersionRowTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    @Test
    fun theOptionsScreenCarriesTheVersion() {
        val src = File("src/main/java/com/instinct/craftingkingdom/MainActivity.kt").readText()
        assertTrue("the options screen does not say the version", src.contains("R.string.version_row, version"))
        assertTrue("the version is not read from the installed build", src.contains("getPackageInfo"))
    }

    @Test
    fun theVersionLineReadsAsASentence() {
        val line = Texts.s(R.string.version_row, "0.9.22")
        assertTrue("the version line says nothing: $line", line.contains("0.9.22"))
        assertFalse("the version line looks like an id: $line", Regex("[a-z][A-Z]").containsMatchIn(line))
    }

    @Test
    fun theBuildIsTheOneBeingReleased() {
        val gradle = File("build.gradle.kts").readText()
        assertTrue("the version name is not the one being cut", gradle.contains("versionName = \"0.9.23\""))
        assertTrue("the version code was not raised", gradle.contains("versionCode = 13"))
    }
}
