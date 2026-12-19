package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The estate screen speaks the goods it asks for the way he reads them. Level 5 wants Metal Parts and
 * the needs row said "MetalParts", the data id, while the row under it already said "Metal Parts".
 */
class EstateRowsTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    /** a state standing on the level that asks for [name] */
    private fun stateOnLevelWith(name: String): Pair<GameState, EstateLevel> {
        val level = Data.homesteadLevels.first { name in it.requiredProducts }
        val s = GameState()
        s.estateLevelsBuilt = level.level - 1
        s.estateLevel = s.estateLevelsBuilt
        return s to level
    }

    private fun rows(s: GameState): List<Item> = estateRows(s, act = { }, navigate = { })

    @Test
    fun theNeedsRowNeverSpeaksADataId() {
        for (name in listOf("MetalParts", "DiamondRing", "SilverNecklace", "FishingRod")) {
            val (s, _) = stateOnLevelWith(name)
            val text = rows(s).first { it.text.startsWith(Texts.s(R.string.estate_needs).substringBefore("%")) }.text
            assertFalse("the needs row speaks the data id $name: $text", text.contains(name))
            assertTrue("the needs row does not name ${Data.displayOf(name)}: $text", text.contains(Data.displayOf(name)))
        }
    }

    @Test
    fun theNeedsRowAndTheHaveRowNameTheSameGoods() {
        val (s, level) = stateOnLevelWith("MetalParts")
        val texts = rows(s).map { it.text }
        val needs = texts.first { it.startsWith(Texts.s(R.string.estate_needs).substringBefore("%")) }
        val have = texts.first { it.startsWith(Texts.s(R.string.estate_have).substringBefore("%")) }
        for (name in level.requiredProducts.filter { it != "None" }) {
            assertTrue("the needs row is missing ${Data.displayOf(name)}: $needs", needs.contains(Data.displayOf(name)))
            assertTrue("the have row is missing ${Data.displayOf(name)}: $have", have.contains(Data.displayOf(name)))
        }
    }

    @Test
    fun aFinishedEstateSaysSoAndOffersNoBuild() {
        val s = GameState()
        s.estateLevelsBuilt = Data.homesteadLevels.size
        s.estateLevel = s.estateLevelsBuilt
        val texts = rows(s).map { it.text }
        assertTrue("the finished estate does not say so", texts.contains(Texts.s(R.string.estate_done)))
        assertFalse("a finished estate still offers a build", texts.contains(Texts.s(R.string.estate_build_goods)))
        assertEquals("a finished estate should be a heading, a note and the way back", 3, texts.size)
    }
}
