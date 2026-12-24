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
 * Round five, the screens: the row that takes a sale back, and the rows that ask twice.
 *
 * Both of these are only worth anything if he can hear them. A guard that silently refuses is the
 * same defect as a disabled row that swallows the press: the row he is on has to say what it costs,
 * what he will have left and that a second tap is what buys it, and the undo has to name the sale it
 * will take back rather than saying "undo".
 */
class RoundFiveScreensTest {

    /** Logs, the first good the Lumberyard makes */
    private val logs = 1

    /** Grain, the Farm's first good */
    private val grain = 5

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun store(vararg goods: Pair<Int, Int>): GameState {
        val s = GameState()
        s.gold = 0L
        s.storageCap = 10_000
        for ((id, have) in goods) s.storage[id] = have
        return s
    }

    private fun city(
        s: GameState,
        acted: MutableList<Msg> = mutableListOf(),
        extendArmed: Boolean = false,
        extended: MutableList<Long> = mutableListOf()
    ): List<Item> = cityRows(
        s = s,
        act = { acted.add(it) },
        navigate = { },
        setAmount = { },
        extendArmed = extendArmed,
        extendTap = { price -> extended.add(price) }
    )

    private fun undoRow(items: List<Item>): Item? =
        items.firstOrNull { it.text.startsWith("Undo the sale") }

    // ---- V1: the row that takes the sale back --------------------------------------------------

    @Test
    fun theCityOffersTheSaleBackInWords() {
        val s = store(logs to 100)
        Engine.sell(s, logs, 100)
        val gold = s.lastSale!!.gold
        val row = undoRow(city(s))
        assertNotNull("the city offered nothing to take back", row)
        assertEquals(
            Texts.s(R.string.undo_sale_one, 100, Data.product(logs)!!.display, Engine.fmt(gold)),
            row!!.text
        )
        assertTrue("the row does not name the good: ${row.text}", row.text.contains(Data.product(logs)!!.display))
        assertTrue("the row does not name the money: ${row.text}", row.text.contains(Engine.fmt(gold)))
        assertNotNull("the row cannot be pressed", row.action)
    }

    @Test
    fun theRowSitsUnderTheSellingRowsAndAboveWhatHeSpendsOn() {
        val s = store(logs to 100, grain to 40)
        Engine.sell(s, logs, 100)
        val items = city(s)
        val undoAt = items.indexOfFirst { it.text.startsWith("Undo the sale") }
        val sellAllAt = items.indexOfFirst { it.text.startsWith(Texts.s(R.string.sell_everything).substringBefore("%")) }
        val amountAt = items.indexOfFirst { it.text == Texts.s(R.string.sell_an_amount) }
        val extendAt = items.indexOfFirst { it.text.startsWith(Texts.s(R.string.extend_storage).substringBefore("%")) }
        assertTrue("the undo row is missing", undoAt >= 0)
        assertTrue("the undo row is not under the selling rows", undoAt > sellAllAt)
        assertTrue("the undo row is not under the selling rows", undoAt > amountAt)
        assertTrue("the undo row is not above the storage row", undoAt < extendAt)
    }

    @Test
    fun pressingItPutsTheGoodsBackAndSaysSo() {
        val s = store(logs to 100)
        Engine.sell(s, logs, 100)
        val gold = s.lastSale!!.gold
        val acted = mutableListOf<Msg>()
        undoRow(city(s, acted))!!.action!!.invoke()
        assertEquals("the goods did not come back", 100, s.storage[logs])
        assertEquals("the gold did not go back", 0L, s.gold)
        assertEquals(1, acted.size)
        assertEquals(Texts.s(R.string.undo_done_one, 100, Data.product(logs)!!.display, Engine.fmt(gold)), acted[0].text())
    }

    @Test
    fun theRowIsThereEvenWhenSellingEverythingEmptiedTheStore() {
        // the sale he most wants back is the one that emptied the store, and that is exactly when
        // the list of goods has nothing left in it
        val s = store(logs to 100, grain to 40)
        Engine.sellAll(s)
        val items = city(s)
        assertEquals("the store is not empty", 0, s.storageUsed())
        val row = undoRow(items)
        assertNotNull("selling everything left nothing to take back", row)
        assertEquals(
            Texts.s(R.string.undo_sale_many, 2, Engine.fmt(s.lastSale!!.gold)),
            row!!.text
        )
        assertTrue("the empty store line is missing", items.any { it.text == Texts.s(R.string.storage_empty) })
    }

    @Test
    fun noSaleMeansNoRow() {
        val s = store(logs to 100)
        assertNull(undoRow(city(s)))
    }

    @Test
    fun theRowGoesWhenSomethingElseMovesTheMoney() {
        val s = store(logs to 100)
        s.gold = 10_000L
        Engine.sell(s, logs, 100)
        Engine.clearLastSaleUnless(s, Engine.extendStorage(s).keepsLastSale)
        assertNull("the city still offered a sale that is out of reach", undoRow(city(s)))
    }

    // ---- V2: the rows that ask twice -----------------------------------------------------------

    @Test
    fun anArmedStorageRowAsksThePriceAndSaysWhatIsLeft() {
        val s = store()
        s.gold = 20_000L
        val price = s.storageExtensionPrice()
        val row = city(s, extendArmed = true)
            .first { it.text == bigSpendAskLine(Texts.s(R.string.big_spend_storage), price, s.gold) }
        assertTrue("the row does not say what is left: ${row.text}", row.text.contains(Engine.fmt(s.gold - price)))
        assertTrue("the row does not ask for the second tap: ${row.text}", row.text.contains("Double tap to confirm"))
        assertNotNull(row.action)
    }

    @Test
    fun theStorageRowGoesThroughTheGuardWithItsPrice() {
        val s = store()
        s.gold = 20_000L
        val extended = mutableListOf<Long>()
        val row = city(s, extended = extended)
            .first { it.text.startsWith(Texts.s(R.string.extend_storage).substringBefore("%")) }
        row.action!!.invoke()
        assertEquals("the row did not go through the guard", listOf(s.storageExtensionPrice()), extended)
        assertEquals("the row spent the gold itself", 20_000L, s.gold)
    }

    @Test
    fun theUnarmedStorageRowStillSaysThePlainPrice() {
        val s = store()
        s.gold = 1_200L
        val row = city(s).first { it.text.startsWith(Texts.s(R.string.extend_storage).substringBefore("%")) }
        assertEquals(Texts.s(R.string.extend_storage, s.storageExtensionSize(), Engine.fmt(s.storageExtensionPrice())), row.text)
    }

    @Test
    fun anArmedBoostRowAsksThePriceAndSaysWhatIsLeft() {
        val s = store()
        s.gold = 20_000L
        val b = Data.boosts.first { Engine.boostUnlocked(s, it) }
        val key = boostSpendKey(b.id)
        val price = Engine.boostCost(s)
        val items = boostRows(
            s, 1_000L, act = { }, navigate = { },
            spendArmed = key,
            spendTap = { _, _, _, _ -> }
        )
        val row = items.firstOrNull {
            it.text == bigSpendAskLine(Texts.s(R.string.big_spend_boost, boostName(b.id)), price, s.gold)
        }
        assertNotNull("the armed boost row is not saying the price", row)
        assertTrue("it does not name the boost: ${row!!.text}", row.text.contains(boostName(b.id)))
        assertTrue("it does not say what is left: ${row.text}", row.text.contains(Engine.fmt(s.gold - price)))
    }

    @Test
    fun theBoostRowGoesThroughTheGuardWithItsOwnKeyAndThenBuys() {
        val s = store()
        s.gold = 20_000L
        val b = Data.boosts.first { Engine.boostUnlocked(s, it) }
        val seen = mutableListOf<Triple<String, Long, String>>()
        val items = boostRows(
            s, 1_000L, act = { }, navigate = { },
            spendTap = { key, price, what, spend ->
                seen.add(Triple(key, price, what))
                spend()
            }
        )
        items.first { it.text == Codex.boostLine(s, b) }.action!!.invoke()
        assertEquals(1, seen.size)
        assertEquals(boostSpendKey(b.id), seen[0].first)
        assertEquals(Engine.boostCost(s), seen[0].second)
        assertTrue("the row did not name the boost it is buying", seen[0].third.contains(boostName(b.id)))
        assertTrue("the boost did not start", s.boostSlots.any { it.active && it.boostId == b.id })
    }

    @Test
    fun aBoostRowWithNoFreeSlotNeverAsksForASecondTap() {
        // there is nothing to buy, so there is nothing to confirm
        val s = store()
        s.gold = 20_000L
        for (slot in s.boostSlots) {
            slot.boostId = "Salesman"
            slot.startedAt = 1_000L
            slot.expiresAt = 9_999_999L
        }
        val seen = mutableListOf<String>()
        val acted = mutableListOf<Msg>()
        val items = boostRows(
            s, 1_000L, act = { acted.add(it) }, navigate = { },
            spendTap = { key, _, _, _ -> seen.add(key) }
        )
        val b = Data.boosts.first { Engine.boostUnlocked(s, it) }
        items.first { it.text == Codex.boostLine(s, b) }.action!!.invoke()
        assertTrue("a row with nowhere to put a boost armed the guard", seen.isEmpty())
        // round nine: the refusal now says when the first slot frees, and this fixture's expiries
        // are long past, so it is the plain refusal that comes back
        assertEquals(Texts.s(R.string.all_boost_slots_busy), acted[0].text())
    }

    @Test
    fun anArmedEstateRowAsksThePriceAndSaysWhatIsLeft() {
        val s = store()
        s.gold = 50_000_000L
        val cost = Engine.estateRequirements(s)!!.second
        val row = estateRows(
            s, act = { }, navigate = { },
            spendArmed = true,
            spendTap = { _, _ -> }
        ).firstOrNull { it.text == bigSpendAskLine(Texts.s(R.string.big_spend_estate), cost, s.gold) }
        assertNotNull("the armed estate row is not saying the price", row)
        assertTrue("it does not say what is left: ${row!!.text}", row.text.contains(Engine.fmt(s.gold - cost)))
    }

    @Test
    fun theEstateGoldRowGoesThroughTheGuardAndThenBuilds() {
        val s = store()
        s.gold = 50_000_000L
        val cost = Engine.estateRequirements(s)!!.second
        val seen = mutableListOf<Long>()
        val items = estateRows(
            s, act = { }, navigate = { },
            spendTap = { price, spend ->
                seen.add(price)
                spend()
            }
        )
        // the gold route is the row that says what he has against the price
        items.first { it.text == Texts.s(R.string.estate_build_gold_enough, Engine.fmt(cost), Engine.fmt(s.gold)) }
            .action!!.invoke()
        assertEquals(listOf(cost), seen)
        assertEquals("the level was not built", 1, s.estateLevelsBuilt)
    }

    // ---- the two rows wired to the real guard, the way the app wires them ----------------------

    /** the app's own callback: the guard decides, and a first tap says the price instead of spending */
    private fun guardedCity(
        s: GameState,
        guard: PurchaseGuard,
        acted: MutableList<Msg>
    ): List<Item> = cityRows(
        s = s,
        act = { acted.add(it) },
        navigate = { },
        setAmount = { },
        extendArmed = guard.armed == SPEND_STORAGE,
        extendTap = { price ->
            if (guard.tap(SPEND_STORAGE, price, s.gold)) {
                acted.add(Engine.extendStorage(s))
            } else {
                acted.add(
                    Msg(
                        R.string.big_spend_ask,
                        listOf(Texts.s(R.string.big_spend_storage), Engine.fmt(price), Engine.fmt(s.gold - price))
                    )
                )
            }
        }
    )

    private fun storageRow(s: GameState, guard: PurchaseGuard, acted: MutableList<Msg>): Item =
        guardedCity(s, guard, acted).first {
            it.text.startsWith(Texts.s(R.string.extend_storage).substringBefore("%")) || it.text.startsWith("Buy ")
        }

    @Test
    fun twentyThousandGoldAndAnExtensionOverTwoThousandAsksTwice() {
        // the price has climbed 1.5 times a step to 2,277, which is over a tenth of 20,000
        val s = store()
        s.gold = 20_000L
        s.nextStoragePrice = 2_277L
        val guard = PurchaseGuard()
        val acted = mutableListOf<Msg>()
        val first = storageRow(s, guard, acted)
        // the row before the tap says the plain price, which is what he pressed
        assertEquals(Texts.s(R.string.extend_storage, s.storageExtensionSize(), Engine.fmt(2_277L)), first.text)
        first.action!!.invoke()
        assertEquals("the first tap spent the gold", 20_000L, s.gold)
        assertEquals(0, s.storageExtensions)
        assertEquals(
            Texts.s(R.string.big_spend_ask, Texts.s(R.string.big_spend_storage), Engine.fmt(2_277L), Engine.fmt(17_723L)),
            acted[0].text()
        )
        // the row he is on now says the same words he just heard, and the second tap is the one
        // that buys
        val second = storageRow(s, guard, acted)
        assertTrue("the row he is on does not ask twice: ${second.text}", second.text.contains("Double tap to confirm"))
        assertEquals(acted[0].text(), second.text)
        second.action!!.invoke()
        assertEquals("the second tap did not spend", 20_000L - 2_277L, s.gold)
        assertEquals(1, s.storageExtensions)
        assertNull("the guard stayed armed after it spent", guard.armed)
    }

    @Test
    fun theExtensionHeCanJustAffordAtTwelveHundredGoldIsOneTap() {
        val s = store()
        s.gold = 1_200L
        val guard = PurchaseGuard()
        val acted = mutableListOf<Msg>()
        storageRow(s, guard, acted).action!!.invoke()
        assertEquals("a 300 gold extension at 1,200 gold asked twice", 900L, s.gold)
        assertEquals(1, s.storageExtensions)
        assertEquals(
            Texts.s(R.string.storage_now, Engine.fmt(s.storageCap.toLong()), s.storageExtensionSize()),
            acted[0].text()
        )
    }

    @Test
    fun theEstateGoldRouteHeCannotAffordAnswersOnTheFirstTap() {
        val s = store()
        s.gold = 20_000L
        val cost = Engine.estateRequirements(s)!!.second
        val guard = PurchaseGuard()
        val acted = mutableListOf<Msg>()
        estateRows(
            s, act = { acted.add(it) }, navigate = { },
            spendArmed = guard.armed == SPEND_ESTATE_GOLD,
            spendTap = { price, spend ->
                if (guard.tap(SPEND_ESTATE_GOLD, price, s.gold)) spend()
                else acted.add(Msg(R.string.big_spend_ask, listOf(Texts.s(R.string.big_spend_estate), Engine.fmt(price), Engine.fmt(0L))))
            }
        ).first { it.text.startsWith(Texts.s(R.string.estate_build_gold_short).substringBefore("%")) }
            .action!!.invoke()
        assertNull("a purchase he cannot afford armed the guard", guard.armed)
        assertEquals("nothing should have been spent", 20_000L, s.gold)
        // round eight: the refusal now carries how short he is, so the sentence is built with it
        assertEquals(
            Texts.s(R.string.estate_gold_costs, Engine.fmt(cost), Engine.fmt(20_000L), Engine.fmt(cost - 20_000L)),
            acted[0].text()
        )
    }

    /** a Lumberyard with enough slots bought that another one costs over the floor */
    private fun siteWithAnExpensiveSlot(): GameState {
        val s = GameState()
        s.loc("Lumberyard").owned = true
        s.gold = 1_000_000_000L
        while (s.slotPrice("Lumberyard", s.loc("Lumberyard").slots.size) < BigSpend.FLOOR) {
            Engine.buySlot(s, "Lumberyard")
        }
        return s
    }

    private fun siteRows(
        s: GameState,
        guard: PurchaseGuard,
        acted: MutableList<Msg>
    ): List<Item> = locationRows(
        s = s,
        name = "Lumberyard",
        now = 0L,
        act = { acted.add(it) },
        navigate = { },
        spendArmed = guard.armed,
        spendTap = { key, price, what, spend ->
            if (guard.tap(key, price, s.gold)) spend()
            else acted.add(
                Msg(
                    R.string.big_spend_ask,
                    listOf(what, Engine.fmt(price), Engine.fmt((s.gold - price).coerceAtLeast(0L)))
                )
            )
        }
    )

    private fun slotRow(s: GameState, guard: PurchaseGuard, acted: MutableList<Msg>): Item =
        siteRows(s, guard, acted).first {
            it.text.startsWith(Texts.s(R.string.buy_slot).substringBefore("%")) || it.text.startsWith("Buy ")
        }

    @Test
    fun aSlotOverTheFloorAsksTwiceAndThenBuys() {
        val s = siteWithAnExpensiveSlot()
        val price = s.slotPrice("Lumberyard", s.loc("Lumberyard").slots.size)
        s.gold = price * 5L
        val guard = PurchaseGuard()
        val acted = mutableListOf<Msg>()
        val slotsBefore = s.loc("Lumberyard").slots.size
        slotRow(s, guard, acted).action!!.invoke()
        assertEquals("the first tap bought the slot", slotsBefore, s.loc("Lumberyard").slots.size)
        assertEquals(price * 5L, s.gold)
        assertEquals(
            Texts.s(R.string.big_spend_ask, Texts.s(R.string.big_spend_slot), Engine.fmt(price), Engine.fmt(price * 4L)),
            acted[0].text()
        )
        val second = slotRow(s, guard, acted)
        assertEquals("the row he is on does not ask twice: ${second.text}", acted[0].text(), second.text)
        second.action!!.invoke()
        assertEquals("the second tap did not buy it", slotsBefore + 1, s.loc("Lumberyard").slots.size)
        assertEquals(price * 4L, s.gold)
        assertNull("the guard stayed armed after it spent", guard.armed)
    }

    @Test
    fun theSameSlotOnAFatPurseIsUnderATenthAndOneTap() {
        val s = siteWithAnExpensiveSlot()
        val price = s.slotPrice("Lumberyard", s.loc("Lumberyard").slots.size)
        s.gold = price * 20L
        val guard = PurchaseGuard()
        val acted = mutableListOf<Msg>()
        val slotsBefore = s.loc("Lumberyard").slots.size
        slotRow(s, guard, acted).action!!.invoke()
        assertEquals("a slot worth a twentieth of his gold asked twice", slotsBefore + 1, s.loc("Lumberyard").slots.size)
        assertEquals(price * 19L, s.gold)
    }

    @Test
    fun aSlotUnderTheFloorStaysOneTap() {
        // the Lumberyard's first extra slot is well under 1,000 gold
        val s = GameState()
        s.loc("Lumberyard").owned = true
        s.gold = 100_000L
        val price = s.slotPrice("Lumberyard", s.loc("Lumberyard").slots.size)
        assertTrue("this slot is not under the floor any more", price < BigSpend.FLOOR)
        val guard = PurchaseGuard()
        val acted = mutableListOf<Msg>()
        val slotsBefore = s.loc("Lumberyard").slots.size
        slotRow(s, guard, acted).action!!.invoke()
        assertEquals("a cheap slot waited for a second tap", slotsBefore + 1, s.loc("Lumberyard").slots.size)
        assertEquals(100_000L - price, s.gold)
    }

    @Test
    fun anArmedSlotRowSaysThePriceAndWhatIsLeft() {
        val s = siteWithAnExpensiveSlot()
        val price = s.slotPrice("Lumberyard", s.loc("Lumberyard").slots.size)
        s.gold = price * 5L
        val row = locationRows(
            s, "Lumberyard", 0L, act = { }, navigate = { },
            spendArmed = slotSpendKey("Lumberyard"),
            spendTap = { _, _, _, _ -> }
        ).firstOrNull {
            it.text == bigSpendAskLine(Texts.s(R.string.big_spend_slot), price, s.gold)
        }
        assertNotNull("the armed slot row is not saying the price", row)
        assertTrue("it does not say what is left: ${row!!.text}", row.text.contains(Engine.fmt(price * 4L)))
        assertTrue("it does not name what he is buying: ${row.text}", row.text.contains(Texts.s(R.string.big_spend_slot)))
    }

    @Test
    fun thePlainEstateGoldRowIsUnchanged() {
        val s = store()
        s.gold = 50_000_000L
        val cost = Engine.estateRequirements(s)!!.second
        val row = estateRows(s, act = { }, navigate = { })
            .first { it.text.startsWith(Texts.s(R.string.estate_build_gold_enough).substringBefore("%")) }
        assertEquals(Texts.s(R.string.estate_build_gold_enough, Engine.fmt(cost), Engine.fmt(s.gold)), row.text)
        assertFalse("the plain row is asking twice already", row.text.contains("Double tap"))
    }
}
