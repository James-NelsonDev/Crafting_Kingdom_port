package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The codex: every good, site, boost and estate level readable one at a time, the reverse edge the
 * game never showed anywhere, and a chain read from the raw goods up.
 */
class CodexScreenTest {

    @Before
    fun setUp() {
        ScreensStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun rows(section: String = Codex.PRODUCTS, site: String = ""): List<Item> =
        codexRows(GameState(), CodexNav(section = section, site = site)) {}

    @Test
    fun everySectionBuildsRowsAndHeadsUpTheScreen() {
        for (section in Codex.sections) {
            val items = rows(section)
            assertTrue("$section says nothing", items.size > 6)
            assertTrue("$section has no heading", items.first().isHeading)
            assertTrue(
                "$section has no way back",
                items.any { it.text == Texts.s(R.string.back_to_map) }
            )
        }
    }

    @Test
    fun theProductsAreOneSiteAtATime() {
        val sites = rows(Codex.PRODUCTS)
        val siteRows = sites.count { it.action != null }
        assertEquals(Data.locations.size, siteRows)
        // the header counts every good and every site
        val header = sites.first().text
        assertTrue("no good count: $header", header.contains(Data.products.size.toString()))
        assertTrue("no site count: $header", header.contains(Data.locations.size.toString()))

        val one = rows(Codex.PRODUCTS, "Lumberyard")
        // the goods are the rows that only say something: the sections and the way back act
        assertEquals(Data.productsFor("Lumberyard").size, one.count { it.action == null && !it.isHeading })
        // and it goes back to the list of sites, not all the way to the map
        assertTrue(one.any { it.text == Texts.s(R.string.back) })
        assertFalse(one.any { it.text == Texts.s(R.string.back_to_map) })
    }

    @Test
    fun everyGoodSaysWhatUsesIt() {
        val s = GameState()
        for (p in Data.products) {
            val used = Codex.usedIn(p.name)
            val line = Codex.productLine(s, p)
            if (used.isEmpty()) {
                assertTrue("${p.name} hides that nothing uses it: $line", line.contains(Texts.s(R.string.codex_nothing_uses)))
            } else {
                for (user in used) {
                    assertTrue("${p.name} does not say it is used in ${user.name}: $line", line.contains(user.display))
                }
            }
        }
    }

    @Test
    fun logsAreUsedInTimberToolsAndFishingRods() {
        val used = Codex.usedIn("Logs").map { it.name }
        assertTrue("Timber is missing: $used", used.contains("Timber"))
        assertTrue("Tools is missing: $used", used.contains("Tools"))
        assertTrue("Fishing Rods is missing: $used", used.contains("FishingRod"))
    }

    @Test
    fun theReverseEdgeIsExactlyTheRecipes() {
        for (p in Data.products) {
            val fromData = Data.products.filter { it.ingredients.any { i -> i.first == p.name } }.map { it.name }
            assertEquals("${p.name} disagrees with the recipes", fromData, Codex.usedIn(p.name).map { it.name })
        }
    }

    @Test
    fun aChainReadsFromTheRawGoodUp() {
        val cart = Data.productNamed("Cart")!!
        val line = Codex.chainLine(cart)
        val order = listOf("Logs", "Timber", "Ladder", "Cart").map { Data.displayOf(it) }
        var at = -1
        for (name in order) {
            val next = line.indexOf(name, at + 1)
            assertTrue("$name is out of order or missing: $line", next > at)
            at = next
        }
        assertTrue("the other ingredients are missing: $line", line.contains(Data.displayOf("Barrel")))
    }

    @Test
    fun theChainsAreTheGoodsNothingConsumes() {
        val finished = Codex.finishedGoods()
        assertTrue("no chains at all", finished.size > 10)
        for (p in finished) {
            assertTrue("${p.name} is used by something", Codex.usedIn(p.name).isEmpty())
            assertTrue("${p.name} has no ingredients", p.ingredients.isNotEmpty())
        }
        // the deepest chain in the game comes first, so it is the first thing he hears
        assertEquals(9, Codex.depth(finished.first()))
    }

    @Test
    fun everySiteSaysWhatItMakesAndWhatItCosts() {
        val s = GameState()
        for (loc in Codex.sites()) {
            val line = Codex.siteLine(s, loc)
            assertTrue("${loc.name} says nothing about its goods", line.contains(Data.displayOf(Codex.productsAt(loc.name).first().name)))
            assertTrue("${loc.name} says nothing about a price", line.contains("gold"))
        }
        // opening it, and then owning it, say different things
        val opened = Codex.siteLine(s, Data.location("Lumberyard")!!)
        s.loc("Lumberyard").owned = true
        val owned = Codex.siteLine(s, Data.location("Lumberyard")!!)
        assertTrue("an owned site still talks about opening: $owned", owned != opened)
        assertTrue("an owned site says nothing about automation: $owned", owned.contains("automation"))
    }

    @Test
    fun everyBoostSaysWhatItDoesAndWhatHoldsItShut() {
        val s = GameState()
        for (b in Data.boosts) {
            val line = Codex.boostLine(s, b)
            assertFalse("boost ${b.id} says nothing", line.isBlank())
            assertTrue("boost ${b.id} does not say its price: $line", line.contains("gold"))
            val open = Texts.s(
                R.string.codex_boost_line,
                boostName(b.id),
                boostEffectText(s, b),
                Engine.fmt(Engine.boostCost(s)),
                Engine.boostDurationMinutes(s)
            )
            if (Engine.boostUnlocked(s, b)) {
                assertEquals("boost ${b.id} does not read like an open boost", open, line)
            } else {
                assertNotEquals("boost ${b.id} does not say what holds it shut", open, line)
            }
        }
    }

    @Test
    fun everyEstateLevelSaysWhatItWantsAndWhatItGives() {
        val s = GameState()
        for (level in Data.homesteadLevels) {
            val line = Codex.estateLine(s, level)
            assertTrue("level ${level.level} says nothing", line.contains(level.level.toString()))
            assertTrue("level ${level.level} does not say what it gives: $line", line.contains(Codex.storagePerLevel.toString()))
        }
        assertEquals(20, Data.homesteadLevels.size)
    }

    @Test
    fun noLineLeaksAnInternalId() {
        val s = GameState()
        val lines = mutableListOf<String>()
        for (section in Codex.sections) lines.addAll(rows(section).map { it.text })
        lines.addAll(Codex.productsAt("Lumberyard").map { Codex.productLine(s, it) })
        lines.addAll(Data.boosts.map { Codex.boostLine(s, it) })
        lines.addAll(Data.homesteadLevels.map { Codex.estateLine(s, it) })
        lines.addAll(Codex.finishedGoods().map { Codex.chainLine(it) })
        for (line in lines) {
            val leak = Regex("[a-z][A-Z]").find(line)
            assertTrue("an id reached the screen: $line", leak == null)
            assertFalse("a placeholder was left in: $line", line.contains("%1$"))
        }
    }
}
