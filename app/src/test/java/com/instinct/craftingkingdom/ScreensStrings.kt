package com.instinct.craftingkingdom

import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

/**
 * The words for the codex, the statistics and the help screen live in their own resource file, so
 * those screens did not have to edit strings.xml. The unit tests read both files, the same way
 * TestStrings reads the main one.
 */
object ScreensStrings {

    fun install() {
        PluralStrings.install()
        val byName = english()
        val ids = mutableMapOf<Int, String>()
        for (f in R.string::class.java.fields) {
            val v = byName[f.name] ?: continue
            ids[f.getInt(null)] = v
        }
        Texts.installResolver { id, args ->
            val raw = ids[id] ?: ""
            if (args.isEmpty()) raw else String.format(Locale.US, raw, *args)
        }
    }

    fun english(): Map<String, String> =
        load("src/main/res/values/strings.xml") + load("src/main/res/values/strings_screens.xml") +
            load("src/main/res/values/strings_restore.xml")

    fun indonesian(): Map<String, String> =
        load("src/main/res/values-in/strings.xml") + load("src/main/res/values-in/strings_screens.xml") +
            load("src/main/res/values-in/strings_restore.xml")

    fun load(path: String): Map<String, String> {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File(path))
        val nodes = doc.getElementsByTagName("string")
        val out = mutableMapOf<String, String>()
        for (i in 0 until nodes.length) {
            val el = nodes.item(i)
            out[el.attributes.getNamedItem("name").nodeValue] =
                el.textContent.replace("\\'", "'").replace("\\\"", "\"")
        }
        return out
    }

    /** the keys these three screens own, in either language */
    fun ownedKeys(): Set<String> {
        val en = load("src/main/res/values/strings_screens.xml")
        return en.keys
    }
}
