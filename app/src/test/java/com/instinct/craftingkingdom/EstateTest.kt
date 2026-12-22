package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The estate runs to forty levels. Levels 1 to 20 are the original twenty, unchanged, paid in the
 * goods the rest of the game eats. Levels 21 to 40 are paid in the deep goods nothing else consumes,
 * each sized at twelve hours of that good's maximum rate, and each hands him a slot of his own.
 *
 * Storage extensions grow by ten per level, so the maximum is 500 and the estate screen has to say so.
 */
class EstateTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    /** the goods a level really asks for: "None" is the data's empty third slot */
    private fun needsOf(lv: EstateLevel): List<Pair<String, Int>> =
        lv.requiredProducts.zip(lv.requiredCounts).filter { it.first != "None" && it.second > 0 }

    private fun worthOf(lv: EstateLevel): Long =
        needsOf(lv).sumOf { (name, count) -> (Data.productNamed(name)?.sale ?: 0L) * count }

    @Test
    fun fortyLevelsInOrder() {
        assertEquals(40, Data.homesteadLevels.size)
        assertEquals((1..40).toList(), Data.homesteadLevels.map { it.level })
    }

    @Test
    fun everyRequiredProductExists() {
        for (lv in Data.homesteadLevels) {
            for (name in lv.requiredProducts) {
                if (name == "None") continue
                assertNotNull("level ${lv.level} wants $name, which is not a product", Data.productNamed(name))
            }
        }
    }

    @Test
    fun eachLevelAsksForTwoProducts() {
        for (lv in Data.homesteadLevels) {
            assertEquals("level ${lv.level} should ask for two goods", 2, needsOf(lv).size)
        }
    }

    @Test
    fun theOldTwentyStillCostMoreThanTheOneBefore() {
        // the ladder he has been climbing since the original game, untouched
        var previous = 0L
        for (lv in Data.homesteadLevels.filter { it.level <= 20 }) {
            val worth = worthOf(lv)
            assertTrue("level ${lv.level} is worth $worth, not more than the level before it", worth > previous)
            previous = worth
        }
    }

    @Test
    fun theDeepLevelsAskForTheGoodsNothingElseEats() {
        // Regalia, Sceptre, Throne and Reliquary have no other consumer in the game, and Crown, Gown
        // and Tiara are what the deep chains are built out of
        val deep = setOf("Regalia", "Sceptre", "Throne", "Reliquary", "Crown", "Gown", "Tiara")
        for (lv in Data.homesteadLevels.filter { it.level >= 21 }) {
            for ((name, _) in needsOf(lv)) {
                assertTrue("level ${lv.level} asks for $name, which is not one of the deep goods", name in deep)
            }
        }
    }

    @Test
    fun everyDeepGoodIsSizedAtTwelveHoursOfItsOwnRate() {
        // the sizing rule the brief set: what the whole factory can make of that good in twelve
        // hours, to the nearest round number, so no level asks for a year of one good
        for (lv in Data.homesteadLevels.filter { it.level >= 21 }) {
            for ((name, count) in needsOf(lv)) {
                val twelveHours = GameState().maxRatePerHour(name) * 12
                assertTrue(
                    "level ${lv.level} asks for $count $name, which is not about twelve hours of it ($twelveHours)",
                    count >= twelveHours * 0.9 && count <= twelveHours * 1.1
                )
            }
        }
    }

    @Test
    fun theLastLevelIsTheDeepestGood() {
        val last = Data.homesteadLevels.last()
        assertEquals(40, last.level)
        assertEquals("Reliquary", needsOf(last).first().first)
        assertEquals(500, needsOf(last).first().second)
    }

    @Test
    fun storageExtensionsTopOutAtFiveHundred() {
        val s = GameState()
        assertEquals(100, s.storageExtensionSize())
        s.estateLevelsBuilt = 14
        s.estateLevel = 14
        assertEquals(240, s.storageExtensionSize())
        s.estateLevelsBuilt = 20
        s.estateLevel = 20
        assertEquals(300, s.storageExtensionSize())
        s.estateLevelsBuilt = 40
        s.estateLevel = 40
        assertEquals(500, s.storageExtensionSize())
    }

    @Test
    fun theEstateReportsDoneAfterFortyLevels() {
        val s = GameState()
        for (level in 1..40) {
            val req = Engine.estateRequirements(s)
            assertNotNull("level $level has no requirements", req)
            s.estateLevelsBuilt++
            s.estateLevel = s.estateLevelsBuilt
        }
        assertNull("there should be nothing left to build", Engine.estateRequirements(s))
        assertEquals(40, s.estateLevelsBuilt)
        assertEquals(500, s.storageExtensionSize())
    }
}
