package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.util.Locale

/**
 * The help screen has to keep up with the game, and it did not: it was written in round one and
 * corrected in round two, and five rounds of rows went in without a word of help.
 *
 * So this test does not read the help and nod. It renders every screen builder the game has, takes
 * every row that does something (a row with an action, a slider, or a field to type in), and checks
 * that HelpCoverage names the help line that describes it. A round that adds a row and does not
 * describe it fails here, with the row's own words, before it can reach a phone.
 *
 * The Options screen is the one screen that cannot be built without a phone, because it reads the
 * phone's own settings. Its rows are read out of the source of its branch instead, and a new row
 * there fails the same way.
 */
class HelpCoverageTest {

    private val calls = mutableListOf<Pair<Int, String>>()
    private val names = mutableMapOf<Int, String>()
    private val byName = mutableMapOf<String, Int>()

    private val now = 1_700_000_000_000L

    /** the words an Options action says, which are not rows on the screen */
    private val optionsNotRows = setOf(
        "music_now", "music_muted_now", "music_on_now",
        "effects_now", "sfx_muted_now", "sfx_on_now",
        "notifications_now_on", "notifications_now_off",
        "options_blocked_opening", "options_test_alert_blocked", "options_test_alert_sent",
        "options_silenced_test_alert"
    )

    @Before
    fun setUp() {
        PluralStrings.install()
        val strings = ScreensStrings.english()
        val ids = mutableMapOf<Int, String>()
        for (f in R.string::class.java.fields) {
            val v = strings[f.name] ?: continue
            val id = f.getInt(null)
            ids[id] = v
            names[id] = f.name
            byName[f.name] = id
        }
        // the same words the screens use, and a record of which string made each one, so a row can
        // be traced back to its own id rather than matched by its words
        Texts.installResolver { id, args ->
            val raw = ids[id] ?: ""
            val out = if (args.isEmpty()) raw else String.format(Locale.US, raw, *args)
            calls.add(id to out)
            out
        }
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    // ---- fixtures ------------------------------------------------------------------------------

    /** a round that has everything open and has sold a great deal, so every row a screen has is there */
    private fun lateState(): GameState {
        val s = GameState()
        s.gold = 1_000_000_000_000L
        s.storageCap = 1_000_000
        s.princessFavour = 10
        s.princessLastGiftDay = 0L
        s.estateLevel = 0
        s.estateLevelsBuilt = 0
        s.ascensions = 2
        s.chestsOpened = 3
        s.boostsUsed = 2
        for (loc in Data.locations) Engine.openLocation(s, loc.name)
        for (p in Data.products) {
            s.recipes.add(p.id)
            s.sold[p.id] = 1_000_000_000L
            s.produced[p.id] = 1_000_000_000L
            s.storage[p.id] = 40
        }
        s.storage[1] = 240
        s.storage[5] = 30
        s.lastSale = LastSale(listOf(1 to 10), 500L)
        s.freeSlots = 1
        s.autoRestart = true
        s.keepStoreClear = true
        s.boostSlots[0].boostId = "Salesman"
        s.boostSlots[0].startedAt = now - 60_000L
        s.boostSlots[0].expiresAt = now + 600_000L
        s.chestAt = now - 1_000L
        s.chestGold = 5_000L
        s.chestIndex = 3
        // one slot making something with automation behind it, one idle and short, one empty
        val lumber = s.loc("Lumberyard")
        lumber.slots.clear()
        lumber.slots += Slot(product = 1, start = now - 1_000L, durSec = 60, autoUntil = now + 540_000L, automationOwned = true)
        lumber.slots += Slot(product = 1)
        lumber.slots += Slot(product = -1)
        return s
    }

    private fun mapRowIds(s: GameState) = mapRows(s, now, act = { }, navigate = { })

    // ---- the check ---------------------------------------------------------------------------

    /**
     * The row ids a builder produced, in the order it produced them, with each interactive row's
     * own id: the last string that made its words and is not only a joiner.
     */
    private fun interactive(where: String, items: List<Item>): List<Pair<String, Int?>> {
        val out = mutableListOf<Pair<String, Int?>>()
        for (item in items) {
            if (item.action == null && item.adjustable == null && item.textInput == null) continue
            // Which string made this row: the one that explains the most of its words. A row filled
            // with numbers is explained almost entirely by its own line, a row that joins a good's
            // line to a rate by the good's line, and a row that is one sentence by that sentence.
            // Joiners are skipped, and the numbers inside a line are skipped with them.
            var owner = -1
            var best = -1.0
            for (j in calls.indices) {
                val (id, made) = calls[j]
                if (id in HelpCoverage.passThrough || made.isEmpty()) continue
                if (!item.text.contains(made)) continue
                val score = made.length.toDouble() / item.text.length
                if (score > best + 0.000001) {
                    owner = j
                    best = score
                } else if (score > best - 0.000001 && owner >= 0 && made.length > calls[owner].second.length) {
                    owner = j
                }
            }
            val id = if (owner < 0) null else calls[owner].first
            val name = if (id == null) "a row with no string of its own" else names[id]
            out.add("$where: $name | ${item.text}" to id)
        }
        return out
    }

    private fun renderAll(): Pair<MutableList<String>, MutableSet<Int>> {
        val problems = mutableListOf<String>()
        val used = mutableSetOf<Int>()
        val s = lateState()

        val screens = linkedMapOf<String, () -> List<Item>>(
            "map" to { mapRowIds(s) },
            "site" to { locationRows(s, "Lumberyard", now, act = { }, navigate = { }) },
            "picker" to { pickerRows(s, "Lumberyard", 0, act = { }, navigate = { }) },
            "boosts" to { boostRows(s, now, act = { }, navigate = { }) },
            "princess" to { princessRows(s, now, act = { }, navigate = { }) },
            "city" to { cityRows(s, act = { }, navigate = { }, setAmount = { }) },
            "sell pick" to { sellPickRows(s, navigate = { }, setAmount = { }) },
            "sell amount" to {
                sellAmountRows(s, 1, amount = { "10" }, setAmount = { }, act = { }, navigate = { })
            },
            "castle" to {
                castleRows(
                    s = s,
                    questCategory = "All",
                    ascendArmed = false,
                    act = { },
                    navigate = { },
                    selectCategory = { },
                    ascendTap = { },
                    ascendCancel = { }
                )
            },
            "estate" to { estateRows(s, act = { }, navigate = { }) },
            "codex" to { codexRows(s, CodexNav(), navigate = { }) },
            "codex find" to {
                codexRows(s, CodexNav(query = { "Log" }), navigate = { })
            },
            "restore" to {
                restoreRows(
                    s = s,
                    copies = listOf(Engine.DailyCopy(java.io.File("save-2026-12-20.json"), "2026-12-20", round = 3, gold = 500_000L, estateLevel = 4)),
                    armed = null,
                    locale = java.util.Locale.ENGLISH,
                    tap = { },
                    cancel = { },
                    navigate = { }
                )
            },
            "messages" to {
                Messages.clear()
                Messages.note("Sold 100 Logs for 1,000 gold.", "Sold 100 Logs for 1,000 gold.", now)
                messageRows(nudge = null, repeat = { }, navigate = { })
            },
            "statistics" to { statisticsRows(s, s.bestGold, s.playMillis, navigate = { }) },
            "help" to { helpRows(navigate = { }) }
        )

        for ((where, build) in screens) {
            calls.clear()
            val items = build()
            for ((text, id) in interactive(where, items)) {
                if (id == null) {
                    problems.add(text)
                    continue
                }
                used.add(id)
                if (HelpCoverage.helpFor(id) == null) {
                    problems.add("$where: ${names[id] ?: id} is a row the help does not describe: $text")
                }
            }
        }
        return problems to used
    }

    @Test
    fun everyRowThatDoesSomethingIsDescribedInTheHelp() {
        val (problems, _) = renderAll()
        assertEquals(
            "rows the help does not describe:\n" + problems.joinToString("\n"),
            0,
            problems.size
        )
    }

    @Test
    fun everyHelpLineTheTableNamesIsOnTheHelpScreen() {
        val help = helpRows(navigate = { }).joinToString(" | ") { it.text }
        for ((helpId, rows) in HelpCoverage.screenRows + HelpCoverage.optionsRows) {
            assertTrue(
                "${names[helpId]} is named by ${rows.size} rows and is not on the help screen",
                help.contains(Texts.s(helpId))
            )
        }
    }

    @Test
    fun everyHelpLineStillDescribesARowAScreenBuilds() {
        // the other direction: a help line whose screen has lost every row it described is a line
        // about a game that is gone
        val (_, used) = renderAll()
        val orphaned = HelpCoverage.screenRows
            .filter { (_, rows) -> rows.none { it in used } }
            .map { names[it.first] ?: it.first.toString() }
        assertEquals("the help describes screens with no rows left: $orphaned", 0, orphaned.size)
    }

    @Test
    fun aRowAddedToOptionsWithoutAHelpLineFails() {
        val source = File("src/main/java/com/instinct/craftingkingdom/MainActivity.kt").readText()
        val branch = source.substringAfter("is Screen.Options ->").substringBefore("MenuOrder.backFirst")
        // if the branch cannot be found, this test would pass by reading nothing at all, which is
        // the same silence that let the help go stale in the first place
        assertTrue("the Options branch could not be read out of MainActivity", branch.length > 1000)
        assertTrue("the Options branch was read but is not the Options branch", branch.contains("export_save"))
        val referenced = Regex("R\\.string\\.([A-Za-z0-9_]+)")
            .findAll(branch)
            .map { it.groupValues[1] }
            .toSet()
        val undescribed = referenced.filter { name ->
            if (name in optionsNotRows) return@filter false
            val id = byName[name] ?: return@filter false
            HelpCoverage.helpFor(id) == null
        }
        assertEquals("Options builds rows the help does not describe: $undescribed", 0, undescribed.size)
    }

    @Test
    fun theOptionsRowsTheTableNamesAreStillOnThatScreen() {
        val source = listOf("MainActivity.kt", "WatchStatus.kt", "WatchHeartbeat.kt", "Blocking.kt")
            .joinToString("\n") {
                File("src/main/java/com/instinct/craftingkingdom/$it").readText()
            }
        val missing = HelpCoverage.optionsRows
            .flatMap { (_, rows) -> rows }
            .filter { id -> !source.contains("R.string.${names[id]}") }
            .map { names[it] ?: it.toString() }
        assertEquals("the help describes Options rows that are gone: $missing", 0, missing.size)
    }

    @Test
    fun everyHelpLineIsStillShortEnoughToHear() {
        for (item in helpRows(navigate = { })) {
            val words = item.text.split(" ").count { it.isNotBlank() }
            assertTrue("${item.text} is $words words", words <= 45)
        }
    }

    @Test
    fun theHelpStillDescribesWhatEachScreenHolds() {
        val all = helpRows(navigate = { }).joinToString(" | ") { it.text }
        for (key in listOf(
            R.string.help_screen_map,
            R.string.help_screen_options,
            R.string.help_screen_city,
            R.string.help_screen_castle,
            R.string.help_screen_boosts,
            R.string.help_screen_princess,
            R.string.help_screen_estate,
            R.string.help_screen_site,
            R.string.help_screen_picker,
            R.string.help_screen_codex,
            R.string.help_screen_statistics,
            R.string.help_screen_help
        )) {
            assertTrue("a screen is missing: ${Texts.s(key)}", all.contains(Texts.s(key)))
        }
        // the ten things five rounds added, each named in his own words
        for (line in listOf(
            "restart", "store clear", "estate is waiting", "watcher", "blocking", "test alert",
            "store fills", "finds a good", "stopped the factory"
        )) {
            assertTrue("the help never says \"$line\": $all", all.contains(line, ignoreCase = true))
        }
        assertNotNull(helpRows(navigate = { }).firstOrNull())
    }
}
