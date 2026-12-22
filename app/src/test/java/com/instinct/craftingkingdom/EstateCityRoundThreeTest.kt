package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Round three, the two screens that knew something and never said it.
 *
 * U4: the estate screen used to give him the needs in one row and the holdings in another, so he
 * paired two lists by ear and did the subtraction himself, and the gold route named a price with no
 * "you have" beside it. It now says the shortfall on a row of its own, answers the question above
 * them, and carries both numbers on the gold row.
 *
 * U9: the city's unit price folds the base price, the site's quest percentage, the princess's favour
 * and any Salesman boost into one number, so when it moved he could not tell which of them moved it
 * or whether a boost he had paid for was working. One row now names the parts that are moving it.
 */
class EstateCityRoundThreeTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    // ---- U4: the estate says what he is short of ------------------------------------------

    /** a state standing on level one, which asks for two goods */
    private fun estate(): GameState {
        val s = GameState()
        s.estateLevelsBuilt = 0
        s.estateLevel = 0
        s.storageCap = 10_000
        return s
    }

    private fun rows(s: GameState): List<Item> = estateRows(s, act = { }, navigate = { })

    private fun requirement(s: GameState) = Engine.estateRequirements(s)!!

    private fun fill(s: GameState, index: Int, howMany: Int) {
        val (name, _) = requirement(s).first[index]
        s.storage[Data.productNamed(name)!!.id] = howMany
    }

    @Test
    fun oneGoodShortAndOneMetSaysWhichIsWhich() {
        val s = estate()
        val (needs, cost) = requirement(s)
        assertEquals("this test wants a level asking for two goods", 2, needs.size)
        s.gold = cost * 2
        fill(s, 0, needs[0].second)
        fill(s, 1, needs[1].second / 2)
        val texts = rows(s).map { it.text }
        val shortName = Data.productNamed(needs[1].first)!!.display
        val metName = Data.productNamed(needs[0].first)!!.display
        val missing = needs[1].second - needs[1].second / 2

        assertTrue(
            "no summary row: $texts",
            texts.contains(
                Texts.s(
                    R.string.estate_short_one,
                    Texts.s(R.string.estate_short_item, Engine.fmt(missing.toLong()), shortName)
                )
            )
        )
        assertTrue(
            "the met good does not say it is met: $texts",
            texts.contains(
                Texts.s(
                    R.string.estate_good_enough,
                    metName,
                    Engine.fmt(needs[0].second.toLong()),
                    Engine.fmt(needs[0].second.toLong())
                )
            )
        )
        assertTrue(
            "the short good does not say how short: $texts",
            texts.contains(
                Texts.s(
                    R.string.estate_good_short,
                    shortName,
                    Engine.fmt(needs[1].second.toLong()),
                    Engine.fmt((needs[1].second / 2).toLong()),
                    Engine.fmt(missing.toLong())
                )
            )
        )
        // enough gold, so the gold row says so rather than asking for more
        assertTrue(
            "the gold row does not carry his purse: $texts",
            texts.contains(Texts.s(R.string.estate_build_gold_enough, Engine.fmt(cost), Engine.fmt(cost * 2)))
        )
    }

    @Test
    fun nothingShortSaysHeCanBuildItNow() {
        val s = estate()
        val (needs, cost) = requirement(s)
        s.gold = cost
        for (i in needs.indices) fill(s, i, needs[i].second)
        val texts = rows(s).map { it.text }
        assertTrue("it does not say he can build: $texts", texts.contains(Texts.s(R.string.estate_can_build)))
        assertFalse(
            "a shortfall row is still there: $texts",
            texts.any { it.contains(Texts.s(R.string.estate_short_item, "", "").trim()) }
        )
    }

    @Test
    fun shortGoldWithEveryGoodMetSaysWhatIsMissingInGold() {
        val s = estate()
        val (needs, cost) = requirement(s)
        for (i in needs.indices) fill(s, i, needs[i].second)
        s.gold = cost / 4
        val texts = rows(s).map { it.text }
        // the goods are all there, so the answer to "can I build this" is yes
        assertTrue("it does not say he can build with the goods: $texts", texts.contains(Texts.s(R.string.estate_can_build)))
        assertTrue(
            "the gold row does not say how short he is: $texts",
            texts.contains(
                Texts.s(
                    R.string.estate_build_gold_short,
                    Engine.fmt(cost),
                    Engine.fmt(cost / 4),
                    Engine.fmt(cost - cost / 4)
                )
            )
        )
    }

    @Test
    fun shortOfBothGoodsAndGoldSaysBoth() {
        val s = estate()
        val (needs, cost) = requirement(s)
        s.gold = 0
        val texts = rows(s).map { it.text }
        assertTrue(
            "the summary does not name the shortfall: $texts",
            texts.contains(
                Texts.s(
                    R.string.estate_short_many,
                    2,
                    needs.joinToString(Texts.s(R.string.list_separator)) {
                        Texts.s(
                            R.string.estate_short_item,
                            Engine.fmt(it.second.toLong()),
                            Data.productNamed(it.first)!!.display
                        )
                    }
                )
            )
        )
        assertTrue(
            "the gold row does not say the whole price is missing: $texts",
            texts.contains(Texts.s(R.string.estate_build_gold_short, Engine.fmt(cost), "0", Engine.fmt(cost)))
        )
    }

    @Test
    fun everyRowSaysItsSentenceExactlyOnce() {
        val s = estate()
        val (needs, cost) = requirement(s)
        s.gold = cost / 2
        fill(s, 0, needs[0].second)
        fill(s, 1, needs[1].second / 3)
        val texts = rows(s).map { it.text }
        assertEquals("a row is spoken twice: $texts", texts.size, texts.toSet().size)
        // and the needs and have rows still name the same goods, which the estate screen has always
        // promised and EstateRowsTest pins
        val needRow = texts.first { it.startsWith(Texts.s(R.string.estate_needs).substringBefore("%")) }
        val haveRow = texts.first { it.startsWith(Texts.s(R.string.estate_have).substringBefore("%")) }
        for ((name, _) in needs) {
            assertTrue(needRow.contains(Data.displayOf(name)))
            assertTrue(haveRow.contains(Data.displayOf(name)))
        }
    }

    // ---- U9: the city says why a price is what it is --------------------------------------

    /** a store holding one good, and nothing boosting it */
    private fun city(): GameState {
        val s = GameState()
        s.gold = 0
        s.storageCap = 10_000
        s.storage[1] = 40    // Logs, the cheapest thing he can hold
        return s
    }

    private fun bestSale(s: GameState): String? = bestSaleLine(s)

    /** a claimed SalesPrice quest that reaches this site, or every site */
    private fun salesQuest(location: String) = Data.quests.first {
        it.rewardType == "SalesPrice" && (it.affectedLocation == location || it.affectedLocation == "None")
    }

    @Test
    fun withNothingBoostingItTheRowSaysOnlyTheTwoPrices() {
        val s = city()
        val logs = Data.product(1)!!
        val line = bestSale(s)
        assertNotNull("there is no best-sale row", line)
        assertEquals(
            Texts.s(R.string.city_best_sale, logs.display, Engine.fmt(logs.sale), Engine.fmt(s.salePrice(logs))),
            line
        )
        assertFalse("it explains a rise that has not happened: $line", line!!.contains("percent"))
    }

    @Test
    fun theQuestsAtTheSiteAreNamedWithTheirPercentage() {
        val s = city()
        val logs = Data.product(1)!!
        val quest = salesQuest(logs.location)
        s.claims.add(quest.id)
        s.invalidateSums()
        val pct = s.salesPct(logs.location)
        assertTrue("the claim did not raise the site's prices", pct > 0)
        val line = bestSale(s)!!
        assertTrue(
            "the quest percentage is not named: $line",
            line.contains(Texts.s(R.string.city_why_quests, pct, Data.siteName(logs.location)))
        )
        assertFalse("it names a boost that is not running: $line", line.contains("boosts"))
    }

    @Test
    fun allThreePartsAreNamedWhenAllThreeAreMovingIt() {
        val s = city()
        val logs = Data.product(1)!!
        val quest = salesQuest(logs.location)
        s.claims.add(quest.id)
        s.princessFavour = 30
        val salesman = Data.boosts.first { it.rewardType == "SalesPrice" && it.affectedLocation == "None" }
        s.boostSlots[0].boostId = salesman.id
        s.boostSlots[0].expiresAt = System.currentTimeMillis() + 600_000L
        s.invalidateSums()
        val line = bestSale(s)!!
        assertTrue("no quest part: $line", line.contains(Texts.s(R.string.city_why_quests, s.salesPct(logs.location) - salesman.value, Data.siteName(logs.location))))
        assertTrue("no princess part: $line", line.contains(Texts.s(R.string.city_why_princess, 30)))
        assertTrue("no boost part: $line", line.contains(Texts.s(R.string.city_why_boosts, salesman.value)))
        // and the price it quotes is the one the goods below will pay
        assertTrue("the price is not the one on the row: $line", line.contains(Engine.fmt(s.salePrice(logs))))
    }

    @Test
    fun theRowNamesTheBestStackHeHoldsAndNothingElse() {
        val s = city()
        s.storage[24] = 3    // a Jeweler good, worth far more than logs
        val best = stockedGoods(s).mapNotNull { (id, _) -> Data.product(id) }
            .maxByOrNull { s.salePrice(it) }!!
        val line = bestSale(s)!!
        assertTrue("it does not name the best good: $line", line.startsWith(Texts.s(R.string.city_best_sale).substringBefore("%") + best.display))
        for (id in listOf(1, 5, 13)) {
            val p = Data.product(id) ?: continue
            if (id == best.id) continue
            assertFalse("it names a good he does not hold, or one worth less: $line", line.contains(p.display))
        }
    }

    @Test
    fun anEmptyStoreHasNoBestSaleRow() {
        val s = city()
        s.storage.clear()
        assertEquals(null, bestSale(s))
        val texts = cityRows(s, act = { }, navigate = { }, setAmount = { }).map { it.text }
        assertTrue("it quotes a sale with nothing to sell", texts.none { it.startsWith(Texts.s(R.string.city_best_sale).substringBefore("%")) })
    }

    @Test
    fun theRowFollowsEverySellingActionAndSitsAboveTheGoods() {
        // selling is what he opens the city for, so every selling action keeps the top of the screen
        // and the explanation follows all of them, including the estate one when it is there
        val s = city()
        val texts = cityRows(s, act = { }, navigate = { }, setAmount = { }).map { it.text }
        val sellAllAt = texts.indexOfFirst { it.startsWith(Texts.s(R.string.sell_everything).substringBefore("%")) }
        val amountAt = texts.indexOf(Texts.s(R.string.sell_an_amount))
        val estateAt = texts.indexOfFirst { it.startsWith(Texts.s(R.string.sell_all_but_estate).substringBefore("%")) }
        val bestAt = texts.indexOfFirst { it.startsWith(Texts.s(R.string.city_best_sale).substringBefore("%")) }
        val goodsAt = texts.indexOfFirst { it.startsWith(Data.product(1)!!.display) }
        assertEquals("sell everything is not the third row he reaches", 3, sellAllAt)
        assertEquals("sell an amount does not follow it", sellAllAt + 1, amountAt)
        assertTrue("the estate is not waiting, so this case is not the one being tested", estateAt >= 0)
        assertEquals("the estate row does not follow sell an amount", amountAt + 1, estateAt)
        assertEquals("the best sale row is not after every selling action", estateAt + 1, bestAt)
        assertTrue("the explanation is below the goods it explains", bestAt < goodsAt)
    }

    @Test
    fun withTheEstateWaitingForNothingItFollowsSellAnAmount() {
        val s = city()
        s.estateLevelsBuilt = Data.homesteadLevels.size
        s.estateLevel = s.estateLevelsBuilt
        val texts = cityRows(s, act = { }, navigate = { }, setAmount = { }).map { it.text }
        val amountAt = texts.indexOf(Texts.s(R.string.sell_an_amount))
        val bestAt = texts.indexOfFirst { it.startsWith(Texts.s(R.string.city_best_sale).substringBefore("%")) }
        assertEquals("the best sale row does not follow the selling actions", amountAt + 1, bestAt)
    }
}
