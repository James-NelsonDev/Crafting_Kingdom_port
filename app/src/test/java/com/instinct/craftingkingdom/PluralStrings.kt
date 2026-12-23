package com.instinct.craftingkingdom

import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

/**
 * The plural half of [TestStrings]: the unit tests run on a plain JVM with no Android resources, so
 * they read the same `plurals.xml` the app ships and apply the rule English uses to pick a form.
 *
 * Indonesian has one form for every number and Android never asks it for another, so the rule here
 * is the English one; a test that reads Indonesian reads the file itself.
 */
object PluralStrings {

    private var table: Map<Int, Map<String, String>> = emptyMap()

    fun install() {
        if (table.isEmpty()) table = load("src/main/res/values/plurals.xml")
        Texts.installPluralResolver { id, n -> render(id, n) }
    }

    /** every plural in a file, by the name the app knows it by */
    fun load(path: String): Map<Int, Map<String, String>> {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File(path))
        val byName = mutableMapOf<String, Map<String, String>>()
        val plurals = doc.getElementsByTagName("plurals")
        for (i in 0 until plurals.length) {
            val el = plurals.item(i)
            val name = el.attributes.getNamedItem("name").nodeValue
            val forms = mutableMapOf<String, String>()
            val items = el.childNodes
            for (j in 0 until items.length) {
                val item = items.item(j)
                if (item.nodeName != "item") continue
                val quantity = item.attributes?.getNamedItem("quantity")?.nodeValue ?: continue
                forms[quantity] = item.textContent
                    .replace("\\'", "'")
                    .replace("\\\"", "\"")
                    .replace("\\u0020", " ")
            }
            byName[name] = forms
        }
        val ids = mutableMapOf<Int, Map<String, String>>()
        for (f in R.plurals::class.java.fields) {
            if (f.type != Int::class.javaPrimitiveType) continue
            val forms = byName[f.name] ?: continue
            ids[f.getInt(null)] = forms
        }
        return ids
    }

    /** the quantity Android asks English for: one for exactly one, other for the rest */
    private fun quantity(n: Int): String = if (n == 1) "one" else "other"

    private fun render(id: Int, n: Int): String {
        val forms = table[id] ?: return ""
        val raw = forms[quantity(n)] ?: forms["other"] ?: return ""
        return String.format(Locale.US, raw, n)
    }
}
