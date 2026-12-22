package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The three daily loops stop being pocket change.
 *
 * The princess gift was a hundred times the gift count, a chest two hundred to a thousand times the
 * round, and a reroll fifty times his progress. All three are prices for the first hour: by the tenth
 * the factory earns millions and the loops are noise. Each now takes the larger of its own old price
 * and a share of what the factory earns, so nothing is ever lowered for a round already in play.
 */
class DailyLoopsScaleTest {

    private val now = 1_000_000_000_000L

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    /** nothing bought: the game before the first sale */
    private fun fresh(): GameState = GameState()

    /** the Lumberyard and the Farm, a handful of slots between them */
    private fun small(): GameState {
        val s = GameState()
        s.gold = 10_000_000L
        Engine.openLocation(s, "Lumberyard")
        Engine.openLocation(s, "Farm")
        repeat(2) { Engine.buySlot(s, "Lumberyard") }
        return s
    }

    /** every site, every slot the price tables name, every recipe: the top of the game */
    private fun maxed(): GameState {
        val s = GameState()
        s.gold = 1_000_000_000_000L
        for (loc in Data.locations) {
            val st = s.loc(loc.name)
            st.owned = true
            repeat(Tuning.FACTORY_SLOTS) { st.slots.add(Slot()) }
        }
        for (p in Data.products.filter { it.needsRecipe }) s.recipes.add(p.id)
        return s
    }

    /** every site, every slot, every recipe and every quest claimed: the deepest save there is */
    private fun deep(): GameState {
        val s = maxed()
        s.claims.addAll(Data.quests.map { it.id })
        s.princessStamp = 300
        return s
    }

    /** the old gift: a hundred gold a gift, and the count moves after it is paid */
    private fun oldGift(s: GameState): Long = Tuning.PRINCESS_GIFT_BASE * (s.princessStamp + 1)

    /** the old reroll: fifty gold times his progress */
    private fun oldReroll(s: GameState): Long {
        val progress = 1 + s.locations.values.count { it.owned } + (s.recipes.size / 8)
        return Tuning.REROLL_BASE_COST * progress * (1 + s.ascensions)
    }

    /** the old chest: two hundred to a thousand times the round */
    private fun oldChestFloor(s: GameState): Long = 200L * (1 + s.ascensions)

    @Test
    fun noLoopEverFallsBelowItsOldPrice() {
        val states = listOf(fresh(), small(), maxed(), deep())
        for (s in states) {
            assertTrue(
                "the gift fell from ${oldGift(s)} to ${Engine.princessGift(s)}",
                Engine.princessGift(s) >= oldGift(s)
            )
            assertTrue(
                "the reroll fell from ${oldReroll(s)} to ${s.rerollCost()}",
                s.rerollCost() >= oldReroll(s)
            )
            Engine.tickChest(s, now)
            assertTrue(
                "the chest fell below its old floor of ${oldChestFloor(s)}",
                s.chestGold >= oldChestFloor(s)
            )
            assertTrue("the chest is worth nothing", Engine.chestValue(s) > 0L)
        }
    }

    @Test
    fun aFactoryThatEarnsNothingKeepsTheOldPrices() {
        // the first hour has to read exactly as it did: no income, so the designed numbers stand
        val s = fresh()
        assertEquals(0L, s.incomePerHour())
        assertEquals(100L, Engine.princessGift(s))
        assertEquals(50L, s.rerollCost())
        Engine.tickChest(s, now)
        assertTrue("the first chest left its old range: ${s.chestGold}", s.chestGold in 200L..999L)
    }

    @Test
    fun theGiftIsAnHourOfWhatTheFactoryEarns() {
        val s = maxed()
        assertTrue("a full factory earns nothing", s.incomePerHour() > 1_000_000L)
        assertEquals(
            "the gift is not an hour of income",
            s.incomePerHour(),
            Engine.princessGift(s)
        )
    }

    @Test
    fun theChestIsHalfAMinuteOfWhatTheFactoryEarns() {
        val s = maxed()
        Engine.tickChest(s, now)
        assertEquals(
            "the chest is not half a minute of income",
            s.incomeShare(Tuning.CHEST_INCOME_SECONDS),
            s.chestGold
        )
    }

    @Test
    fun theRerollIsAFifthOfAMinuteOfWhatTheFactoryEarns() {
        val s = maxed()
        assertEquals(
            "the reroll is not a fifth of a minute of income",
            s.incomeShare(Tuning.REROLL_INCOME_SECONDS),
            s.rerollCost()
        )
    }

    @Test
    fun theLoopsFollowTheFactoryUp() {
        val small = small()
        val big = maxed()
        assertTrue("a full factory does not earn more than two sites", big.incomePerHour() > small.incomePerHour())
        assertTrue("the gift did not grow with the factory", Engine.princessGift(big) > Engine.princessGift(small))
        assertTrue("the reroll did not grow with the factory", big.rerollCost() >= small.rerollCost())
        assertTrue("the gift stopped being a day's reason to open the game", Engine.princessGift(big) > 1_000_000L)
    }

    @Test
    fun aDeepSaveSeesMillionsInTheGiftAndNotThousands() {
        // the round the loops were priced for: by the tenth hour the factory earns millions an
        // hour and a gift of thirty thousand gold is not a reason to open the game
        val s = deep()
        assertEquals("the gift is not an hour of income", s.incomePerHour(), Engine.princessGift(s))
        assertTrue("the deep save still sees a pocket-change gift", Engine.princessGift(s) > 1_000_000L)
        assertTrue("the deep save still sees a pocket-change reroll", s.rerollCost() > 10_000L)
    }

    @Test
    fun incomeCountsTheSlotsHeHasBoughtAndNotAFullFactory() {
        // the same sites, one slot each against a full factory: the rate has to follow what he owns
        val few = GameState()
        few.gold = 10_000_000_000L
        for (loc in Data.locations) {
            few.loc(loc.name).owned = true
            few.loc(loc.name).slots.add(Slot())
        }
        for (p in Data.products.filter { it.needsRecipe }) few.recipes.add(p.id)
        val many = maxed()
        assertTrue("one slot a site earns nothing", few.incomePerHour() > 0L)
        assertTrue(
            "the income did not follow the slots: ${few.incomePerHour()} against ${many.incomePerHour()}",
            few.incomePerHour() < many.incomePerHour()
        )
    }

    @Test
    fun theIncomeNeedsTheWholeChainBeforeItCounts() {
        // the Lumberyard alone can make Logs; it cannot make a Reliquary, so the deep goods do not
        // lift the daily loops before the sites that feed them are bought
        val s = GameState()
        s.gold = 1_000_000L
        Engine.openLocation(s, "Lumberyard")
        assertTrue("a Lumberyard earns nothing at all", s.incomePerHour() > 0L)
        val onlyLogs = s.incomePerHour()
        s.recipes.add(Data.productNamed("Reliquary")!!.id)
        assertEquals("an unmakeable good lifted the income", onlyLogs, s.incomePerHour())
    }
}
