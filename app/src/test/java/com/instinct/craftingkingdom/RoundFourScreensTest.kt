package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Round four, the screens.
 *
 * S1: buying a site took one double tap with no confirmation and no "you have", on the largest
 * purchase in the game.
 * S2: the store said how much was used and never how much was free.
 * S3: a tap during a routine line waited two and a half to seven seconds for its own answer,
 * because every line is an announcement and announcements are said one after another.
 * S4: the estate runs to forty levels, so the shortfall line has to survive a level that asks for
 * six goods instead of two.
 */
class RoundFourScreensTest {

    private val now = 1_000_000_000_000L

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    // ---- S1: a site purchase takes two taps and says what he will have left ----------------

    private fun jeweler(): String = Data.siteName("Jeweler")
    private fun jewelerPrice(): Long = Data.location("Jeweler")!!.unlock

    private fun rich(): GameState {
        val s = GameState()
        s.gold = 41_000_000L
        return s
    }

    private fun siteRow(
        s: GameState,
        armed: String? = null,
        acted: MutableList<Msg> = mutableListOf(),
        bought: MutableList<String> = mutableListOf()
    ): Item = mapRows(
        s,
        now,
        act = { acted.add(it) },
        navigate = { },
        buyArmed = armed,
        buyTap = { bought.add(it) }
    ).first { it.text.startsWith(jeweler()) }

    @Test
    fun theRowSaysWhatThePurchaseLeavesHim() {
        val s = rich()
        val row = siteRow(s)
        assertEquals(
            Texts.s(
                R.string.loc_price_have,
                jeweler(),
                Engine.fmt(jewelerPrice()),
                Engine.fmt(41_000_000L),
                Engine.fmt(41_000_000L - jewelerPrice())
            ),
            row.text
        )
        assertTrue("the row does not say what is left", row.text.contains(Engine.fmt(11_000_000L)))
    }

    @Test
    fun theRowSaysWhatHeIsShortWhenHeCannotAffordIt() {
        val s = GameState()
        val row = siteRow(s)
        assertEquals(
            Texts.s(
                R.string.loc_price_short,
                jeweler(),
                Engine.fmt(jewelerPrice()),
                Engine.fmt(s.gold),
                Engine.fmt(jewelerPrice() - s.gold)
            ),
            row.text
        )
    }

    @Test
    fun theFirstTapArmsItAndBuysNothing() {
        val s = rich()
        val bought = mutableListOf<String>()
        val acted = mutableListOf<Msg>()
        siteRow(s, acted = acted, bought = bought).action!!.invoke()
        assertEquals("the row did not go to the guard", listOf("Jeweler"), bought)
        assertTrue("the first tap did something else as well", acted.isEmpty())
        assertFalse("the site was bought on the first tap", s.loc("Jeweler").owned)
    }

    @Test
    fun theGuardBuysOnTheSecondTapAndOnlyThen() {
        val guard = SiteGuard()
        assertFalse("the first tap bought it", guard.tap("Jeweler"))
        assertEquals("Jeweler", guard.armed)
        assertTrue("the second tap did not buy it", guard.tap("Jeweler"))
        assertNull("the guard stayed armed after buying", guard.armed)
    }

    @Test
    fun armingAnotherSiteMovesTheArmingRatherThanBuyingTheFirst() {
        val guard = SiteGuard()
        assertFalse(guard.tap("Jeweler"))
        assertFalse("the second site bought the first", guard.tap("Mine"))
        assertEquals("Mine", guard.armed)
    }

    @Test
    fun walkingAwayCancelsIt() {
        val guard = SiteGuard()
        guard.tap("Jeweler")
        guard.cancel()
        assertNull(guard.armed)
        assertFalse("a cancelled guard still bought", guard.tap("Jeweler"))
    }

    @Test
    fun theArmedRowAsksToConfirmAndIsTheSameRow() {
        val s = rich()
        val plain = mapRows(s, now, act = { }, navigate = { })
        val armed = mapRows(s, now, act = { }, navigate = { }, buyArmed = "Jeweler")
        assertEquals("arming changed the number of rows on the map", plain.size, armed.size)
        val row = armed.first { it.text.startsWith(Texts.s(R.string.loc_buy_ask).substringBefore("%")) }
        assertEquals(Texts.s(R.string.loc_buy_ask, jeweler(), Engine.fmt(jewelerPrice())), row.text)
        assertTrue("the confirm row cannot be tapped", row.action != null)
    }

    @Test
    fun aSiteHeCannotAffordIsAnsweredOnTheTapHeMade() {
        val s = GameState()
        val bought = mutableListOf<String>()
        val acted = mutableListOf<Msg>()
        siteRow(s, acted = acted, bought = bought).action!!.invoke()
        assertTrue("a purchase he cannot afford was armed anyway", bought.isEmpty())
        assertEquals("the tap was not answered", 1, acted.size)
        assertFalse("he bought a site he cannot afford", s.loc("Jeweler").owned)
    }

    @Test
    fun theAppArmsAndCancelsThroughTheGuard() {
        val src = File("src/main/java/com/instinct/craftingkingdom/MainActivity.kt").readText()
        assertTrue("the map does not get the armed site", src.contains("buyArmed = buyGuard.armed"))
        assertTrue("leaving the map does not cancel the purchase", src.contains("buyGuard.cancel()"))
        assertTrue("the second tap does not buy", src.contains("if (buyGuard.tap(name)) act(Engine.openLocation(state, name))"))
    }

    // ---- S2: the store says what is free ---------------------------------------------------

    private fun storageRow(s: GameState): Item = cityRows(s, act = { }, navigate = { }, setAmount = { })
        .first { it.text.startsWith(Texts.s(R.string.city_storage).substringBefore("%")) }

    @Test
    fun theStorageRowSaysHowMuchRoomIsLeft() {
        val s = GameState()
        s.storageCap = 2_000
        s.storage[1] = 1_850
        val row = storageRow(s)
        assertEquals(Texts.s(R.string.city_storage, Engine.fmt(1_850), Engine.fmt(2_000), Engine.fmt(150)), row.text)
        assertTrue("the free count is not in the row", row.text.contains("150"))
    }

    @Test
    fun aFullStoreSaysNothingIsFree() {
        val s = GameState()
        s.storageCap = 1_850
        s.storage[1] = 1_850
        assertTrue("a full store does not say zero: ${storageRow(s).text}", storageRow(s).text.contains(Engine.fmt(0)))
    }

    @Test
    fun theStackRowSaysWhatTheWholeStackIsWorth() {
        // round two's U1 put the total on the row; round four keeps it while the storage row grows
        val s = GameState()
        s.storageCap = 10_000
        s.storage[1] = 240
        val unit = s.salePrice(Data.product(1)!!)
        val row = cityRows(s, act = { }, navigate = { }, setAmount = { })
            .first { it.text.startsWith(Data.product(1)!!.display) }
        assertTrue("the stack total is gone: ${row.text}", row.text.contains(Engine.fmt(unit * 240)))
    }

    // ---- S3: a tap never waits behind a routine line ---------------------------------------

    @Test
    fun aRoutineLineIsHeldWhileHeIsStillPlaying() {
        assertTrue(
            "a routine line spoken over a fresh tap",
            Announcement.holdMs(Urgency.LATER, quietMs = 0L) > 0L
        )
        assertEquals(
            "the hold is not the rest of the quiet window",
            Announcement.QUIET_MS,
            Announcement.holdMs(Urgency.LATER, quietMs = 0L)
        )
    }

    @Test
    fun aRoutineLineGoesAsSoonAsHeStops() {
        assertEquals(
            "a routine line still waits after he has stopped",
            0L,
            Announcement.holdMs(Urgency.LATER, quietMs = Announcement.QUIET_MS)
        )
        assertEquals(0L, Announcement.holdMs(Urgency.LATER, quietMs = Announcement.QUIET_MS + 10_000L))
    }

    @Test
    fun hisOwnAnswerNeverWaits() {
        assertEquals(0L, Announcement.holdMs(Urgency.NOW, quietMs = 0L))
        assertEquals(0L, Announcement.holdMs(Urgency.NOW))
    }

    @Test
    fun aShortRoutineLineIsSaidWhole() {
        val short = Texts.s(R.string.notice_quests_ready, Counts.quests(1))
        assertTrue("the sample line is longer than the cap", short.length <= Announcement.ROUTINE_MAX_CHARS)
        assertEquals(short, Announcement.cap(short))
    }

    @Test
    fun aLongRoutineLineIsCappedAndSaysThereIsMore() {
        val long = "3 things happened: a quest is ready to claim, an automation ended at the Farm, " +
            "a chest appeared and the princess is waiting."
        assertTrue("the sample line is not long enough to test the cap", long.length > Announcement.ROUTINE_MAX_CHARS)
        val said = Announcement.cap(long)
        val more = Texts.s(R.string.line_more)
        println("MEASURE routine: ${long.length} characters becomes ${said.length}: $said")
        assertTrue("it is not shorter: $said", said.length < long.length)
        assertTrue("it does not say there is more: $said", said.endsWith(more))
        // what it says is the start of the real line, cut between words and closed with a full stop
        val body = said.removeSuffix(" " + more)
        assertTrue("the spoken line is not the start of the real one: $said", long.startsWith(body.trimEnd('.')))
        assertTrue("it is not a full stop: $body", body.endsWith("."))
        assertTrue("the cap is not the cap: ${said.length}", said.length <= Announcement.ROUTINE_MAX_CHARS + more.length + 1)
    }

    @Test
    fun aLineWithNoSentenceBreakIsCutBetweenWords() {
        val long = "An automation at the Farm ended and every slot there is idle until you start it again"
        val said = Announcement.cap(long)
        val body = said.removeSuffix(" " + Texts.s(R.string.line_more)).trimEnd('.')
        assertTrue("a word was cut in half: $body", long.startsWith(body))
        assertTrue("it does not end on a word boundary", long[body.length] == ' ')
    }

    @Test
    fun theAppHoldsRoutineLinesAndCapsWhatItSays() {
        val src = File("src/main/java/com/instinct/craftingkingdom/MainActivity.kt").readText()
        assertTrue("the hold still runs off the clock", src.contains("Announcement.holdMs(Urgency.LATER, System.currentTimeMillis() - lastTapAt)"))
        assertTrue("a routine line is not capped when it is spoken", src.contains("Announcement.cap(held)"))
        assertTrue("a tap is not recorded", src.contains("fun tapped()"))
        assertTrue("a NOW line does not drop the held one", src.contains("routine = null"))
    }

    // ---- S4: the estate reads as a short list at six goods ---------------------------------

    @Test
    fun oneShortGoodIsNamedOnItsOwn() {
        assertEquals(
            Texts.s(R.string.estate_short_one, Texts.s(R.string.estate_short_item, "800", "Regalia")),
            estateShortfallLine(listOf("Regalia" to 800L))
        )
    }

    @Test
    fun threeShortGoodsAreNamedInFull() {
        val short = listOf("Regalia" to 800L, "Sceptre" to 750L, "Crown" to 500L)
        val line = estateShortfallLine(short)
        assertEquals(
            Texts.s(
                R.string.estate_short_many,
                3,
                short.joinToString(Texts.s(R.string.list_separator)) {
                    Texts.s(R.string.estate_short_item, Engine.fmt(it.second), it.first)
                }
            ),
            line
        )
    }

    @Test
    fun sixShortGoodsAreAShortLineAndNotAParagraph() {
        val short = listOf(
            "Regalia" to 1_000L,
            "Sceptre" to 750L,
            "Crown" to 1_250L,
            "Tiara" to 2_500L,
            "Gown" to 2_500L,
            "Throne" to 625L
        )
        val line = estateShortfallLine(short)
        println("MEASURE estate: six short goods read as ${line.length} characters: $line")
        assertEquals(
            Texts.s(
                R.string.estate_short_more,
                6,
                short.take(3).joinToString(Texts.s(R.string.list_separator)) {
                    Texts.s(R.string.estate_short_item, Engine.fmt(it.second), it.first)
                },
                3
            ),
            line
        )
        assertTrue("it counts the goods", line.contains("6"))
        assertTrue("it does not name the first shortfall", line.contains("Regalia"))
        assertTrue("it is a paragraph: ${line.length}", line.length < 140)
        assertTrue("it does not count the goods it left out: $line", line.contains("3"))
    }

    @Test
    fun nothingShortSaysHeCanBuildItNow() {
        assertEquals(Texts.s(R.string.estate_can_build), estateShortfallLine(emptyList()))
    }

    @Test
    fun theEstateTakesItsCeilingFromTheDataAndNotFromALiteral() {
        val src = File("src/main/java/com/instinct/craftingkingdom/EstateScreen.kt").readText()
        assertTrue("the header does not read the level count", src.contains("Data.homesteadLevels.size"))
        assertFalse("the estate screen still has a literal twenty in it", Regex("\\b20\\b").containsMatchIn(src))
    }

    @Test
    fun theEstateStillSpeaksEveryGoodOnItsOwnRow() {
        val s = GameState()
        s.estateLevelsBuilt = 0
        s.estateLevel = 0
        val texts = estateRows(s, act = { }, navigate = { }).map { it.text }
        val needs = Engine.estateRequirements(s)!!.first
        for ((name, _) in needs) {
            assertTrue(
                "no row of its own for ${Data.displayOf(name)}: $texts",
                texts.any { it.startsWith(Data.productNamed(name)?.display ?: Data.displayOf(name)) }
            )
        }
    }
}
