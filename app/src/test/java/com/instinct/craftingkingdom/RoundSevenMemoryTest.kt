package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Round seven, what the game forgets: the castle's category, the codex's place, and the report on
 * the way back in.
 *
 * The two preferences are only worth anything if they are read on the next launch and written on
 * the change rather than on the way out, so what the phone keeps is checked where it can be: the
 * pure rules that decide what comes back off the phone, and the source of the two places that read
 * and write them. The resume is the one he has complained about before in another shape, so it is
 * checked twice: that the finishes are said once, and that an open is not a return.
 */
class RoundSevenMemoryTest {

    private val now = 1_000_000_000_000L

    private val main = File("src/main/java/com/instinct/craftingkingdom/MainActivity.kt").readText()
    private val settings = File("src/main/java/com/instinct/craftingkingdom/Settings.kt").readText()
    private val resumeSrc = File("src/main/java/com/instinct/craftingkingdom/ResumePath.kt").readText()

    @Before
    fun setUp() {
        ScreensStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun lumberyard(): GameState {
        val s = GameState()
        s.gold = 10_000_000
        s.storageCap = 1_000
        Engine.openLocation(s, "Lumberyard")
        Engine.selectProduct(s, "Lumberyard", 0, 1)
        return s
    }

    // ---- Y1: the castle remembers his category -------------------------------------------------

    @Test
    fun aFreshInstallOpensTheCastleOnSelling() {
        assertEquals(Remembered.DEFAULT_CATEGORY, Remembered.category(null))
        assertEquals("Selling", Remembered.category(null))
        assertEquals("Selling", Remembered.category(""))
        assertEquals("Selling", Remembered.category("   "))
    }

    @Test
    fun theCategoryHeChoseIsTheOneHeComesBackTo() {
        // the second launch reads what the first one wrote
        for (cat in Remembered.categories) {
            assertEquals("a chosen category did not survive the launch", cat, Remembered.category(cat))
        }
        assertEquals("Automations", Remembered.category("Automations"))
        assertEquals("Slots", Remembered.category("Slots"))
    }

    @Test
    fun aCategoryTheCastleNoLongerOffersFallsBackRatherThanOpeningOnNothing() {
        assertEquals("Selling", Remembered.category("Merchant"))
        assertEquals("Selling", Remembered.category("selling"))
        // the rows he hears are the castle's own list, so a stored name is checked against them
        assertTrue(Remembered.categories.contains(Remembered.DEFAULT_CATEGORY))
    }

    @Test
    fun theCategoryIsKeptInSettingsAndWrittenOnTheChange() {
        assertTrue("the category has no key in Settings", settings.contains("QUEST_CATEGORY"))
        assertTrue("the category is not read back through the remembered rule",
            settings.contains("Remembered.category(prefs(ctx).getString(QUEST_CATEGORY, null))"))
        assertTrue("the category is never written", settings.contains("fun setQuestCategory("))
        // the write is on the change: the row he pressed, not the moment the app closes
        assertTrue("the castle's category row does not write the choice",
            main.contains("Settings.setQuestCategory(ctx, c)"))
        assertTrue("the category is not read at first composition",
            main.contains("mutableStateOf(Settings.questCategory(ctx))"))
        assertFalse("the category still starts at a hard-coded Selling",
            main.contains("mutableStateOf(\"Selling\")"))
        // nothing writes it on the way out: a process killed in the background never gets there
        assertFalse("the category is written somewhere else as well",
            Regex("setQuestCategory").findAll(main).count() > 1)
    }

    // ---- Y2: the codex remembers its place -----------------------------------------------------

    @Test
    fun theCodexOpensOnTheSectionHeLeftItIn() {
        for (section in Codex.sections) {
            assertEquals(section, Remembered.section(section))
        }
        assertEquals(Codex.PRODUCTS, Remembered.section(null))
        assertEquals(Codex.PRODUCTS, Remembered.section("nothing-like-this"))
    }

    @Test
    fun theSiteIsKeptOnlyWhereASiteMeansAnything() {
        assertEquals("Workshop", Remembered.site("Workshop", Codex.PRODUCTS))
        // a site only means anything while the goods are open
        assertEquals("", Remembered.site("Workshop", Codex.SITES))
        assertEquals("", Remembered.site(null, Codex.PRODUCTS))
        assertEquals("", Remembered.site("Atlantis", Codex.PRODUCTS))
    }

    @Test
    fun theCodexSectionAndSiteAreKeptAndWrittenOnTheChange() {
        assertTrue(settings.contains("CODEX_SECTION"))
        assertTrue(settings.contains("CODEX_SITE"))
        assertTrue("the codex section is not read at first composition",
            main.contains("mutableStateOf(Settings.codexSection(ctx))"))
        assertTrue("the codex site is not read at first composition",
            main.contains("Settings.codexSite(ctx, Settings.codexSection(ctx))"))
        assertTrue("choosing a section does not write it", main.contains("Settings.setCodexSection(ctx, section)"))
        assertTrue("choosing a site does not write it", main.contains("Settings.setCodexSite(ctx, site)"))
    }

    @Test
    fun theFindTextIsClearedOnOpenRatherThanRestored() {
        assertTrue("the find row no longer starts empty",
            main.contains("var codexQuery by remember { mutableStateOf(\"\") }"))
        assertFalse("the find text is being kept on the phone", main.contains("setCodexQuery"))
        assertFalse("the find text is being read off the phone", settings.contains("CODEX_QUERY"))
    }

    @Test
    fun leavingTheGoodsForAnotherSectionDropsTheSiteHeWasIn() {
        // a section that is not the goods comes back with no site at all, which is what the
        // screen already does; the stored one is dropped with it so the two cannot disagree
        assertTrue(main.contains("codexSite = Remembered.NO_SITE"))
        assertTrue(main.contains("Settings.setCodexSite(ctx, Remembered.NO_SITE)"))
    }

    // ---- Y3: coming back is not arriving -------------------------------------------------------

    @Test
    fun theFirstLookIsAnOpenAndNotAReturn() {
        val watch = ResumePath.Watch()
        assertEquals(ResumePath.Return.First, watch.arrived(now))
        // and it stays an open while he is in the game
        assertEquals(ResumePath.Return.First, watch.arrived(now + 60_000))
    }

    @Test
    fun aMomentInAnotherAppIsNotWorthALine() {
        val watch = ResumePath.Watch()
        watch.left(now)
        assertEquals(ResumePath.Return.Soon, watch.arrived(now + 10_000))
        // the leaving is spent: a second look is the open it has become
        assertEquals(ResumePath.Return.First, watch.arrived(now + 11_000))
    }

    @Test
    fun fiveMinutesInAnotherAppIsAReturn() {
        val watch = ResumePath.Watch()
        watch.left(now)
        val back = watch.arrived(now + 5 * 60_000)
        assertTrue("five minutes away was not treated as a return", back is ResumePath.Return.Back)
        assertEquals(5 * 60_000L, (back as ResumePath.Return.Back).awayMs)
        assertEquals(ResumePath.Return.First, watch.arrived(now + 5 * 60_000 + 1_000))
    }

    @Test
    fun theReturnSaysTheSameReportTheColdOpenSays() {
        val s = lumberyard()
        Engine.startProduction(s, "Lumberyard", 0, now)
        val away = 5 * 60_000L
        val report = ResumePath.report(s, now + away, now)
        assertNotNull("a slot finished while he was away and the return said nothing", report)
        val text = report!!.text()
        assertTrue("the report does not say what finished", text.contains(Texts.s(R.string.away_finished, 1)))
        assertTrue("the report does not say how long he was away", text.contains("5"))
    }

    @Test
    fun theFinishesAreSaidOnceAndTheTickThatFollowsSaysNothing() {
        val s = lumberyard()
        Engine.startProduction(s, "Lumberyard", 0, now)
        val back = now + 5 * 60_000L
        val report = ResumePath.report(s, back, now)
        assertNotNull(report)
        // the report has already said the finish, so the tick that lands on the return must not
        assertNull("the same finishes are said twice", Engine.tick(s, back)?.message)
        assertNull("the finishes are said a third time a second later", Engine.tick(s, back + 1_000)?.message)
        // and the goods are in the store, counted once
        assertEquals(1, s.storage[1] ?: 0)
    }

    @Test
    fun aReturnWithinTheMinuteSaysNothingAtAll() {
        val s = lumberyard()
        Engine.startProduction(s, "Lumberyard", 0, now)
        assertNull("a ten second absence was reported", ResumePath.report(s, now + 10_000, now))
        // it is still caught up, so the tick after it has nothing to announce either
        assertNull(Engine.tick(s, now + 11_000)?.message)
    }

    @Test
    fun theReturnCatchesUpWithTheCatchUpTickAndNeverTheLiveOne() {
        // the house rules act only while he is watching, so a return may not let them act on the
        // time he was in a call
        assertTrue("the return runs the catch-up tick", resumeSrc.contains("Engine.tick(s, now)"))
        assertFalse("the return runs the live tick, so a house rule can sell what he never saw",
            resumeSrc.contains("Engine.tickLive("))
    }

    @Test
    fun theGameKeepsTickingInTheBackgroundSoTheWatcherStillSeesTheStore() {
        // the save file is what the watcher reads, so the loop must keep advancing it: a paused loop
        // makes a store that fills behind the app invisible to the alert. Nothing is spoken and no
        // house rule fires, because the background step is the catch-up tick, not the live one.
        assertTrue("the clock stops in the background",
            main.contains("if (!AppLifecycle.inForeground) {"))
        assertTrue("the background branch does not tick",
            main.contains("BackgroundTick.step(state, now)"))
        assertTrue("the return is never looked at", main.contains("val back = resume.arrived(now)"))
        assertTrue("the return does not spend the tally",
            main.contains("ResumePath.report(state, now, state.lastOpenMs, background.take())"))
    }

    @Test
    fun theTickThatLandsOnTheReturnIsSkippedRatherThanSaid() {
        // the branch that says the report moves on to the next second, so the live tick below it
        // never runs on the finishes the report has just covered
        val branch = main.substringAfter("val back = resume.arrived(now)")
            .substringBefore("Engine.ensureBaselines(state)")
        assertTrue("the return branch does not skip the tick", branch.contains("continue"))
        assertTrue("the return branch does not say the report", branch.contains("say(away)"))
        // the cold open keeps its own report, so an open is never a return as well
        assertTrue("the open path no longer builds its own report",
            main.contains("AwayReport.build(state, now, lastOpen, caughtUp?.finished ?: 0)"))
    }
}
