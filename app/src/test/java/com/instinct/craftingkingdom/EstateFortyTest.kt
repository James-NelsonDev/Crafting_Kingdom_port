package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import org.json.JSONObject

/**
 * The estate's twenty new levels: the goods they ask for, the gold route that mirrors them, and the
 * free slot each one hands him.
 *
 * The point of the levels is the sink. Regalia, Sceptre, Throne and Reliquary only feed each other,
 * so before this the best chains in the game had nowhere to go once their own ladders were done.
 */
class EstateFortyTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun level(n: Int): EstateLevel = Data.homesteadLevels.first { it.level == n }

    private fun needsOf(lv: EstateLevel): List<Pair<String, Int>> =
        lv.requiredProducts.zip(lv.requiredCounts).filter { it.first != "None" && it.second > 0 }

    private fun worthOf(lv: EstateLevel): Long =
        needsOf(lv).sumOf { (name, count) -> (Data.productNamed(name)?.sale ?: 0L) * count }

    /** a round standing on the level before [n], with a Lumberyard bought */
    private fun atLevel(n: Int): GameState {
        val s = GameState()
        s.gold = 1_000_000_000_000L
        Engine.openLocation(s, "Lumberyard")
        s.estateLevelsBuilt = n - 1
        s.estateLevel = s.estateLevelsBuilt
        return s
    }

    @Test
    fun levelTwentyIsTheOneHeAlreadyKnows() {
        val lv = level(20)
        assertEquals(listOf("Crown", "Gown"), needsOf(lv).map { it.first })
        assertEquals(listOf(8000, 8000), needsOf(lv).map { it.second })
    }

    @Test
    fun levelTwentyOneAsksForTheTwoNewDeepGoods() {
        val lv = level(21)
        assertEquals(listOf("Regalia", "Sceptre"), needsOf(lv).map { it.first })
        assertEquals(listOf(1000, 750), needsOf(lv).map { it.second })
    }

    @Test
    fun theGoodsTheBriefNamedAreOnTheLevelsItNamed() {
        val anchors = mapOf(
            24 to ("Crown" to 1250),
            28 to ("Tiara" to 2500),
            32 to ("Gown" to 2500),
            36 to ("Throne" to 625),
            40 to ("Reliquary" to 500)
        )
        for ((n, want) in anchors) {
            val asked = needsOf(level(n))
            assertTrue(
                "level $n does not ask for ${want.first} ${want.second}: $asked",
                asked.any { it.first == want.first && it.second == want.second }
            )
        }
    }

    @Test
    fun theGoldRouteIsStillFiftyTimesTheGoodsWorth() {
        for (n in 1..40) {
            val s = atLevel(n)
            val req = Engine.estateRequirements(s)
            assertNotNull("level $n has no requirements", req)
            assertEquals(
                "level $n prices gold at something other than fifty times its goods",
                worthOf(level(n)) * Tuning.ESTATE_GOLD_MULTIPLIER,
                req!!.second
            )
        }
    }

    @Test
    fun aSaveAtTwentyCanStartOnTwentyOne() {
        val s = atLevel(21)
        val req = Engine.estateRequirements(s)
        assertNotNull("there is nothing to build after twenty", req)
        assertEquals(listOf("Regalia", "Sceptre"), req!!.first.map { it.first })
        // and he cannot build it without the goods
        val refused = Engine.buildEstateWithProducts(s)
        assertEquals("error", refused.sound)
        assertEquals(20, s.estateLevelsBuilt)
    }

    @Test
    fun theDeepLevelHandsHimASlotAndHeCanPlaceIt() {
        val s = atLevel(21)
        val req = Engine.estateRequirements(s)!!
        for ((name, count) in req.first) s.storage[Data.productNamed(name)!!.id] = count
        assertEquals(0, Engine.freeSlots(s))
        val built = Engine.buildEstateWithProducts(s)
        assertEquals("the level refused to build", "new_building", built.sound)
        assertEquals(21, s.estateLevelsBuilt)
        assertEquals("the level gave him no slot", 1, Engine.freeSlots(s))
        assertTrue("the level did not say the slot was waiting: ${built.text()}", built.text().contains("1"))

        val before = s.loc("Lumberyard").slots.size
        val placed = Engine.placeFreeSlot(s, "Lumberyard")
        assertEquals("the slot was refused", "new_building", placed.sound)
        assertEquals("the slot was not added", before + 1, s.loc("Lumberyard").slots.size)
        assertEquals("the slot was not taken off what he is owed", 0, Engine.freeSlots(s))

        // and it is a normal slot: he can set it to a product and make something in it
        val index = s.loc("Lumberyard").slots.size - 1
        Engine.selectProduct(s, "Lumberyard", index, 1)
        val started = Engine.startProduction(s, "Lumberyard", index, 1_000L)
        assertEquals("the free slot would not start work", "production", started.sound)
        Engine.tick(s, 1_000L + 60_000L)
        assertTrue("the free slot made nothing", (s.storage[1] ?: 0) > 0)
    }

    @Test
    fun aSlotOnlyGoesWhereHeHasBoughtTheSite() {
        val s = atLevel(21)
        s.freeSlots = 1
        val refused = Engine.placeFreeSlot(s, "Jeweler")
        assertEquals("error", refused.sound)
        assertEquals("it spent a slot it did not place", 1, Engine.freeSlots(s))
    }

    @Test
    fun theOldTwentyGiveNoSlot() {
        val s = atLevel(1)
        for (n in 1..20) {
            val req = Engine.estateRequirements(s)!!
            for ((name, count) in req.first) s.storage[Data.productNamed(name)!!.id] = count
            val built = Engine.buildEstateWithProducts(s)
            assertEquals("level $n refused to build", "new_building", built.sound)
            assertEquals("level $n handed out a slot", 0, Engine.freeSlots(s))
        }
        assertEquals(20, s.estateLevelsBuilt)
    }

    @Test
    fun aLevelWithNoSlotToPlaceSaysSo() {
        val s = atLevel(21)
        val refused = Engine.placeFreeSlot(s, "Lumberyard")
        assertEquals("error", refused.sound)
        assertTrue("it did not say why", refused.text().isNotEmpty())
    }

    @Test
    fun theSlotHeIsOwedSurvivesTheSave() {
        val s = atLevel(21)
        s.freeSlots = 3
        val back = GameState.fromJson(JSONObject(s.toJson().toString()))
        assertEquals(3, back.freeSlots)
        assertEquals(GameState.SAVE_VERSION, s.toJson().getInt("version"))
    }

    @Test
    fun aSaveFromBeforeTheDeepLevelsStillOpens() {
        val old = JSONObject(
            """{"version": 3, "gold": 500, "estateLevel": 20, "estateLevelsBuilt": 20}"""
        )
        val s = GameState.fromJson(GameState.migrate(old, 3))
        assertEquals(20, s.estateLevelsBuilt)
        assertEquals("an old save was handed a slot it never earned", 0, s.freeSlots)
        assertEquals(GameState.SAVE_VERSION, GameState.versionOf(s.toJson()))
    }
}
