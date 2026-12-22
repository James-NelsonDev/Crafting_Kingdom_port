package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The one sentence a new player gets on the map heading. It names the next thing to do, it is left
 * behind by real events rather than by a clock, and a save that has already been played never hears
 * a word of it. No new map row is allowed: MapOrderTest pins the map.
 */
class OnboardingTest {

    private val now = 1_000_000_000_000L

    @Before
    fun setUp() {
        ScreensStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun heading(s: GameState, step: Int): String =
        mapRows(s, now, act = { }, navigate = { }, onboard = step).first().text

    private fun plainHeading(s: GameState): String = Texts.s(
        R.string.map_header,
        Engine.fmt(s.gold),
        Engine.fmt(s.storageUsed().toLong()),
        Engine.fmt(s.storageCap.toLong()),
        s.ascensions + 1
    )

    /** a fresh round played up to a real event, so the ladder has something to follow */
    private fun played(): GameState {
        val s = GameState()
        Engine.openLocation(s, "Lumberyard")
        return s
    }

    @Test
    fun aFreshSaveStartsAtTheFirstStep() {
        val s = GameState()
        assertEquals(0, Onboarding.startFor(s))
        assertEquals(0, Onboarding.reached(s))
        assertTrue("the first sentence is missing", heading(s, 0).contains(Texts.s(R.string.onboard_buy_site, Data.siteName("Lumberyard"), Engine.fmt(Data.location("Lumberyard")!!.unlock))))
    }

    @Test
    fun everyRealEventMovesTheLadderOnOneStep() {
        val s = GameState()
        s.gold = 1_000_000L
        assertEquals(0, Onboarding.reached(s))

        Engine.openLocation(s, "Lumberyard")
        assertEquals(1, Onboarding.reached(s))

        Engine.selectProduct(s, "Lumberyard", 0, Data.productNamed("Logs")!!.id)
        assertEquals(2, Onboarding.reached(s))

        Engine.startProduction(s, "Lumberyard", 0, now)
        assertEquals(3, Onboarding.reached(s))

        s.sold[Data.productNamed("Logs")!!.id] = 5L
        assertEquals(4, Onboarding.reached(s))

        Engine.automate(s, "Lumberyard", 0, now)
        assertEquals(5, Onboarding.reached(s))

        s.storageExtensions = 1
        assertEquals(6, Onboarding.reached(s))
    }

    @Test
    fun aSaveThatHasBeenPlayedStartsAtTheEnd() {
        assertEquals("a save with a site does not start at the end", 6, Onboarding.startFor(played()))
        val claimed = GameState()
        claimed.claims.add(Data.quests.first().id)
        assertEquals("a save with a claim does not start at the end", 6, Onboarding.startFor(claimed))
    }

    @Test
    fun aMigratedSaveNeverShowsASentence() {
        val s = played()
        val step = Onboarding.startFor(s)
        assertEquals("a migrated save does not start at the end", 6, step)
        assertEquals(plainHeading(s), heading(s, step))
        for (n in 0..5) {
            assertFalse("a sentence is showing at step $n", heading(s, step).contains(Onboarding.sentence(n, s)!!))
        }
    }

    @Test
    fun everyStepSaysItsOwnSentenceAndTheLastSaysNothing() {
        val s = GameState()
        for (step in 0..5) {
            val said = heading(s, step)
            assertTrue("step $step says nothing", said.startsWith(plainHeading(s)))
            assertTrue("step $step lost its sentence", said.contains(Onboarding.sentence(step, s)!!))
        }
        assertEquals("the last step still says something", plainHeading(s), heading(s, Onboarding.DONE))
    }

    @Test
    fun theHeadingStaysUnderFiftyWordsAtEveryStep() {
        val s = GameState()
        for (step in 0..6) {
            val words = heading(s, step).split(" ").count { it.isNotBlank() }
            assertTrue("the heading is $words words at step $step", words < 50)
        }
    }

    @Test
    fun theNumbersInTheSentenceComeFromTheGame() {
        val s = GameState()
        // the ladder quotes the price of the site, the time of the first good, the automation price
        // and the storage price; all four are read from the game, so none of them can drift
        assertTrue(Onboarding.sentence(0, s)!!.contains(Engine.fmt(Data.location("Lumberyard")!!.unlock)))
        assertTrue(Onboarding.sentence(1, s)!!.contains(Data.productNamed("Logs")!!.timeSec.toString()))
        assertTrue(Onboarding.sentence(3, s)!!.contains(Engine.fmt(s.automationPrice("Lumberyard", 0))))
        assertTrue(Onboarding.sentence(4, s)!!.contains(Engine.fmt(s.storageExtensionPrice())))
    }
}
