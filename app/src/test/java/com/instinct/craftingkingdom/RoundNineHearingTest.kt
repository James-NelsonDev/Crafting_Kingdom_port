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
 * Round nine, branch one: the line he can go back to.
 *
 * Three rows, one surface. A message used to live in one unfocusable row and nowhere else, so a
 * sale total he half heard was gone. `R1-A2` gives the last ten lines a buffer and a repeat row,
 * `R2-O9` puts the where-you-are hint on that screen so it is no longer said once and lost, and
 * `R8-J5` stops the two lines that read out the store from reading out all thirty stacks.
 *
 * Each test says in its own comment whether it would have failed before the change. The buffer
 * tests are new-code tests: nothing existed to fail. The two store-line tests would have failed,
 * because before this branch every line was said in the row's own words.
 */
class RoundNineHearingTest {

    private val now = 1_700_000_000_000L

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
        Messages.clear()
    }

    private fun stocked(count: Int): GameState {
        val s = GameState()
        s.gold = 0
        s.storageCap = 10_000
        val ids = Data.products.map { it.id }.distinct().take(count)
        for ((i, id) in ids.withIndex()) s.storage[id] = (count - i) * 10
        return s
    }

    // ---- R1-A2: the buffer -------------------------------------------------------------------

    @Test
    fun theNewestLineComesFirstAndOnlyTenAreKept() {
        for (i in 1..12) Messages.note("line $i", "line $i", now + i)
        val all = Messages.all()
        assertEquals("the buffer is not ten lines", Messages.KEPT, all.size)
        assertEquals("the newest line is not first", "line 12", all.first().text)
        assertEquals("the oldest line was not pushed out", "line 3", all.last().text)
        assertEquals("the last line is not the one to repeat", "line 12", Messages.last()?.text)
    }

    @Test
    fun aLineIsKeptInBothTheWordsTheRowShowsAndTheWordsHeHeard() {
        val full = "Sold 100 Logs, 90 Grain, 80 Wool, 70 Timber for 1,000 gold."
        val short = Announcement.cap(full, 40)
        Messages.note(full, short, now)
        val line = Messages.last()!!
        assertEquals("the row lost the full line", full, line.text)
        assertEquals("the spoken form was not kept", short, line.spoken)
        assertTrue("the spoken form is not shorter", line.spoken.length < line.text.length)
    }

    @Test
    fun aBlankLineIsNotBuffered() {
        Messages.note("   ", "   ", now)
        assertNull("a blank line took a place in the buffer", Messages.last())
    }

    // ---- R2-O9: where you are, on a screen he can reach --------------------------------------

    @Test
    fun theNudgeIsOnTheMessagesScreenRatherThanOnlySaidOnce() {
        val nudge = "Buy the Lumberyard for 100 gold."
        val rows = messageRows(nudge = nudge, repeat = { }, navigate = { })
        assertTrue(
            "the nudge is not on the screen: ${rows.map { it.text }}",
            rows.any { it.text == Texts.s(R.string.messages_where, nudge) }
        )
    }

    @Test
    fun theRepeatRowSaysTheLastLineInFull() {
        val full = "Sold 100 Logs, 90 Grain, 80 Wool, 70 Timber for 1,000 gold."
        Messages.note(full, Announcement.cap(full, 40), now)
        var said: String? = null
        val rows = messageRows(nudge = null, repeat = { said = it }, navigate = { })
        val repeat = rows.first { it.action != null }
        assertEquals("the repeat row is not the one named for it", Texts.s(R.string.messages_repeat), repeat.text)
        repeat.action!!.invoke()
        assertEquals("repeating said the shortened line, not the full one", full, said)
    }

    @Test
    fun anEmptyBufferSaysSoInsteadOfOfferingAnEmptyRow() {
        val rows = messageRows(nudge = null, repeat = { }, navigate = { })
        assertTrue(rows.any { it.text == Texts.s(R.string.messages_none_yet) })
        assertFalse("a repeat row was offered with nothing to repeat", rows.any { it.action != null && it.text == Texts.s(R.string.messages_repeat) })
    }

    // ---- R8-J5: the two lines that read out the store ----------------------------------------

    @Test
    fun sellingMoreThanThreeStacksKeepsTheRowWholeAndShortensTheEar() {
        val s = stocked(6)
        // read the store before the sale: selling everything empties it, which is the point
        val bySize = stockedGoods(s).sortedByDescending { it.second }
        val names = bySize.mapNotNull { (id, _) -> Data.product(id)?.display }
        val msg = Engine.sellAll(s)
        val row = msg.text()
        val spoken = msg.spokenText()
        // would have failed before this branch: spokenText() was the row's own words
        assertTrue("the row no longer lists the stacks: $row", row.length > spoken.length)
        assertTrue("the spoken line is not the short one: $spoken", spoken != row)
        assertTrue("the spoken line does not say how many stacks: $spoken", spoken.contains(Counts.goods(6)))
        assertTrue("the spoken line does not say the total: $spoken", spoken.contains("gold"))
        assertTrue("the spoken line does not name the biggest stack: $spoken", spoken.contains(names[0]))
        assertTrue("the spoken line does not name the second stack: $spoken", spoken.contains(names[1]))
        assertFalse("the spoken line names a third stack: $spoken", spoken.contains(names[2]))
    }

    @Test
    fun sellingThreeStacksOrFewerIsSaidInFull() {
        val s = stocked(3)
        val msg = Engine.sellAll(s)
        // would have failed before this branch only in the sense that the field did not exist;
        // what it pins is that a short list is never shortened for no reason
        assertEquals("a short list was shortened", msg.text(), msg.spokenText())
        assertNull("a short list carries a spoken form", msg.spoken)
    }

    @Test
    fun aFullStoreWithManyStacksSaysTheCountAndTheBiggest() {
        val s = stocked(6)
        s.storageCap = 1
        val st = s.loc("Lumberyard")
        st.owned = true
        st.slots.add(Slot())
        st.slots[0].product = Data.productNamed("Logs")!!.id
        val msg = Engine.startProduction(s, "Lumberyard", 0, now)
        assertEquals("the wrong refusal came back", Texts.s(R.string.storage_full, Engine.storageContents(s)), msg.text())
        val spoken = msg.spokenText()
        // would have failed before this branch: the refusal had no spoken form at all
        assertTrue("the refusal is still read out stack by stack: $spoken", spoken.length < msg.text().length)
        assertTrue("the spoken refusal does not say how many goods: $spoken", spoken.contains(Counts.goods(6)))
        assertTrue("the spoken refusal does not name the biggest: $spoken", spoken.contains("60"))
    }

    @Test
    fun aSmallStoreFillingUpIsSaidInFull() {
        val s = stocked(2)
        s.storageCap = 1
        val st = s.loc("Lumberyard")
        st.owned = true
        st.slots.add(Slot())
        st.slots[0].product = Data.productNamed("Logs")!!.id
        val msg = Engine.startProduction(s, "Lumberyard", 0, now)
        assertNull("a two stack refusal carries a spoken form", msg.spoken)
        assertEquals("a two stack refusal was shortened", msg.text(), msg.spokenText())
    }

    @Test
    fun theTwoShortFormsExistInBothLanguages() {
        val en = ScreensStrings.english()
        val idn = ScreensStrings.indonesian()
        for (key in listOf("sold_all_short", "storage_full_short", "messages_header", "messages_repeat", "messages_where", "options_messages_row")) {
            assertNotNull("$key is missing in English", en[key])
            assertNotNull("$key is missing in Indonesian", idn[key])
            assertTrue("$key is empty in Indonesian", idn[key]!!.isNotBlank())
        }
        // the Indonesian must not be an English copy
        assertFalse("the Indonesian sold line is English", idn["sold_all_short"]!!.contains("Sold"))
    }
}
