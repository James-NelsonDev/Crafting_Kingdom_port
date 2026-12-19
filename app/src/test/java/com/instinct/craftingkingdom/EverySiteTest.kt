package com.instinct.craftingkingdom

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * A quest reward that is not tied to one site was read straight out of the data, so the bank quest
 * promised "5 percent higher sale prices at None". It now says every site.
 */
class EverySiteTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    @Test
    fun theBankQuestSaysEverySite() {
        val q = Data.quest("Bank0")!!
        val line = Engine.describeQuest(GameState(), q)
        assertFalse("the quest still says None: $line", line.contains("None"))
        assertTrue("the quest does not say every site: $line", line.contains(Texts.s(R.string.every_site)))
    }

    @Test
    fun noQuestLineEverSpeaksNone() {
        val s = GameState()
        val offenders = Data.quests.map { Engine.describeQuest(s, it) }.filter { it.contains("None") }
        assertTrue("quests still speaking None: ${offenders.take(3)}", offenders.isEmpty())
    }

    @Test
    fun noBoostLineEverSpeaksNone() {
        val s = GameState()
        val offenders = Data.boosts.map { boostEffectText(s, it) }.filter { it.contains("None") }
        assertTrue("boosts still speaking None: ${offenders.take(3)}", offenders.isEmpty())
    }

    @Test
    fun aRewardTiedToOneSiteStillNamesIt() {
        val q = Data.quests.first { it.affectedLocation != "None" && it.rewardType == "SalesPrice" }
        val line = Engine.describeQuest(GameState(), q)
        assertTrue("the reward lost its site: $line", line.contains(Data.siteName(q.affectedLocation)))
    }
}
