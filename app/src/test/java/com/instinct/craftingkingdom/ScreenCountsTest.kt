package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import java.io.File
import org.junit.Test

/**
 * Two screens that made him remember or count: the estate never said how many levels there are in
 * all, and the castle never said how many quests were waiting to be claimed.
 */
class ScreenCountsTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private val file = File("src/main/java/com/instinct/craftingkingdom/MainActivity.kt")
    private val castle = File("src/main/java/com/instinct/craftingkingdom/CastleScreen.kt")
    private val estate = File("src/main/java/com/instinct/craftingkingdom/EstateScreen.kt")

    @Test
    fun theEstateSaysHowManyLevelsThereAre() {
        val line = Texts.s(R.string.estate_header, 5, Data.homesteadLevels.size, 100)
        assertTrue("no ceiling: $line", line.contains(Data.homesteadLevels.size.toString()))
        assertTrue("no current level: $line", line.contains("5"))
        assertTrue("no extension size: $line", line.contains("100"))
    }

    @Test
    fun theCeilingIsTheRealOne() {
        // the estate was extended to twenty levels, so the screen has to say twenty
        assertEquals(20, Data.homesteadLevels.size)
        assertTrue(Texts.s(R.string.estate_header, 1, Data.homesteadLevels.size, 100).contains("20"))
    }

    @Test
    fun theCastleCountsWhatIsReadyToClaim() {
        val s = GameState()
        val board = Engine.questBoard(s, "All")
        val ready = board.count { (q, claimed) -> !claimed && Engine.isComplete(s, q) }
        val line = Texts.s(R.string.castle_header, categoryName("All"), ready)
        assertTrue("no count: $line", line.contains(ready.toString()))
        assertTrue("it lost the category: $line", line.contains(categoryName("All")))
    }

    @Test
    fun aFinishedQuestIsCountedAsReady() {
        val s = GameState()
        s.gold = 1_000_000_000L
        // a quest he has plainly finished: keep a million gold in the bank
        val q = Data.quests.first { it.taskType == "MinMoneyInBank" && it.taskValue <= s.gold }
        assertTrue("the quest is not complete", Engine.isComplete(s, q))
        val board = Engine.questBoard(s, "Gold")
        val ready = board.count { (quest, claimed) -> !claimed && Engine.isComplete(s, quest) }
        assertTrue("nothing was counted as ready", ready > 0)
    }

    @Test
    fun theScreensUseThem() {
        val src = file.readText()
        assertTrue(estate.readText().contains("R.string.estate_header,"))
        assertTrue(estate.readText().contains("Data.homesteadLevels.size"))
        assertTrue(castle.readText().contains("R.string.castle_header, categoryName(questCategory), readyToClaim"))
    }

    @Test
    fun theBoardIsBuiltOncePerScreen() {
        // counting must not double the work of drawing the quest board
        // the castle rows live in their own file so they can be tested without a screen
        val src = castle.readText()
        assertEquals("the board is built more than once", 1, Regex("Engine\\.questBoard\\(").findAll(src).count())
        val called = file.readText().substringAfter("is Screen.Castle ->").substringBefore("is Screen.Options ->")
        assertEquals("the castle rows are not built once", 1, Regex("castleRows\\(").findAll(called).count())
    }
}
