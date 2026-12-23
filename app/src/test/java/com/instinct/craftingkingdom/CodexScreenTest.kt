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
        // the heading, the sections, the find row, one row per site, and the way back
        assertEquals(1 + Codex.sections.size + 1 + Data.locations.size + 1, sites.size)
        for (loc in Codex.sites()) {
            val row = Texts.s(R.string.codex_site_row, Data.siteName(loc.name), Codex.productsAt(loc.name).size)
            assertTrue("${loc.name} has no row", sites.any { it.text == row })
        }
        // the header counts every good and every site
        val header = sites.first().text
        assertTrue("no good count: $header", header.contains(Data.products.size.toString()))
        assertTrue("no site count: $header", header.contains(Data.locations.size.toString()))

        val one = rows(Codex.PRODUCTS, "Lumberyard")
        // the goods are the rows that only say something: the sections and the way back act, and
        // the find row is the one other row that does nothing when pressed
        val findRow = Texts.s(R.string.codex_find_row)
        assertEquals(
            Data.productsFor("Lumberyard").size,
            one.count { it.action == null && !it.isHeading && it.text != findRow }
        )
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
    fun logsFeedTimberAndToolsAndThroughThemTheFishingRods() {
        val used = Codex.usedIn("Logs").map { it.name }
        assertTrue("Timber is missing: $used", used.contains("Timber"))
        assertTrue("Tools is missing: $used", used.contains("Tools"))
        // the fishing rod takes timber rather than logs, so it is one step further along the chain
        val throughTimber = Codex.usedIn("Timber").map { it.name }
        assertTrue("Fishing Rods is missing: $throughTimber", throughTimber.contains("FishingRod"))
        val line = Codex.productLine(GameState(), Data.productNamed("Logs")!!)
        assertTrue("the logs line says nothing about timber: $line", line.contains(Data.displayOf("Timber")))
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
        // every step of a chain is a real recipe, it starts at a raw good and ends at the good,
        // and it is as long as that good is deep
        for (p in Codex.finishedGoods()) {
            val spine = Codex.spine(p)
            assertEquals("${p.name} is not as deep as its chain", Codex.depth(p), spine.size)
            assertEquals("the chain does not end at ${p.name}", p.name, spine.last().name)
            assertTrue(
                "the chain does not start at a raw good: ${spine.first().name}",
                spine.first().ingredients.isEmpty()
            )
            for (i in 1 until spine.size) {
                assertTrue(
                    "${spine[i].name} does not use ${spine[i - 1].name}",
                    spine[i].ingredients.any { it.first == spine[i - 1].name }
                )
            }
        }

        // the ladder, end to end
        val ladder = Codex.chainLine(Data.productNamed("Ladder")!!)
        var at = -1
        for (name in listOf("Logs", "Timber", "Ladder").map { Data.displayOf(it) }) {
            val next = ladder.indexOf(name, at + 1)
            assertTrue("$name is out of order or missing: $ladder", next > at)
            at = next
        }

        // the branch the deepest run does not follow is still named, with what it is made of
        val cart = Codex.chainLine(Data.productNamed("Cart")!!)
        assertTrue("the other ingredients are missing: $cart", cart.contains(Data.displayOf("Ladder")))
        assertTrue("what the ladder is made of is missing: $cart", cart.contains(Data.displayOf("Timber")))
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
        assertEquals(40, Data.homesteadLevels.size)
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
