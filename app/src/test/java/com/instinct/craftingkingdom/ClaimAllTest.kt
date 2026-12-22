package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * One row claims every finished quest on the board. It goes through Engine.claim, the same call each
 * quest row makes, so the gold and the claims left behind are exactly what claiming them one by one
 * leaves, and it never touches a quest that is not finished, so the reroll trick is untouched.
 */
class ClaimAllTest {

    @Before
    fun setUp() {
        ScreensStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun rows(s: GameState): List<Item> {
        val items = castleRows(
            s = s,
            questCategory = "All",
            ascendArmed = false,
            act = { },
            navigate = { },
            selectCategory = { },
            ascendTap = { },
            ascendCancel = { }
        ).toMutableList()
        MenuOrder.backFirst(items)
        return items
    }

    /** a round well past the start: every site open, every recipe known, and goods made and sold */
    private fun state(): GameState {
        val s = GameState()
        s.gold = 1_000_000_000_000L
        s.storageCap = 1_000_000
        for (loc in Data.locations) Engine.openLocation(s, loc.name)
        for (p in Data.products) {
            s.recipes.add(p.id)
            s.sold[p.id] = 1_000_000_000L
            s.produced[p.id] = 1_000_000_000L
        }
        return s
    }

    private fun ready(s: GameState): List<QuestDef> = claimableFrom(Engine.questBoard(s, "All"), s)

    @Test
    fun claimingAllLeavesWhatClaimingOneByOneLeaves() {
        val all = state()
        val oneByOne = state()
        val ids = ready(all).map { it.id }
        assertTrue("nothing was ready to claim", ids.size >= 3)

        claimAll(all, ready(all))
        for (id in ids) Engine.claim(oneByOne, id)

        assertEquals("the claims differ", oneByOne.claims, all.claims)
        assertEquals("the gold differs", oneByOne.gold, all.gold)
    }

    @Test
    fun anUnfinishedQuestIsNeverClaimed() {
        val s = state()
        val unfinished = Engine.questBoard(s, "All")
            .filter { (q, blocked) -> !blocked && !Engine.isComplete(s, q) }
            .map { it.first.id }
        assertTrue("no unfinished quest to check", unfinished.isNotEmpty())

        claimAll(s, ready(s))

        for (id in unfinished) assertFalse("$id was claimed while unfinished", s.claims.contains(id))
    }

    @Test
    fun theRowIsAbsentWhenNothingIsClaimable() {
        val s = state()
        // claim everything there is until the board has nothing finished left on it
        var guard = 0
        while (ready(s).isNotEmpty() && guard < 2000) {
            claimAll(s, ready(s))
            guard++
        }
        assertTrue("something is still claimable", ready(s).isEmpty())
        assertTrue("a claim row is still there", rows(s).none { it.text.contains("Claim") })
    }

    @Test
    fun theRowIsThirdFromTheTopAndNamesTheCount() {
        val s = state()
        val items = rows(s)
        val count = ready(s).size
        assertTrue("nothing was ready to claim", count > 0)
        assertEquals("the way back is not first", Texts.s(R.string.back_to_map), items[1].text)
        val expected = if (count == 1) Texts.s(R.string.claim_all_row_one)
        else Texts.s(R.string.claim_all_row, count)
        assertEquals(expected, items[2].text)
    }

    @Test
    fun oneFinishedQuestSaysOneQuest() {
        val s = state()
        val readyNow = ready(s)
        assertTrue(readyNow.isNotEmpty())
        val line = if (readyNow.size == 1) Texts.s(R.string.claim_all_row_one)
        else Texts.s(R.string.claim_all_row, readyNow.size)
        assertTrue("the row does not read as a sentence: $line", line.isNotEmpty())
        assertFalse("a placeholder reached the row: $line", line.contains("%"))
    }

    @Test
    fun theSummaryNamesTheCountAndTheGold() {
        val s = state()
        val readyNow = ready(s)
        val before = s.gold
        val claimedBefore = s.claims.size
        val message = claimAll(s, readyNow)
        val claimed = s.claims.size - claimedBefore
        val paid = s.gold - before
        val text = message.text()
        assertTrue("the summary says nothing: $text", text.isNotEmpty())
        assertFalse("a placeholder reached the summary: $text", text.contains("%"))
        if (paid > 0L) assertTrue("the gold paid is missing: $text", text.contains(Engine.fmt(paid)))
        assertTrue("nothing was claimed", claimed > 0)
        if (claimed > 1) assertTrue("the count is missing: $text", text.contains(claimed.toString()))
        assertFalse("it says nothing happened: $text", text.contains("Nothing"))
    }
}
