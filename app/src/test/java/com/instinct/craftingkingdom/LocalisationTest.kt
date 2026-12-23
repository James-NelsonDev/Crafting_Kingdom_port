package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Guards the promise that every word the game says is translatable: no internal id may reach
 * his ear, and no sentence may be glued together out of pieces that only work in English.
 */
class LocalisationTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    @Test
    fun everyBoostHasARealName() {
        for (b in Data.boosts) {
            val name = boostName(b.id)
            assertTrue("boost ${b.id} says nothing", name.isNotEmpty())
            assertFalse("boost name '$name' still looks like an id", Regex("[a-z][A-Z]").containsMatchIn(name))
            // Salesman is genuinely called Salesman; only the ids with a hump must be replaced
            if (Regex("[a-z][A-Z]").containsMatchIn(b.id)) {
                assertFalse("boost ${b.id} fell back to its id", name == b.id)
            }
        }
    }

    @Test
    fun noProductSpeaksItsInternalId() {
        for (p in Data.products) {
            assertFalse("product ${p.name} still says '$p.display'", Regex("[a-z][A-Z]").containsMatchIn(p.display))
        }
    }

    @Test
    fun everyEngineMessageResolvesToText() {
        val s = GameState()
        val messages = listOf(
            Engine.openLocation(s, "Lumberyard"),
            Engine.buySlot(s, "Lumberyard"),
            Engine.selectProduct(s, "Lumberyard", 0, 1),
            Engine.startProduction(s, "Lumberyard", 0, 1_000L),
            Engine.automate(s, "Lumberyard", 0, 1_000L),
            Engine.sell(s, 1, 1),
            Engine.sellAll(s),
            Engine.extendStorage(s),
            Engine.claim(s, "Sell_Logs_00"),
            Engine.reroll(s, "Sell_Logs_00"),
            Engine.princessVisit(s, 0L),
            Engine.buildEstateWithProducts(s),
            Engine.buildEstateWithGold(s),
            Engine.activateBoost(s, 0, "Salesman", 1_000L),
            Engine.openChest(s, 0L),
            Engine.ascend(s)
        )
        for (m in messages) {
            val text = m.text()
            assertTrue("a message came back empty", text.isNotEmpty())
            assertFalse("message still has a placeholder: $text", text.contains("%1$"))
        }
    }

    @Test
    fun everyQuestPhraseResolvesToText() {
        for (q in Data.quests.take(200)) {
            val text = Engine.describeQuest(q)
            assertTrue("quest ${q.id} says nothing", text.isNotEmpty())
            assertFalse("quest ${q.id} still has a placeholder: $text", text.contains("%1$"))
            assertFalse("quest ${q.id} leaks an id: $text", Regex("[a-z][A-Z]").containsMatchIn(text))
        }
    }

    @Test
    fun everyLanguageCarriesTheSameStrings() {
        val en = load("src/main/res/values/strings.xml")
        val idn = load("src/main/res/values-in/strings.xml")
        // the app name is the same in both, so it may stay English only
        val missing = en.keys - idn.keys - setOf("app_name")
        assertTrue("Indonesian is missing: $missing", missing.isEmpty())
        assertTrue("Indonesian has strings we do not use: ${idn.keys - en.keys}", (idn.keys - en.keys).isEmpty())
        for ((k, v) in idn) {
            val want = Regex("%(\\d+)\\$[sd]").findAll(en[k] ?: "").map { it.groupValues[1] }.toSortedSet()
            val got = Regex("%(\\d+)\\$[sd]").findAll(v).map { it.groupValues[1] }.toSortedSet()
            assertEquals("$k uses different placeholders in Indonesian", want, got)
        }
    }

    @Test
    fun aListSeparatorKeepsTheSpaceAfterItsComma() {
        // James hears the Indonesian away report, and it read "100 di gudang, bernilai 100,1 masih
        // otomatis,hadiah putri menunggu": no space after either comma, and the comma is the decimal
        // mark in Indonesian, so "100,1" read as one number. aapt trims trailing whitespace in a
        // string resource, so the space has to be the escape or the app drops it again.
        for (path in listOf("src/main/res/values/strings.xml", "src/main/res/values-in/strings.xml")) {
            val raw = load(path)["list_separator"] ?: ""
            assertEquals("$path does not keep a space after its comma", ", ", raw.replace("\\u0020", " "))
        }
    }

    @Test
    fun everyIndonesianSentenceFormats() {
        val idn = load("src/main/res/values-in/strings.xml")
        for ((k, v) in idn) {
            val slots = Regex("%(\\d+)\\$([sd])").findAll(v).map { it.groupValues[1].toInt() to it.groupValues[2] }.toList()
            if (slots.isEmpty()) continue
            val args = Array(slots.maxOf { it.first }) { i ->
                val t = slots.firstOrNull { it.first == i + 1 }?.second ?: "s"
                if (t == "d") 7 else "tujuh"
            }
            val text = java.lang.String.format(java.util.Locale("in", "ID"), v, *args)
            assertFalse("$k still has a placeholder after formatting: $text", text.contains("%"))
        }
    }

    private fun load(path: String): Map<String, String> {
        val doc = javax.xml.parsers.DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File(path))
        val nodes = doc.getElementsByTagName("string")
        val out = mutableMapOf<String, String>()
        for (i in 0 until nodes.length) {
            val el = nodes.item(i)
            out[el.attributes.getNamedItem("name").nodeValue] =
                el.textContent.replace("\\'", "'").replace("\\\"", "\"")
        }
        return out
    }

    @Test
    fun screensBuildWithoutHardcodedSentences() {
        // any Item("...") in the screens would be a sentence that never reaches a translator
        val src = File("src/main/java/com/instinct/craftingkingdom/MainActivity.kt").readText()
        assertEquals(0, Regex("Item\\(\"").findAll(src).count())
        // the engine must not return raw sentences either
        val game = File("src/main/java/com/instinct/craftingkingdom/Game.kt").readText()
        assertEquals(0, Regex("return \"").findAll(game).count())
    }
}
