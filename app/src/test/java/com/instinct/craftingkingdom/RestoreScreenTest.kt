package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.util.Locale

/**
 * The screen that lists the copies and asks before it throws a round away.
 *
 * The words are the test: every row he meets is checked for what it says, in both languages, and
 * the two taps are checked as two taps - the first one only asks, and the copy it asks about is the
 * only one the second one can restore.
 */
class RestoreScreenTest {

    private val english = Locale.ENGLISH
    private val indonesian = copyLocale(LANG_INDONESIAN)

    private val aDay = File("/tmp/a")
    private val otherDay = File("/tmp/b")

    @Before
    fun setUp() {
        install("values")
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun install(folder: String) {
        PluralStrings.install()
        val byName = ScreensStrings.load("src/main/res/$folder/strings.xml") +
            ScreensStrings.load("src/main/res/$folder/strings_screens.xml") +
            ScreensStrings.load("src/main/res/$folder/strings_restore.xml")
        val ids = mutableMapOf<Int, String>()
        for (f in R.string::class.java.fields) {
            if (f.type != Int::class.javaPrimitiveType) continue
            val v = byName[f.name] ?: continue
            ids[f.getInt(null)] = v
        }
        Texts.installResolver { id, args ->
            val raw = ids[id] ?: ""
            if (args.isEmpty()) raw else String.format(Locale.US, raw, *args)
        }
    }

    private fun round(gold: Long = 500_000L, round: Int = 3, estate: Int = 4): GameState {
        val s = GameState()
        s.gold = gold
        s.ascensions = round
        s.estateLevelsBuilt = estate
        s.estateLevel = estate
        return s
    }

    /** the order the engine hands them over in: the newest day first */
    private fun copies(): List<Engine.DailyCopy> = listOf(
        Engine.DailyCopy(aDay, "2026-12-24", round = 3, gold = 500_000L, estateLevel = 4),
        Engine.DailyCopy(otherDay, "2026-12-23", round = 2, gold = 100L, estateLevel = 1)
    )

    private fun rows(
        copies: List<Engine.DailyCopy> = copies(),
        armed: String? = null,
        locale: Locale = english,
        tapped: MutableList<Engine.DailyCopy> = mutableListOf(),
        cancelled: MutableList<Boolean> = mutableListOf()
    ): List<Item> = restoreRows(
        s = round(),
        copies = copies,
        armed = armed,
        locale = locale,
        tap = { tapped.add(it) },
        cancel = { cancelled.add(true) },
        navigate = { }
    )

    // ---- what he hears on the screen ---------------------------------------------------------

    @Test
    fun theScreenSaysWhatItIsAndThatSevenAreKept() {
        val items = rows()
        assertTrue(items.first().isHeading)
        assertEquals(Texts.s(R.string.restore_header), items.first().text)
        assertTrue("the heading does not say how many are kept", items.first().text.contains("seven"))
    }

    @Test
    fun everyCopySaysItsDayRoundGoldAndEstateLevel() {
        val items = rows()
        assertEquals("24 December 2026. Round 3, 500000 gold, estate level 4.", items[1].text)
        assertEquals("23 December 2026. Round 2, 100 gold, estate level 1.", items[2].text)
    }

    @Test
    fun theNewestCopyComesFirst() {
        val items = rows()
        assertTrue("the newest copy is not first", items[1].text.startsWith("24 December 2026"))
        assertTrue("the older copy is not under it", items[2].text.startsWith("23 December 2026"))
    }

    @Test
    fun withNoCopiesItSaysWhenTheFirstOneArrives() {
        val items = rows(copies = emptyList())
        assertEquals(Texts.s(R.string.restore_header), items[0].text)
        assertEquals(Texts.s(R.string.restore_none), items[1].text)
        assertEquals(Texts.s(R.string.back), items[2].text)
    }

    // ---- two taps, and only two --------------------------------------------------------------

    @Test
    fun theFirstTapOnlyAsksAndSaysBothSidesInHisTerms() {
        val tapped = mutableListOf<Engine.DailyCopy>()
        val items = rows(armed = "2026-12-24", tapped = tapped)
        assertTrue("arming a copy restored it", tapped.isEmpty())
        val ask = items[1].text
        assertTrue("the question does not name the day: $ask", ask.contains("24 December 2026"))
        assertTrue("the question does not say what the copy holds: $ask", ask.contains("round 3"))
        assertTrue("the question does not say what the copy holds: $ask", ask.contains("500000 gold"))
        assertTrue("the question does not say what goes: $ask", ask.contains("round 4"))
        assertTrue("the question does not say what goes: $ask", ask.contains("estate level 4"))
        assertTrue("the question does not say what happens next: $ask", ask.contains("Double tap to confirm"))
        assertEquals(Texts.s(R.string.restore_cancel), items[2].text)
    }

    @Test
    fun onlyTheArmedCopyAsksAndTheOthersStayPlain() {
        val items = rows(armed = "2026-12-24")
        assertTrue(items[1].text.contains("Double tap to confirm"))
        assertFalse("the copy he did not arm is asking too", items[2].text.contains("Double tap to confirm"))
    }

    @Test
    fun theSecondTapRestoresTheCopyItAskedAbout() {
        val tapped = mutableListOf<Engine.DailyCopy>()
        val items = rows(armed = "2026-12-24", tapped = tapped)
        items[1].action?.invoke()
        assertEquals(1, tapped.size)
        assertEquals("2026-12-24", tapped[0].day)
    }

    @Test
    fun theCancelRowPutsItBackWithoutRestoring() {
        val tapped = mutableListOf<Engine.DailyCopy>()
        val cancelled = mutableListOf<Boolean>()
        val items = rows(armed = "2026-12-24", tapped = tapped, cancelled = cancelled)
        items[2].action?.invoke()
        assertEquals(1, cancelled.size)
        assertTrue(tapped.isEmpty())
    }

    @Test
    fun anUnarmedCopyIsTheOneHeTapsToArmIt() {
        val tapped = mutableListOf<Engine.DailyCopy>()
        val items = rows(tapped = tapped)
        items[1].action?.invoke()
        assertEquals("2026-12-24", tapped[0].day)
    }

    // ---- a copy that cannot be put back ------------------------------------------------------

    @Test
    fun aCopyThatCannotBeReadSaysWhyAndDoesNothing() {
        val bad = Engine.DailyCopy(File("/tmp/x"), "2026-12-23", problem = Engine.CopyProblem.Unreadable)
        val items = rows(copies = listOf(bad))
        assertEquals("23 December 2026. This copy cannot be read, so it is skipped.", items[1].text)
        assertNull("a copy that cannot be read is still tappable", items[1].action)
    }

    @Test
    fun aCopyFromANewerBuildSaysWhyAndDoesNothing() {
        val newer = Engine.DailyCopy(File("/tmp/y"), "2026-12-22", problem = Engine.CopyProblem.Newer)
        val items = rows(copies = listOf(newer))
        assertTrue(items[1].text.startsWith("22 December 2026. This copy was written by a newer version"))
        assertNull(items[1].action)
    }

    // ---- the other language ------------------------------------------------------------------

    @Test
    fun theDatesAndTheNumbersAreWrittenInIndonesianToo() {
        install("values-in")
        val items = rows(locale = indonesian)
        assertTrue("the date is not written in Indonesian: ${items[1].text}", items[1].text.contains("24 Desember 2026"))
        assertTrue(items[1].text.contains("Ronde 3"))
        assertTrue(items[1].text.contains("emas 500000"))
    }

    @Test
    fun everyWordOnTheScreenExistsInBothLanguages() {
        val en = ScreensStrings.load("src/main/res/values/strings_restore.xml")
        val id = ScreensStrings.load("src/main/res/values-in/strings_restore.xml")
        assertEquals("the two languages do not say the same set of things", en.keys, id.keys)
        assertTrue(en.isNotEmpty())
    }
}
