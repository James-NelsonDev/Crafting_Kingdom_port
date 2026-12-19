package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

class EngineTest {

    private val now = 1_000_000_000_000L

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    @Test
    fun tablesLoad() {
        assertEquals(8, Data.locations.size)
        assertEquals(52, Data.products.size)
        assertEquals(789, Data.quests.size)
        assertEquals(8, Data.priceTables.size)
    }

    @Test
    fun newProductsHaveRecipesAndChains() {
        val crown = Data.productNamed("Crown")!!
        assertTrue(crown.needsRecipe)
        assertEquals(120_000_000L, crown.recipePrice)
        val chain = Data.quests.filter { it.group == "Sell_Crown_" }
        assertEquals(14, chain.size)
        val step2 = chain.first { it.index == 1 }
        assertEquals("ExpansionAndAutomationCosts", step2.rewardType)
    }

    @Test
    fun freeUnlockProductsAreFixed() {
        for (n in listOf("MetalParts", "Pot", "Fabric")) {
            val p = Data.productNamed(n)!!
            assertTrue("$n should need a recipe", p.needsRecipe)
            assertTrue("$n should cost something", p.recipePrice > 0)
        }
    }

    @Test
    fun startConstants() {
        val s = GameState()
        assertEquals(1_000L, s.gold)
        assertEquals(100, s.storageCap)
        assertEquals(300L, s.storageExtensionPrice())
        assertEquals(100, s.storageExtensionSize())
        s.estateLevel = 2
        assertEquals(120, s.storageExtensionSize())
        assertEquals(10, s.automationMinutes())
    }

    @Test
    fun buyLumberyardAndProduceAndSell() {
        val s = GameState()
        Engine.openLocation(s, "Lumberyard")
        assertEquals(0L, s.gold)
        Engine.selectProduct(s, "Lumberyard", 0, 1) // Logs
        Engine.startProduction(s, "Lumberyard", 0, now)
        assertEquals(null, Engine.tick(s, now + 1000))
        Engine.tick(s, now + 4000)
        assertEquals(1, s.storage[1])
        val before = s.gold
        Engine.sell(s, 1, 1)
        assertEquals(before + 1, s.gold)
    }

    @Test
    fun storageFullStopsProduction() {
        val s = GameState()
        s.gold = 10_000_000
        Engine.openLocation(s, "Lumberyard")
        s.storageCap = 1
        Engine.selectProduct(s, "Lumberyard", 0, 1)
        Engine.startProduction(s, "Lumberyard", 0, now)
        Engine.tick(s, now + 5000)
        assertEquals(1, s.storage[1])
        assertTrue(Engine.startProduction(s, "Lumberyard", 0, now + 6000).text().contains("full"))
    }

    @Test
    fun recipeUnlockGatesProduct() {
        val s = GameState()
        s.gold = 10_000_000
        Engine.openLocation(s, "Lumberyard")
        assertTrue(Engine.selectProduct(s, "Lumberyard", 0, 2).text().contains("locked"))
        val before = s.gold
        Engine.unlockRecipe(s, "Lumberyard", 2)
        assertEquals(before - 1500, s.gold)
        Engine.selectProduct(s, "Lumberyard", 0, 2)
        assertEquals(2, s.loc("Lumberyard").slots[0].product)
    }

    @Test
    fun automationChainsAndExpires() {
        val s = GameState()
        s.gold = 10_000_000
        Engine.openLocation(s, "Lumberyard")
        Engine.selectProduct(s, "Lumberyard", 0, 1)
        Engine.automate(s, "Lumberyard", 0, now)
        Engine.tick(s, now + 10_000)
        assertTrue("should chain cycles", (s.storage[1] ?: 0) >= 3)
    }

    @Test
    fun questChainsAreGatedAndPayOnce() {
        val s = GameState()
        s.gold = 1_000_000_000
        for (loc in Data.locations) Engine.openLocation(s, loc.name)
        val selling = Engine.availableQuests(s, "Selling")
        // every product whose site he owns and whose recipe is unlocked, one step deep
        assertTrue(selling.isNotEmpty())
        for (q in selling) {
            val p = Data.productNamed(q.taskProduct)!!
            assertTrue(s.locations[p.location]?.owned == true)
            assertFalse(p.needsRecipe && !s.recipes.contains(p.id))
        }
        val first = selling.first { it.group == "Sell_Logs_" }
        assertEquals(0, first.index)
        // not complete yet, so no claim
        assertTrue(Engine.claim(s, first.id).text().contains("not finished"))
        // simulate the sales
        val logs = Data.productNamed("Logs")!!
        s.sold[logs.id] = 100
        assertTrue(Engine.claim(s, first.id).text().contains("Claimed"))
        // second claim of the same quest pays nothing new
        assertTrue(Engine.claim(s, first.id).text().contains("already yours"))
        // the next step of that chain is now open
        val after = Engine.availableQuests(s, "Selling").filter { it.group == "Sell_Logs_" }
        assertEquals(1, after.size)
        assertEquals(1, after.first().index)
    }

    @Test
    fun rewardsAreScopedToTheirSite() {
        val s = GameState()
        val q = Data.quests.first { it.rewardType == "SalesPrice" && it.affectedLocation == "Lumberyard" }
        s.claims.add(q.id)
        assertTrue(s.salesPct("Lumberyard") > 0)
        assertEquals(0L, s.salesPct("Farm"))
    }

    @Test
    fun ascensionKeepsRewardsAndResetsProgress() {
        val s = GameState()
        s.gold = 10_000_000
        Engine.openLocation(s, "Lumberyard")
        val q = Data.quests.first { it.rewardType == "SalesPrice" }
        s.claims.add(q.id)
        Engine.ascend(s)
        assertEquals(Tuning.START_GOLD, s.gold)
        assertEquals(Tuning.START_STORAGE, s.storageCap)
        assertTrue(s.locations.isEmpty())
        assertTrue(s.claims.contains(q.id))
        assertEquals(1, s.ascensions)
    }

    @Test
    fun saveRoundTrip() {
        val s = GameState()
        s.gold = 1_000_000
        Engine.openLocation(s, "Farm")
        Engine.selectProduct(s, "Farm", 0, 5)
        s.gold = 4242
        s.claims.add("Sell_Logs_00")
        val back = GameState.fromJson(org.json.JSONObject(s.toJson().toString()))
        assertEquals(4242L, back.gold)
        assertTrue(back.loc("Farm").owned)
        assertEquals(5, back.loc("Farm").slots[0].product)
        assertTrue(back.claims.contains("Sell_Logs_00"))
    }
}

class NewSystemsTest {

    private val now = System.currentTimeMillis()

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    @Test
    fun princessGivesOncePerUtcDayAndAddsFavour() {
        val s = GameState()
        val before = s.gold
        val msg = Engine.princessVisit(s, now).text()
        assertTrue(msg.contains("princess"))
        assertTrue(s.gold > before)
        assertEquals(10, s.princessFavour)
        // same day again: refused
        assertTrue(Engine.princessVisit(s, now + 60_000).text().contains("already"))
        // next UTC day: allowed, favour rises
        val nextDay = now + 86_400_000L
        Engine.princessVisit(s, nextDay)
        assertEquals(20, s.princessFavour)
    }

    @Test
    fun estateBuildsWithProductsOrGold() {
        val s = GameState()
        val req = Engine.estateRequirements(s)!!
        assertEquals(1, Engine.estateLevel(s))
        // with goods
        for ((name, count) in req.first) {
            val p = Data.productNamed(name)!!
            s.storage[p.id] = count
        }
        Engine.buildEstateWithProducts(s)
        assertEquals(1, s.estateLevelsBuilt)
        assertEquals(110, s.storageExtensionSize())
        // with gold for the next level
        val req2 = Engine.estateRequirements(s)!!
        s.gold = req2.second + 5
        Engine.buildEstateWithGold(s)
        assertEquals(2, s.estateLevelsBuilt)
    }

    @Test
    fun boostsCostGoldStackAdditivelyAndExpire() {
        val s = GameState()
        s.gold = 1_000_000
        val cost = Engine.boostCost(s)
        Engine.activateBoost(s, 0, "Salesman", now)
        Engine.activateBoost(s, 1, "Salesman", now)
        assertEquals(1_000_000 - 2 * cost, s.gold)
        // two Salesman boosts is plus 20 percent
        assertEquals(20L, s.salesPct("Lumberyard"))
        assertEquals(12L, s.salePrice(Data.productNamed("Leather")!!)) // 10 base plus 20 percent
        // independent timers: expire the first only
        s.boostSlots[0].expiresAt = now - 1
        assertEquals(10L, s.salesPct("Lumberyard"))
    }

    @Test
    fun bagOfGoldPaysItsMinuteRateExactly() {
        val s = GameState()
        s.gold = 1_000_000
        Engine.activateBoost(s, 0, "PrivateInvestor", now)
        val start = s.gold
        // after 10 seconds the carried remainder has paid 33 gold, not 33.3
        Engine.tickBoosts(s, now + 10_000)
        assertEquals(start + 33, s.gold)
        // after a full minute it is exactly the per-minute rate
        Engine.tickBoosts(s, now + 60_000)
        assertEquals(start + 200, s.gold)
    }

    @Test
    fun chestsPayGoldAndReschedule() {
        val s = GameState()
        Engine.tickChest(s, now)
        val at = s.chestAt
        assertTrue(at > now)
        val goldBefore = s.gold
        Engine.openChest(s, at)
        assertTrue(s.gold > goldBefore)
        assertEquals(1, s.chestsOpened)
        assertTrue(s.chestAt > at)
    }

    @Test
    fun automationIsBoughtOnceThenFree() {
        val s = GameState()
        s.gold = 1_000_000
        Engine.openLocation(s, "Lumberyard")
        s.gold = 1_000_000
        Engine.selectProduct(s, "Lumberyard", 0, 1)
        val price = s.automationPrice("Lumberyard", 0)
        Engine.automate(s, "Lumberyard", 0, now)
        assertEquals(1_000_000 - price, s.gold)
        assertTrue(s.loc("Lumberyard").slots[0].automationOwned)
        // let it expire, then restart: no further charge
        s.loc("Lumberyard").slots[0].autoUntil = now - 1
        Engine.automate(s, "Lumberyard", 0, now + 1000)
        assertEquals(1_000_000 - price, s.gold)
        assertTrue(s.loc("Lumberyard").slots[0].autoUntil > now)
    }

    @Test
    fun bagOfGoldIsInTheBoostTable() {
        assertEquals(20, Data.boosts.size)
        assertTrue(Data.boosts.any { it.id == "PrivateInvestor" })
    }

    @Test
    fun mapOrderIsTheOriginals() {
        assertEquals(
            listOf("Lumberyard", "Farm", "Quarry", "Blacksmith", "Furnace", "Workshop", "Mine", "Jeweler"),
            mapOrder()
        )
    }
}

class QuestGatingTest {

    private val now = System.currentTimeMillis()

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    @Test
    fun sellingQuestsFollowWhatHeOwnsAndHasUnlocked() {
        val s = GameState()
        s.gold = 100_000_000
        // nothing owned: nothing to sell, nothing offered
        assertEquals(0, Engine.availableQuests(s, "Selling").size)

        Engine.openLocation(s, "Lumberyard")
        val afterLumberyard = Engine.availableQuests(s, "Selling").map { it.taskProduct }.toSet()
        assertEquals(setOf("Logs"), afterLumberyard)

        // unlock timber: its quests appear, ladder and fishing rod stay hidden
        Engine.unlockRecipe(s, "Lumberyard", 2)
        val afterTimber = Engine.availableQuests(s, "Selling").map { it.taskProduct }.toSet()
        assertEquals(setOf("Logs", "Timber"), afterTimber)

        // buy the farm: only its free product (grain) shows
        Engine.openLocation(s, "Farm")
        val afterFarm = Engine.availableQuests(s, "Selling").map { it.taskProduct }.toSet()
        assertTrue(afterFarm.contains("Grain"))
        assertFalse(afterFarm.contains("Meat"))
    }

    @Test
    fun slotQuestsNeedTheSite() {
        val s = GameState()
        s.gold = 100_000_000
        val before = Engine.availableQuests(s, "Slots").map { it.affectedLocation }.toSet()
        assertFalse(before.contains("Farm"))
        Engine.openLocation(s, "Farm")
        val after = Engine.availableQuests(s, "Slots").map { it.affectedLocation }.toSet()
        assertTrue(after.contains("Farm"))
    }

    @Test
    fun aClaimedQuestLeavesTheListAndOpensTheNextStep() {
        val s = GameState()
        s.gold = 100_000_000
        Engine.openLocation(s, "Lumberyard")
        val first = Engine.availableQuests(s, "Selling").first { it.group == "Sell_Logs_" }
        val logs = Data.productNamed("Logs")!!
        s.sold[logs.id] = first.taskValue
        Engine.claim(s, first.id)
        val now = Engine.availableQuests(s, "Selling").filter { it.group == "Sell_Logs_" }
        assertEquals(1, now.size)
        assertEquals(1, now.first().index)
    }
}

/** Every quest category must advance from the event that actually happened, stop at its target,
 *  and become claimable once it is met. */
class QuestTrackingTest {

    private val now = System.currentTimeMillis()

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun progressFor(s: GameState, q: QuestDef) = Engine.questProgress(s, q)

    @Test
    fun chestQuestsTrackChestsOpened() {
        val s = GameState()
        val q = Data.quests.first { it.taskType == "MinTreasureChestsFound" && it.taskValue == 5L }
        assertEquals(0L, progressFor(s, q))
        // open five chests
        repeat(5) {
            Engine.tickChest(s, now)
            Engine.openChest(s, s.chestAt)
        }
        assertEquals(5, s.chestsOpened)
        assertEquals(5L, progressFor(s, q))
        assertTrue(Engine.isComplete(s, q))
        assertTrue(Engine.claim(s, q.id).text().contains("Claimed"))
    }

    @Test
    fun boostQuestsTrackBoostsUsed() {
        val s = GameState()
        s.gold = 1_000_000
        val q = Data.quests.first { it.taskType == "MinQuickBoostsUsed" && it.taskValue == 5L }
        assertEquals(0L, progressFor(s, q))
        repeat(5) { i -> Engine.activateBoost(s, i % 5, "Salesman", now + i) }
        assertEquals(5, s.boostsUsed)
        assertEquals(5L, progressFor(s, q))
        assertTrue(Engine.isComplete(s, q))
    }

    @Test
    fun storageQuestsTrackStorageSize() {
        val s = GameState()
        s.gold = 10_000_000
        val q = Data.quests.first { it.taskType == "MinStorage" }
        assertEquals(100L, progressFor(s, q)) // his starting storage
        while (s.storageCap < q.taskValue) Engine.extendStorage(s)
        assertEquals(q.taskValue, progressFor(s, q))
        assertTrue(Engine.isComplete(s, q))
    }

    @Test
    fun automationQuestsTrackAutomatedSlots() {
        val s = GameState()
        s.gold = 10_000_000
        Engine.openLocation(s, "Lumberyard")
        for (i in 0 until 4) Engine.buySlot(s, "Lumberyard")
        val q = Data.quests.first { it.taskType == "MinAutomationCount" && it.taskValue == 5L }
        assertEquals(0L, progressFor(s, q))
        for (i in 0 until 5) {
            Engine.selectProduct(s, "Lumberyard", i, 1)
            Engine.automate(s, "Lumberyard", i, now)
        }
        assertEquals(5L, progressFor(s, q))
        assertTrue(Engine.isComplete(s, q))
    }

    @Test
    fun slotQuestsCountOnlyTheirOwnSite() {
        val s = GameState()
        s.gold = 100_000_000
        Engine.openLocation(s, "Farm")
        val farm = Data.quests.first { it.taskType == "MinStationCount" && it.affectedLocation == "Farm" }
        val lumber = Data.quests.first { it.taskType == "MinStationCount" && it.affectedLocation == "Lumberyard" }
        assertEquals(1L, progressFor(s, farm))
        assertEquals(0L, progressFor(s, lumber))
        repeat(9) { Engine.buySlot(s, "Farm") }
        assertEquals(10L, progressFor(s, farm))
        assertTrue(Engine.isComplete(s, farm))
    }

    @Test
    fun goldAndSellingQuestsTrackAndClamp() {
        val s = GameState()
        s.gold = 10_000_000
        val bank = Data.quests.first { it.taskType == "MinMoneyInBank" && it.taskValue == 10_000L }
        assertEquals(bank.taskValue, progressFor(s, bank)) // clamped, never overruns

        Engine.openLocation(s, "Lumberyard")
        val sell = Data.quests.first { it.group == "Sell_Logs_" && it.index == 0 }
        val logs = Data.productNamed("Logs")!!
        s.sold[logs.id] = 500
        assertEquals(100L, progressFor(s, sell)) // clamped at its target
        assertTrue(Engine.isComplete(s, sell))
    }

    @Test
    fun everyQuestTypeInTheDataIsTracked() {
        val tracked = setOf(
            "MinSold", "MinProduced", "MinMoneyInBank", "MinStorage", "MinStationCount",
            "MinAutomationCount", "MinQuickBoostsUsed", "MinTreasureChestsFound", "MinResetCount",
            "QuestCompleted", "HaveRecipe", "HaveDepartment"
        )
        val used = Data.quests.map { it.taskType }.toSet()
        val untracked = used - tracked
        assertTrue("quest types with no tracking: $untracked", untracked.isEmpty())
    }
}

class QuestBoardTest {

    private val now = System.currentTimeMillis()

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    @Test
    fun completedStepsStayOnTheLadder() {
        val s = GameState()
        s.gold = 100_000_000
        Engine.openLocation(s, "Lumberyard")
        Engine.ensureBaselines(s)
        val logs = Data.productNamed("Logs")!!
        s.sold[logs.id] = 100
        val first = Engine.questBoard(s, "Selling").first { it.first.group == "Sell_Logs_" }.first
        Engine.claim(s, first.id)

        val ladder = Engine.questBoard(s, "Selling").filter { it.first.group == "Sell_Logs_" }
        // the claimed step is still there, and the next one sits under it
        assertEquals(2, ladder.size)
        assertTrue(ladder[0].second)             // completed
        assertEquals(0, ladder[0].first.index)
        assertFalse(ladder[1].second)            // in progress
        assertEquals(1, ladder[1].first.index)
    }

    @Test
    fun aNewStepStartsFromZero() {
        val s = GameState()
        s.gold = 100_000_000
        Engine.openLocation(s, "Lumberyard")
        Engine.ensureBaselines(s)
        val logs = Data.productNamed("Logs")!!
        s.sold[logs.id] = 500_000               // way past everything
        val first = Engine.questBoard(s, "Selling").first { it.first.group == "Sell_Logs_" }.first
        Engine.claim(s, first.id)
        Engine.ensureBaselines(s)
        val second = Engine.questBoard(s, "Selling").first { it.first.group == "Sell_Logs_" && it.first.index == 1 }.first
        assertEquals(0L, Engine.questProgress(s, second))
        assertFalse(Engine.isComplete(s, second))
        // and it counts what happens from now on
        s.sold[logs.id] = 500_000 + 1_000
        assertEquals(1_000L, Engine.questProgress(s, second))
    }

    @Test
    fun boostQuestRewardsAreDurationNotSlots() {
        val boostQuests = Data.quests.filter { it.taskType == "MinQuickBoostsUsed" }
        assertTrue(boostQuests.isNotEmpty())
        for (q in boostQuests) {
            assertEquals("QuickBoostDuration", q.rewardType)
            assertEquals(5, q.rewardValue)
        }
    }
}
