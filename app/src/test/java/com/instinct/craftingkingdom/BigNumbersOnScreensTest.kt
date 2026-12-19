package com.instinct.craftingkingdom

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The screens at the sizes the new content reaches: fifteen thousand storage, a quadrillion gold of
 * extension prices, and a Bag of Gold rate in the hundreds of millions a minute. Every number is
 * written out in full words, never as B, M or T, and nothing is shown as nothing.
 */
class BigNumbersOnScreensTest {

    private val now = 1_000_000_000_000L

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun bigState(): GameState {
        val s = GameState()
        s.gold = 400_000_000_000L
        s.storageCap = 15_000
        s.storage[1] = 9_000
        s.storage[5] = 6_000
        return s
    }

    @Test
    fun theCitySaysTheStorageInFullAtFifteenThousand() {
        val s = bigState()
        val rows = cityRows(s, act = { }, navigate = { }, setAmount = { }).map { it.text }
        val storage = rows.first { it.contains("15") && it.contains("000") }
        assertTrue("the storage line is not full: $storage", storage.contains("15,000") || storage.contains("15000"))
    }

    @Test
    fun noScreenSpeaksAnAbbreviation() {
        val s = bigState()
        val texts = cityRows(s, act = { }, navigate = { }, setAmount = { }).map { it.text } +
            estateRows(s, act = { }, navigate = { }).map { it.text } +
            mapRows(s, now, act = { }, navigate = { }).map { it.text }
        for (t in texts) {
            assertFalse("a screen says B for billion: $t", Regex("\\d\\s?B\\b").containsMatchIn(t))
            assertFalse("a screen says M for million: $t", Regex("\\d\\s?M\\b").containsMatchIn(t))
            assertFalse("a screen says T for trillion: $t", Regex("\\d\\s?T\\b").containsMatchIn(t))
            assertFalse("a screen says jt: $t", t.contains("jt"))
        }
    }

    @Test
    fun theEstateStillSaysWhereItIsAtTheTop() {
        val s = GameState()
        s.estateLevelsBuilt = Data.homesteadLevels.size
        s.estateLevel = s.estateLevelsBuilt
        val header = estateRows(s, act = { }, navigate = { }).first().text
        assertTrue("the estate does not say its ceiling: $header", header.contains("20"))
        assertTrue("the estate does not say its extension size: $header", header.contains("300"))
    }

    @Test
    fun theBoostRateIsWrittenOutInFull() {
        val s = GameState()
        s.claims.addAll(Data.quests.filter { it.taskType == "MinMoneyInBank" && it.rewardType == "InstantMoney" }.map { it.id })
        val b = Data.boosts.first { it.rewardType == "InstantMoney" }
        val line = boostEffectText(s, b)
        assertTrue("the rate is abbreviated: $line", line.contains("million"))
        assertFalse("the rate is abbreviated: $line", Regex("\\d\\s?[BMT]\\b").containsMatchIn(line))
    }

    @Test
    fun theExtensionPriceAtTheTopOfTheLadderReadsInWords() {
        val s = GameState()
        s.nextStoragePrice = Tuning.MAX_STORAGE_PRICE
        val text = Engine.fmt(s.storageExtensionPrice())
        assertTrue("the price is abbreviated: $text", text.contains("trillion"))
        assertFalse("the price is abbreviated: $text", Regex("\\d\\s?T\\b").containsMatchIn(text))
    }
}
