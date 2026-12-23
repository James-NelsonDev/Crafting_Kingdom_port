package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Round five, V2: one guard for every purchase over a tenth of his purse.
 *
 * Only a site and an ascension took two taps. The storage extension, a boost and the estate's gold
 * route all spent on one tap, and the extension climbs 1.5 times a step, so the purchase that costs
 * most later was the one with no guard at all.
 *
 * The two numbers are held at both ends here. A tenth of the purse is what makes a purchase big at
 * any stage, and the 1,000 gold floor is what keeps his first 300 gold extension at one tap so his
 * early game does not get slower. And the guard must not trap him: the tap that spends always
 * clears the arming, so the next purchase of the same thing is two taps again and never three.
 */
class PurchaseGuardTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    // ---- the rule, at both ends ---------------------------------------------------------------

    @Test
    fun hisFirstStorageExtensionStaysOneTap() {
        // 300 gold for the extension, 1,200 in the purse: under the floor, so one tap
        assertFalse(BigSpend.needsTwoTaps(300L, 1_200L))
    }

    @Test
    fun theFloorIsOneThousandGoldEvenOnASmallPurse() {
        assertFalse("999 gold is not a big purchase", BigSpend.needsTwoTaps(999L, 1_200L))
        assertTrue("1,000 gold is", BigSpend.needsTwoTaps(1_000L, 1_200L))
    }

    @Test
    fun aTenthOfThePurseIsTheOtherEdge() {
        // 20,000 gold: 1,999 is under a tenth, 2,000 is exactly a tenth
        assertFalse(BigSpend.needsTwoTaps(1_999L, 20_000L))
        assertTrue(BigSpend.needsTwoTaps(2_000L, 20_000L))
        assertTrue(BigSpend.needsTwoTaps(2_001L, 20_000L))
    }

    @Test
    fun aThousandGoldOnARichPurseIsNotBigEnoughToAskTwice() {
        // both conditions, not either: 1,000 gold against 10,000,000 is over the floor but a
        // ten-thousandth of what he has, so it is one tap
        assertFalse(BigSpend.needsTwoTaps(1_000L, 10_000_000L))
        // and the Jeweler, the largest purchase in the game, clears both
        assertTrue(BigSpend.needsTwoTaps(30_000_000L, 41_000_000L))
    }

    @Test
    fun theTenthIsRoundedUpSoNoPurchaseSlipsUnderIt() {
        // 20,001 gold: a tenth is 2,000.1, so 2,000 is under it and 2,001 is over
        assertFalse(BigSpend.needsTwoTaps(2_000L, 20_001L))
        assertTrue(BigSpend.needsTwoTaps(2_001L, 20_001L))
    }

    @Test
    fun aPurchaseHeCannotAffordIsNotArmed() {
        // there is nothing to confirm, and the engine's own refusal is the answer he needs
        assertFalse(BigSpend.needsTwoTaps(50_000L, 20_000L))
        assertFalse(BigSpend.needsTwoTaps(1_000L, 999L))
    }

    @Test
    fun nothingFreeIsEverArmed() {
        assertFalse(BigSpend.needsTwoTaps(0L, 20_000L))
    }

    // ---- the guard ----------------------------------------------------------------------------

    @Test
    fun theFirstTapArmsAndTheSecondSpends() {
        val g = PurchaseGuard()
        assertFalse("the first tap spent the gold", g.tap(SPEND_STORAGE, 5_000L, 20_000L))
        assertEquals(SPEND_STORAGE, g.armed)
        assertTrue("the second tap did not spend", g.tap(SPEND_STORAGE, 5_000L, 20_000L))
        assertNull("the guard stayed armed after it spent", g.armed)
    }

    @Test
    fun theNextPurchaseOfTheSameThingIsTwoTapsAndNotThree() {
        val g = PurchaseGuard()
        repeat(3) {
            assertFalse("tap one of purchase ${it + 1} did not arm", g.tap(SPEND_STORAGE, 5_000L, 20_000L))
            assertTrue("tap two of purchase ${it + 1} did not spend", g.tap(SPEND_STORAGE, 5_000L, 20_000L))
            assertNull(g.armed)
        }
    }

    @Test
    fun aSmallPurchaseSpendsOnOneTapAndClearsAnythingArmed() {
        val g = PurchaseGuard()
        g.tap(SPEND_STORAGE, 5_000L, 20_000L)
        assertTrue("a 300 gold extension waited for a second tap", g.tap(SPEND_STORAGE, 300L, 1_200L))
        assertNull("a small purchase left the guard armed", g.armed)
    }

    @Test
    fun armingASecondRowMovesTheArmingRatherThanSpendingTheFirst() {
        val g = PurchaseGuard()
        g.tap(SPEND_STORAGE, 5_000L, 20_000L)
        assertFalse("arming the estate bought the storage", g.tap(SPEND_ESTATE_GOLD, 6_000L, 20_000L))
        assertEquals(SPEND_ESTATE_GOLD, g.armed)
        assertTrue(g.tap(SPEND_ESTATE_GOLD, 6_000L, 20_000L))
    }

    @Test
    fun aBoostIsKnownByItsOwnKey() {
        val g = PurchaseGuard()
        val salesman = boostSpendKey("Salesman")
        assertFalse(g.tap(salesman, 4_000L, 20_000L))
        assertEquals(salesman, g.armed)
        assertFalse("a different boost counted as the armed one", g.tap(boostSpendKey("Speed"), 4_000L, 20_000L))
        assertEquals(boostSpendKey("Speed"), g.armed)
        assertTrue(g.tap(boostSpendKey("Speed"), 4_000L, 20_000L))
    }

    @Test
    fun leavingTheScreenCancelsIt() {
        val g = PurchaseGuard()
        g.tap(SPEND_STORAGE, 5_000L, 20_000L)
        g.cancel()
        assertNull(g.armed)
        assertFalse("a cancelled purchase still spent on the next tap", g.tap(SPEND_STORAGE, 5_000L, 20_000L))
    }

    // ---- what it says -------------------------------------------------------------------------

    @Test
    fun theArmedLineSaysThePriceAndWhatHeWillHaveLeft() {
        val line = bigSpendAskLine(Texts.s(R.string.big_spend_storage), 5_000L, 20_000L)
        assertTrue("the line does not name what he is buying: $line", line.contains(Texts.s(R.string.big_spend_storage)))
        assertTrue("the line does not say the price: $line", line.contains(Engine.fmt(5_000L)))
        assertTrue("the line does not say what is left: $line", line.contains(Engine.fmt(15_000L)))
        assertTrue("the line does not ask for the second tap: $line", line.contains("Double tap to confirm"))
        assertFalse("a placeholder reached him: $line", line.contains("%1$"))
    }

    @Test
    fun everyRowThatSpendsHasItsOwnWords() {
        // the three rows name themselves, so "Buy it" is never the whole sentence
        for (id in listOf(R.string.big_spend_storage, R.string.big_spend_estate)) {
            assertTrue("a row has no name of its own", Texts.s(id).isNotEmpty())
        }
        assertTrue(Texts.s(R.string.big_spend_boost, "Salesman").contains("Salesman"))
    }
}
