package com.instinct.craftingkingdom

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.util.Locale

/**
 * Round six, the screens: the two house rules, the record lines, the map row that says why nothing
 * is producing, the idle line that names the ingredient, and the codex find row.
 *
 * Every row here is only worth anything if he can hear it, so each one is checked for its words as
 * well as its presence, and each one is checked to be absent where the engine says there is nothing
 * to say. The engine's own tests cover the logic; these cover the wiring into the rows he reaches.
 */
class RoundSixScreensTest {

    private val now = 1_000_000_000_000L

    /** Logs, the first good the Lumberyard makes */
    private val logs = 1

    @Before
    fun setUp() {
        // the codex and the statistics words live in strings_screens.xml as well, so the harness
        // reads both files the way the app does
        ScreensStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    @After
    fun tearDown() {
        // the Indonesian test swaps the resolver; put the shipped English words back
        ScreensStrings.install()
    }

    private fun lumberyard(): GameState {
        val s = GameState()
        s.gold = 10_000_000
        s.storageCap = 1_000
        Engine.openLocation(s, "Lumberyard")
        Engine.selectProduct(s, "Lumberyard", 0, logs)
        return s
    }

    private fun map(s: GameState, acted: MutableList<Msg> = mutableListOf()): List<Item> =
        mapRows(s, now, { acted.add(it) }, { })

    // ---- B1: the map says why nothing is producing ---------------------------------------------

    @Test
    fun theMapSaysWhyNothingIsProducingDirectlyUnderTheHeading() {
        val s = lumberyard()
        val items = map(s)
        val line = Blocked.line(s, now)
        assertNotNull("the engine had nothing to say about a stopped factory", line)
        assertEquals("the row is not directly under the heading", line, items[1].text)
        assertFalse("the row cannot be read out twice", items[1].isHeading)
        // and Options is still the first row he can act on
        assertEquals(Texts.s(R.string.nav_options), items[2].text)
    }

    @Test
    fun theMapRowSaysNothingWhileSomethingProduces() {
        val s = lumberyard()
        Engine.startProduction(s, "Lumberyard", 0, now)
        assertNull("the factory is running and the engine still had a reason", Blocked.line(s, now))
        val items = map(s)
        assertTrue(
            "a row about a stopped factory is on a map where one is running",
            items.none { it.text.startsWith(Texts.s(R.string.blocked_head, "").substringBefore(":")) }
        )
        assertEquals("the heading is not the first row any more", Texts.s(R.string.nav_options), items[1].text)
    }

    @Test
    fun theMapRowIsAbsentBeforeHeOwnsASite() {
        val s = GameState()
        s.gold = 1_000
        assertNull(Blocked.line(s, now))
        assertEquals(Texts.s(R.string.nav_options), map(s)[1].text)
    }

    @Test
    fun aFullStoreIsSaidAsTheReasonAndTheWayOut() {
        val s = lumberyard()
        s.storageCap = 1
        s.storage[logs] = 1
        val line = Blocked.line(s, now)
        assertEquals(Texts.s(R.string.blocked_store_full), line)
        assertTrue("the row does not say what to do: $line", line!!.contains("Sell something in the city"))
        assertEquals(line, map(s)[1].text)
    }

    // ---- B2: a stalled slot names the ingredient it is short of ---------------------------------

    @Test
    fun aStalledSlotNamesTheIngredientAndWhatHeHolds() {
        val s = GameState()
        s.gold = 10_000_000
        s.storageCap = 1_000
        Engine.openLocation(s, "Blacksmith")
        val p = Data.productsFor("Blacksmith").first { it.ingredients.isNotEmpty() }
        s.recipes.add(p.id)
        Engine.selectProduct(s, "Blacksmith", 0, p.id)
        val missing = Data.productNamed(p.ingredients.first().first)!!
        assertNull("the ingredient is already in the store", s.storage[missing.id])

        val items = locationRows(s, "Blacksmith", now, { }, { })
        val expected = SlotStatus.idleLine(s, p, 1)
        assertNotNull("the engine had no idle line for a slot short of ingredients", expected)
        val row = items.firstOrNull { it.text == expected }
        assertNotNull("the slot row does not say the ingredient", row)
        assertTrue("the row does not name the ingredient: ${row!!.text}", row.text.contains(missing.display))
        assertTrue("the row does not say how many he holds: ${row.text}", row.text.contains("you have 0"))
        assertFalse(
            "the row still says only that the ingredients are short",
            row.text == Texts.s(R.string.slot_idle_needs, 1, p.display)
        )
    }

    @Test
    fun aSlotWithEverythingItNeedsSaysNoReason() {
        val s = lumberyard()
        // Logs need nothing, so a slot set to them has no shortage to name
        val row = locationRows(s, "Lumberyard", now, { }, { }).firstOrNull { it.slotIndex == 0 }
        assertNotNull(row)
        assertFalse("the row names an ingredient for a good that needs none", row!!.text.contains("you have"))
        assertNull(SlotStatus.idleLine(s, Data.product(logs)!!, 1))
    }

    // ---- H1: keep the store clear ----------------------------------------------------------------

    @Test
    fun theCityHasTheStoreRuleAndItStartsOff() {
        val s = lumberyard()
        s.storage[logs] = 5
        val items = cityRows(s, { }, { }, { })
        val row = items.firstOrNull { it.text == Texts.s(R.string.keep_store_clear_off) }
        assertNotNull("the city has no row for the store rule", row)
        assertNotNull("the row cannot be pressed", row!!.action)
        assertFalse("the rule is on before he turned it on", s.keepStoreClear)
        // round eight: when the estate is waiting the same row carries the warning, so the row is
        // found by the words it still starts with rather than by the whole sentence
        val sellEverything = items.indexOfFirst {
            it.text.startsWith(Texts.s(R.string.sell_everything).substringBefore("%"))
        }
        assertTrue("the selling row is missing", sellEverything >= 0)
        assertTrue("the rule row is not under the selling rows", items.indexOf(row) > sellEverything)
    }

    @Test
    fun theStoreRuleSaysWhenItIsOnAndOff() {
        val s = lumberyard()
        s.storage[logs] = 5
        val acted = mutableListOf<Msg>()
        val items = cityRows(s, { acted.add(it) }, { }, { })
        items.first { it.text == Texts.s(R.string.keep_store_clear_off) }.action!!.invoke()
        assertTrue("the tap did not turn the rule on", s.keepStoreClear)
        assertEquals(1, acted.size)
        assertEquals(Texts.s(R.string.keep_store_clear_now_on), acted[0].text())

        val after = cityRows(s, { acted.add(it) }, { }, { })
        val on = after.firstOrNull { it.text == Texts.s(R.string.keep_store_clear_on) }
        assertNotNull("the row does not say the rule is on", on)
        on!!.action!!.invoke()
        assertFalse("the second tap did not turn it off", s.keepStoreClear)
        assertEquals(Texts.s(R.string.keep_store_clear_now_off), acted[1].text())
    }

    // ---- H2: restart automation by itself --------------------------------------------------------

    @Test
    fun theSiteHasTheAutomationRuleAndItStartsOff() {
        val s = lumberyard()
        val items = locationRows(s, "Lumberyard", now, { }, { })
        val row = items.firstOrNull { it.text == Texts.s(R.string.auto_restart_off) }
        assertNotNull("the site has no row for the automation rule", row)
        assertNotNull("the row cannot be pressed", row!!.action)
        assertFalse("the rule is on before he turned it on", s.autoRestart)
        // under the heading, and above the slots it would act on
        assertTrue(items.indexOf(row) < items.indexOfFirst { it.slotIndex == 0 })
    }

    @Test
    fun theAutomationRuleSaysWhenItIsOnAndOff() {
        val s = lumberyard()
        val acted = mutableListOf<Msg>()
        val items = locationRows(s, "Lumberyard", now, { acted.add(it) }, { })
        items.first { it.text == Texts.s(R.string.auto_restart_off) }.action!!.invoke()
        assertTrue("the tap did not turn the rule on", s.autoRestart)
        assertEquals(Texts.s(R.string.auto_restart_now_on), acted[0].text())

        val on = locationRows(s, "Lumberyard", now, { acted.add(it) }, { })
            .firstOrNull { it.text == Texts.s(R.string.auto_restart_on) }
        assertNotNull("the row does not say the rule is on", on)
        on!!.action!!.invoke()
        assertFalse("the second tap did not turn it off", s.autoRestart)
        assertEquals(Texts.s(R.string.auto_restart_now_off), acted[1].text())
    }

    // ---- G1: the three records on the statistics screen ------------------------------------------

    @Test
    fun theStatisticsScreenListsTheThreeRecordsInFullWords() {
        val s = GameState()
        s.bestHourGold = 2_000_000L
        s.bestSaleGold = 1_500L
        s.mostGoodsHeld = 40
        val texts = statisticsRows(s, 0L, 0L, { }).map { it.text }

        val hour = Texts.s(R.string.stats_best_hour, Engine.fmt(2_000_000L))
        assertTrue("the best hour is missing", texts.contains(hour))
        assertTrue("the best hour is not written in full words: $hour", hour.contains("million"))
        assertEquals(
            Texts.s(R.string.stats_best_sale, Engine.fmt(1_500L)),
            texts.first { it.startsWith(Texts.s(R.string.stats_best_sale, "").substringBefore(":") + ":") }
        )
        assertEquals(Texts.s(R.string.stats_most_held, "40"), texts.first { it.startsWith(Texts.s(R.string.stats_most_held, "").substringBefore(":")) })
    }

    @Test
    fun theStatisticsScreenSaysThereIsNoRecordBeforeOneIsKept() {
        // round seven: a record of nothing says so rather than claiming a best of zero
        val texts = statisticsRows(GameState(), 0L, 0L, { }).map { it.text }
        assertTrue(texts.contains(Texts.s(R.string.stats_best_hour_none)))
        assertTrue(texts.contains(Texts.s(R.string.stats_best_sale_none)))
        assertTrue(texts.contains(Texts.s(R.string.stats_most_held_none)))
    }

    // ---- F1: the codex finds a good by name ------------------------------------------------------

    private fun codex(
        s: GameState,
        query: String,
        picked: MutableList<String> = mutableListOf()
    ): List<Item> = codexRows(
        s,
        CodexNav(
            query = { query },
            setQuery = { },
            selectSection = { picked.add("section:" + it) },
            selectSite = { picked.add("site:" + it) }
        ),
        { }
    )

    @Test
    fun theCodexHasAFindRowAtTheTop() {
        val items = codex(GameState(), "")
        val row = items.firstOrNull { it.textInput != null }
        assertNotNull("the codex has no find row", row)
        assertEquals(Texts.s(R.string.codex_find_row), row!!.text)
        // directly under the heading, above the sections
        assertEquals(1, items.indexOf(row))
    }

    @Test
    fun typingPartOfANameFindsTheGoodWithItsSitePriceAndRate() {
        val s = GameState()
        s.gold = 1_000
        val items = codex(s, "lad")
        val ladder = Data.productNamed("Ladder")!!
        val row = items.firstOrNull { it.text.startsWith(ladder.display) }
        assertNotNull("no result for Ladder", row)
        assertTrue("the result does not name the site: ${row!!.text}", row.text.contains(Data.siteName(ladder.location)))
        assertTrue("the result does not name the price: ${row.text}", row.text.contains(Engine.fmt(s.salePrice(ladder))))
        assertTrue("the result does not say what it earns a minute: ${row.text}", row.text.contains("a minute"))
    }

    @Test
    fun pickingAResultOpensThatGoodsOwnLine() {
        val s = GameState()
        val picked = mutableListOf<String>()
        val ladder = Data.productNamed("Ladder")!!
        val items = codex(s, "lad", picked)
        val row = items.first { it.text.startsWith(ladder.display) }
        assertNotNull("the result cannot be picked", row.action)
        row.action!!.invoke()
        assertEquals(listOf("section:" + Codex.PRODUCTS, "site:" + ladder.location), picked)
    }

    @Test
    fun resultsSitAboveTheBrowseAndDoNotHideIt() {
        val s = GameState()
        val items = codex(s, "lad")
        val resultAt = items.indexOfFirst { it.text.startsWith(Data.productNamed("Ladder")!!.display) }
        val sectionAt = items.indexOfFirst { it.text == Texts.s(R.string.codex_section_showing, Codex.sectionName(Codex.PRODUCTS)) }
        assertTrue("the results are not above the browse (result $resultAt, sections $sectionAt: " + items.map { it.text } + ")", resultAt in 0 until sectionAt)
        assertTrue("the sections are gone", sectionAt > 0)
    }

    @Test
    fun anEmptySearchLeavesTheCodexAsItWas() {
        val items = codex(GameState(), "")
        assertTrue("a result row is on screen with nothing typed", items.none { it.text == Texts.s(R.string.codex_find_clear) })
        assertTrue("the browse is missing", items.any { it.text == Texts.s(R.string.codex_section_show, Codex.sectionName(Codex.SITES)) })
    }

    @Test
    fun aNameThatMatchesNothingSaysSo() {
        val items = codex(GameState(), "zzzz")
        assertTrue(
            "the codex does not say nothing matched",
            items.any { it.text == Texts.s(R.string.codex_find_none, "zzzz") }
        )
    }

    @Test
    fun theTranslatedNameFindsTheSameGood() {
        installIndonesian()
        val ladder = Data.productNamed("Ladder")!!
        val indonesian = Texts.s(R.string.product_Ladder)
        assertTrue("the translation is the same as the English name", indonesian != ladder.english)
        val items = codexRows(
            GameState(),
            CodexNav(query = { indonesian.lowercase(Locale.ROOT) }),
            { }
        )
        val row = items.firstOrNull { it.text.startsWith(indonesian) }
        assertNotNull("the Indonesian name found nothing", row)
        assertTrue("the result does not name the site", row!!.text.contains(Data.siteName(ladder.location)))
    }

    private fun installIndonesian() {
        val byName = ScreensStrings.indonesian()
        val ids = mutableMapOf<Int, String>()
        for (f in R.string::class.java.fields) {
            val v = byName[f.name] ?: continue
            ids[f.getInt(null)] = v
        }
        Texts.installResolver { id, args ->
            val raw = ids[id] ?: ""
            if (args.isEmpty()) raw else String.format(Locale.US, raw, *args)
        }
    }
}
