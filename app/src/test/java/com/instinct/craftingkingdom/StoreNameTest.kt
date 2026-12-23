package com.instinct.craftingkingdom

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * One name for the place his goods sit.
 *
 * The same place was "storage" in nineteen English strings and "the store" in eighteen, and every
 * later round drifted to the shorter word, so the away report, the blocked line, the house rules
 * and the records disagreed with the city and the map about the thing he sells from. "the store"
 * and "gudang" won, because the shorter word is the one he hears twenty times a session.
 *
 * The first two tests are the guard: they fail on the losing word, so no later round can bring it
 * back one string at a time.
 */
class StoreNameTest {

    private val english = ScreensStrings.load("src/main/res/values/strings.xml") +
        ScreensStrings.load("src/main/res/values/strings_screens.xml")
    private val indonesian = ScreensStrings.load("src/main/res/values-in/strings.xml") +
        ScreensStrings.load("src/main/res/values-in/strings_screens.xml")

    /** every string that names the place, so a rename has to reach all of them */
    private val namesTheStore = listOf(
        "storage_full", "storage_empty", "storage_extension_costs", "storage_now",
        "quest_task_storage", "quest_reward_storage_cost",
        "estate_need", "estate_built", "estate_built_with_slot", "estate_header",
        "map_header", "city_storage", "city_storage_full_in", "city_line", "city_line_estate",
        "extend_storage", "big_spend_storage", "ascend_ask", "cat_storage",
        "watch_full_title", "sell_pick_line", "sell_amount_header",
        "codex_estate_level", "codex_estate_built", "codex_estate_free",
        "help_screen_map", "onboard_storage"
    )

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(java.io.File("src/main/assets/gamedata.json").readText())
    }

    @Test
    fun noEnglishStringCallsItStorage() {
        for ((key, value) in english) {
            assertFalse(
                "$key still calls the store 'storage': $value",
                Regex("\\bstorage\\b", RegexOption.IGNORE_CASE).containsMatchIn(value)
            )
        }
    }

    @Test
    fun noIndonesianStringCallsItPenyimpanan() {
        for ((key, value) in indonesian) {
            assertFalse(
                "$key still calls the store 'penyimpanan': $value",
                Regex("penyimpanan", RegexOption.IGNORE_CASE).containsMatchIn(value)
            )
        }
    }

    @Test
    fun everyStringThatNamesThePlaceSaysTheStore() {
        for (key in namesTheStore) {
            val value = english[key]
            assertTrue("$key is missing from English", value != null)
            assertTrue("$key does not say the store: $value", value!!.contains("store", ignoreCase = true))
        }
    }

    @Test
    fun everyStringThatNamesThePlaceSaysGudangInIndonesian() {
        for (key in namesTheStore) {
            val value = indonesian[key]
            assertTrue("$key is missing from Indonesian", value != null)
            assertTrue("$key does not say gudang: $value", value!!.contains("gudang", ignoreCase = true))
        }
    }

    @Test
    fun theCityAndTheMapAndTheAwayReportAllNameTheSamePlace() {
        // the four screens that disagreed: the map heading, the city's own row, the blocked line
        // and the away report. One word, whichever of them he is hearing.
        val city = english["city_storage"] ?: ""
        val map = english["map_header"] ?: ""
        val away = english["away_store"] ?: ""
        val blocked = english["blocked_store_full"] ?: ""
        for ((key, line) in listOf("city_storage" to city, "map_header" to map,
                                   "away_store" to away, "blocked_store_full" to blocked)) {
            assertTrue("$key does not say the store: $line", line.contains("store", ignoreCase = true))
        }
        val cityId = indonesian["city_storage"] ?: ""
        val awayId = indonesian["away_store"] ?: ""
        assertTrue("the Indonesian city row does not say gudang: $cityId", cityId.contains("gudang", ignoreCase = true))
        assertTrue("the Indonesian away report does not say gudang: $awayId", awayId.contains("gudang", ignoreCase = true))
    }
}
