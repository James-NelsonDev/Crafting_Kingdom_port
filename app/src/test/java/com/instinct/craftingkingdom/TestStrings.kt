package com.instinct.craftingkingdom

import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

/**
 * The unit tests run on a plain JVM with no Android resources, so they read the same
 * strings.xml the app ships. One source of truth: change a word there and the tests see it.
 */
object TestStrings {
    private var table: Map<Int, String> = emptyMap()

    fun install() {
        if (table.isEmpty()) load()
        Texts.installResolver { id, args -> render(id, args) }
        PluralStrings.install()
    }

    private fun load() {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(File("src/main/res/values/strings.xml"))
        val byName = mutableMapOf<String, String>()
        val nodes = doc.getElementsByTagName("string")
        for (i in 0 until nodes.length) {
            val el = nodes.item(i)
            val name = el.attributes.getNamedItem("name").nodeValue
            byName[name] = el.textContent
                .replace("\\'", "'")
                .replace("\\\"", "\"")
                // aapt resolves \uXXXX escapes, and a trailing space only survives that way, so the
                // harness has to resolve the one the list separator uses or it reads a different
                // sentence from the one he hears
                .replace("\\u0020", " ")
        }
        val m = mutableMapOf<Int, String>()
        for (f in R.string::class.java.fields) {
            // a plain JVM harness may build R as a Kotlin object, which also carries INSTANCE;
            // only the int fields are string ids, and the real R has nothing else
            if (f.type != Int::class.javaPrimitiveType) continue
            val v = byName[f.name] ?: continue
            m[f.getInt(null)] = v
        }
        table = m
    }

    private fun render(id: Int, args: Array<out Any>): String {
        val raw = table[id] ?: return ""
        return if (args.isEmpty()) raw else String.format(Locale.US, raw, *args)
    }
}
