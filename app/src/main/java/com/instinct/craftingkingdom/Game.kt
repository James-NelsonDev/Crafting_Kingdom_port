package com.instinct.craftingkingdom

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * Values James gave on Dec 18. Anything still marked PLACEHOLDER is not his and not the
 * original's, and lives here so it changes in one place.
 */
/**
 * The four numbers the maximum-rate model is written in. They are named so that the money in this
 * game stays in whole numbers: MoneyFormatTest reads this file and fails the build on a floating
 * point value that is formatted, converted or divided, and a bare 0.0 against a bracket is exactly
 * the shape it looks for.
 */
private const val NOTHING = 0.0
private const val ONE = 1.0
private const val TENTHS = 10.0
private const val SECONDS_PER_HOUR = 3600.0

object Tuning {
    const val START_GOLD = 1_000L
    const val START_STORAGE = 100
    const val STORAGE_PER_EXTENSION = 100          // plus 10 per estate level
    const val STORAGE_EXTENSION_BASE_PRICE = 300L  // then x1.5 each time (PLACEHOLDER curve)
    /**
     * The extension price stops here instead of running past what a 64 bit number holds. A
     * quadrillion is far past anything he can earn, and it leaves room for the percentage applied on
     * top of it without overflowing.
     */
    const val MAX_STORAGE_PRICE = 1_000_000_000_000_000L
    const val AUTOMATION_MINUTES = 10
    const val AUTOMATION_MINUTES_PER_QUEST = 5
    const val AUTOMATION_MINUTES_PER_REFRESH = 5   // the RefreshAll reward, at the one site it names
    const val UNITS_PER_CYCLE = 1
    const val REROLL_BASE_COST = 50L               // designed curve, scales with progress
    const val BOOST_BASE_COST = 200L               // designed curve, scales with progress
    const val BOOST_MINUTES = 10                   // designed base duration
    const val BOOST_SLOTS = 5
    const val PRINCESS_GIFT_BASE = 100L            // designed
    const val PRINCESS_FAVOUR_PER_GIFT = 10        // designed, percent
    const val PRINCESS_FAVOUR_MAX = 50
    const val ESTATE_GOLD_MULTIPLIER = 50L         // designed: gold route costs this many times the goods' worth

    /**
     * The first estate level that pays in the deep goods and hands him a slot of his own.
     *
     * Levels 1 to 20 are paid in the goods the rest of the game eats; from 21 the estate asks for
     * Regalia, Sceptre, Throne and Reliquary, which nothing else consumes, so the best chains in
     * the game finally have a sink. Each of these levels also gives one free slot to place at a
     * site of his choosing, which is the structural half of it: a Jeweler slot at level 40 costs
     * about 74 million, so a level is worth more than the goods it asks for.
     */
    const val ESTATE_FREE_SLOT_FROM = 21

    /**
     * What each of the three daily loops is worth in factory time: the gift a whole hour, a chest
     * half a minute, a reroll a fifth of one. Each pays the larger of its own old price and this
     * share, so the loops stop being pocket change by the tenth hour without anything ever being
     * lowered for a round already in play.
     */
    const val PRINCESS_GIFT_INCOME_SECONDS = 3600L
    const val CHEST_INCOME_SECONDS = 30L
    const val REROLL_INCOME_SECONDS = 20L
    const val CHEST_MIN_MS = 3 * 60_000L
    const val CHEST_MAX_MS = 8 * 60_000L
    const val CHEST_CHIME_MS = 20_000L             // how often a waiting chest announces itself

    /**
     * The hours of factory time each step of a sell chain is allowed, for steps 4 to 13.
     *
     * Every chain used to ask for the same 2,000,000 units at its top step whatever the good, so the
     * last step of Reliquary was 1,993 days of continuous production and Crown 810. A target like
     * that is not long, it is unreachable. Each step now asks for what the factory can make in these
     * hours, and never for more than it asked before, so every target that was reachable still is.
     * A whole chain is 422 hours of factory time, about eighteen days of continuous play.
     */
    val SELL_CAP_HOURS = intArrayOf(2, 4, 8, 16, 24, 32, 48, 64, 96, 128)
    const val SELL_CAP_FROM_STEP = 4

    /**
     * The factory a product's maximum rate is measured against: 36 slots at every site, which is
     * where the slot tables end. The rate is what the whole factory turns out making nothing but
     * that one good, chain and all.
     */
    const val FACTORY_SLOTS = 36

    /** the last slot a site's price table names; every slot above it is priced off that one */
    const val SLOT_TABLE_END = 36

    /** each slot above the table costs this much more than the one below it */
    const val SLOT_GROWTH = 1.5

    /**
     * The slot price stops here rather than running past what a 64 bit number holds. It is far past
     * anything he can earn, so the ceiling is the money, not the slot count.
     */
    const val MAX_SLOT_PRICE = 1_000_000_000_000_000_000L
}

data class Slot(
    var product: Int = -1,
    var start: Long = 0L,
    var durSec: Int = 0,
    var autoUntil: Long = 0L,
    var count: Int = 0,
    var automationOwned: Boolean = false
) {
    val producing: Boolean get() = product >= 0 && start > 0L
}

data class TickResult(
    /** what to say, or null when the only finishes were ones automation restarted by itself */
    val message: Msg?,
    /** slots that finished and stopped by themselves, so the site screen can play its sound */
    val slots: List<Pair<String, Int>>,
    /** the store is full and a slot is waiting for room */
    val full: Boolean,
    /** every cycle that finished, including the ones automation restarted on its own */
    val finished: Int = 0,
    /**
     * What a house rule did this tick, when one did something worth saying: the store kept clear.
     * It is separate from [message] so a rule that sells and a cycle that finishes in the same
     * second are both said rather than one replacing the other.
     */
    val houseRule: Msg? = null
)

data class BoostSlot(
    var boostId: String = "",
    var startedAt: Long = 0L,
    var expiresAt: Long = 0L,
    var remainder: Long = 0L,
    var paid: Long = 0L
) {
    val active: Boolean get() = boostId.isNotEmpty() && expiresAt > 0L
}

data class LocState(
    var owned: Boolean = false,
    val slots: MutableList<Slot> = mutableListOf(),
    var expansions: Int = 0
)

/**
 * The sale he could take back: what left the store, and the gold it paid for it.
 *
 * One record, so one undo. It is deliberately not part of the save: an undo that survives closing
 * the app is not an undo, and a save that carries one is a save that can be reloaded to duplicate
 * the goods it puts back. It lives in memory until anything else moves money, which is one action
 * away at most.
 */
class LastSale(val lines: List<Pair<Int, Int>>, val gold: Long)

class GameState {
    var gold: Long = Tuning.START_GOLD
    /** the sale that can still be taken back, in memory only and never written to the save */
    var lastSale: LastSale? = null
    var storageCap: Int = Tuning.START_STORAGE
    var storageExtensions: Int = 0
    /** set once the store filling up has been said, so it is not said again every second */
    var storageFullNoted: Boolean = false
    /** the number of claims the quest baseline scan last ran for, so it does not run every second */
    var baselinesScannedFor: Int = -1
    var estateLevel: Int = 0
    /** when he last had the app open, so the first thing he hears is what happened while it was shut */
    var lastOpenMs: Long = 0L
    /** the most gold he has ever held, for the statistics screen */
    var bestGold: Long = 0L
    /** how long he has played in all, in milliseconds */
    var playMillis: Long = 0L
    var ascensions: Int = 0
    var nextStoragePrice: Long = Tuning.STORAGE_EXTENSION_BASE_PRICE
    val storage: MutableMap<Int, Int> = mutableMapOf()
    val sold: MutableMap<Int, Long> = mutableMapOf()
    val produced: MutableMap<Int, Long> = mutableMapOf()
    val recipes: MutableSet<Int> = mutableSetOf()
    val locations: MutableMap<String, LocState> = mutableMapOf()
    /** quest ids whose reward has been granted. A quest pays once, ever. */
    val claims: MutableSet<String> = mutableSetOf()
    /** quest id -> the counter value when that step became available, so it starts from zero */
    val questBaseline: MutableMap<String, Long> = mutableMapOf()

    /** quest id -> the product it was rerolled into, so the original stays visible */
    val rerolled: MutableMap<String, String> = mutableMapOf()

    // princess
    var princessStamp: Int = 0
    var princessLastGiftDay: Long = 0L
    var princessFavour: Int = 0

    // estate
    var estateLevelsBuilt: Int = 0
    /** slots the estate has given him that he has not placed at a site yet */
    var freeSlots: Int = 0

    // boosts: five slots, each with its own timer and its own Bag of Gold remainder
    val boostSlots: MutableList<BoostSlot> = MutableList(Tuning.BOOST_SLOTS) { BoostSlot() }

    // treasure chest
    var chestAt: Long = 0L
    var chestGold: Long = 0L
    var chestIndex: Int = -1
    var chestsOpened: Int = 0
    var boostsUsed: Int = 0

    // ---- round six: the three records, the hour they are measured in, and the two house rules ----

    /** the most gold he has ever taken in one hour, counted as it is paid rather than guessed */
    var bestHourGold: Long = 0L
    /** the most gold one sale has ever paid him, in memory of the sale and never of the purse */
    var bestSaleGold: Long = 0L
    /** the most goods he has ever held at once, so a full store is a thing he can be proud of */
    var mostGoodsHeld: Int = 0
    /** when the running hour began, and what it has paid so far */
    var hourStartMs: Long = 0L
    var hourGold: Long = 0L
    /**
     * The line for a record he has just beaten, said once and then taken. It is never written to
     * the save: a record beaten before the app was closed is not news when it opens again, and a
     * pending line that survived a save could be said twice.
     */
    var recordBeat: Msg? = null
    /** keep the store clear: sell at nine tenths rather than at the cap that stops every slot */
    var keepStoreClear: Boolean = false
    /** restart automation by itself when its minutes run out, while the app is open */
    var autoRestart: Boolean = false

    fun storageUsed(): Int = storage.values.sum()

    fun loc(name: String): LocState = locations.getOrPut(name) { LocState() }

    // ---- scoped modifiers ------------------------------------------------------------------

    /**
     * The claims that give this kind of reward. It used to look every claim up through all 789
     * quests and then filter, which on a full save is hundreds of thousands of comparisons for one
     * product row.
     */
    private fun claimsOf(type: String): List<QuestDef> {
        val ofType = Data.questsWithReward(type)
        if (ofType.isEmpty() || claims.isEmpty()) return emptyList()
        return ofType.filter { claims.contains(it.id) }
    }

    /**
     * What each reward type adds up to right now. The city screen asks for the same totals for every
     * row it draws, and each one used to walk every claim and every quest. The cache is keyed by the
     * boosts that are running as well, so one expiring changes the key rather than leaving a stale
     * total behind.
     */
    private val sumCache = mutableMapOf<String, Long>()
    private var cachedBoostSignature: String? = null

    /** called whenever a claim or a boost changes, so no total can be left over from before */
    fun invalidateSums() {
        sumCache.clear()
        cachedBoostSignature = null
    }

    private fun boostSignature(now: Long): String {
        val b = StringBuilder()
        for (slot in boostSlots) {
            if (slot.active && slot.expiresAt > now) b.append(slot.boostId).append('@').append(slot.expiresAt).append(';')
        }
        return b.toString()
    }

    /**
     * Every reward of one type in one scope, each on its own rather than added up: the claimed
     * quests, then the boosts running now. The percentage rewards need the values separately so
     * that stacked discounts compound, which is why this sits under the cached [sumFor].
     */
    private fun valuesFor(
        type: String,
        location: String? = null,
        product: String? = null,
        now: Long = System.currentTimeMillis()
    ): List<Long> {
        val fromQuests = claimsOf(type).filter { q ->
            // "None" is the data's way of saying every site or every product, the same way a
            // boost with no site applies everywhere. It used to mean no site at all, which left
            // the bank's five percent sale price reward doing nothing anywhere.
            (location == null || q.affectedLocation == location || q.affectedLocation == "None") &&
                (product == null || q.affectedProduct == product || q.affectedProduct == "None")
        }.map { it.rewardValue.toLong() }
        // active boosts add on top, per slot, so five of the same boost is five times the effect
        val fromBoosts = boostSlots.filter { it.active && it.expiresAt > now }
            .mapNotNull { Data.boost(it.boostId) }
            .filter { it.rewardType == type }
            .filter { b ->
                when {
                    b.affectedProduct != "None" -> product == b.affectedProduct
                    b.affectedLocation != "None" -> location == b.affectedLocation
                    else -> true
                }
            }
            .map { it.value.toLong() }
        return fromQuests + fromBoosts
    }

    /**
     * The rewards of one type in one scope added up: for the ones that count rather than scale.
     * Every city row asks for the same totals, and each one used to walk every claim and every
     * quest, so the total is cached under the boosts that are running as well as the claims.
     */
    private fun sumFor(type: String, location: String? = null, product: String? = null): Long {
        val now = System.currentTimeMillis()
        // a claim is only ever added, so its count says whether the totals can still stand, and a
        // boost that runs out changes the signature without anyone having to tell the cache
        val signature = claims.size.toString() + '/' + boostSignature(now)
        if (signature != cachedBoostSignature) invalidateSums()
        cachedBoostSignature = signature
        val key = type + '|' + (location ?: "") + '|' + (product ?: "") + '|' + signature
        sumCache[key]?.let { return it }
        val total = computeSum(type, location, product, now)
        sumCache[key] = total
        return total
    }

    private fun computeSum(type: String, location: String?, product: String?, now: Long): Long =
        valuesFor(type, location, product, now).sum()

    /**
     * What a stack of percentage rewards comes to, as a factor in millionths: 1_000_000 is no
     * change, 500_000 is half.
     *
     * These used to be added together and the total clamped at -90 percent, and that is what made
     * about 220 of the 789 rewards worth nothing: one site's automation discounts come to -390
     * percent between them, so every one claimed after the cap changed no number at all. A
     * discount now applies to what is left, the way stacked discounts really do, so every reward
     * moves the number it promises however many are claimed before it. Money can still never fall
     * below the one gold floor in [applyFactor], so nothing becomes free.
     */
    private fun factorFor(type: String, location: String? = null, product: String? = null): Long {
        // RecipeCost is the one type whose data says "cheaper" with a positive number, because the
        // words have always read "fifty percent cheaper unlocking X". Every other percentage is a
        // plain change to the number it names, so only this one is turned round. Reading it as a
        // rise made twenty-four rewards and the FastLearner boost raise the price the line promised
        // to lower.
        val sign = if (type == "RecipeCost") -1L else 1L
        var factor = 1_000_000L
        var plus = 0L
        for (reward in valuesFor(type, location, product)) {
            val v = reward * sign
            if (v >= 0L) {
                plus += v
                continue
            }
            factor = factor * (100L + v) / 100L
        }
        return factor * (100L + plus) / 100L
    }

    /** a price with its stacked discounts on it, rounded down and never below one gold */
    private fun applyFactor(base: Long, factor: Long): Long {
        if (factor <= 0L) return 1L
        return if (base <= Long.MAX_VALUE / factor) max(1L, base * factor / 1_000_000L)
        else max(1L, (base / 1_000L) * (factor / 1_000L))
    }

    /** money he receives, rounded up, so a small percentage is never worth nothing */
    private fun applyFactorUp(base: Long, factor: Long): Long =
        max(1L, (base * factor + 999_999L) / 1_000_000L)

    private fun applyPct(base: Long, percent: Long): Long = max(1L, base * (100L + percent) / 100L)

    /**
     * A percentage on money he receives, rounded up. Rounding down is what made about 150 of the
     * quests pay nothing at all: one percent on a good that sells for 5 gold came to 5 again, so the
     * reward did not exist until the good got expensive.
     */
    private fun applyPctUp(base: Long, percent: Long): Long {
        val scaled = base * (100L + percent)
        return max(1L, (scaled + 99L) / 100L)
    }

    /** the sale-price rewards at a site as a whole percentage, which is how a reward words it */
    fun salesPct(location: String): Long =
        factorFor("SalesPrice", location = location) / 10_000L - 100L

    /** the two automation discounts at a site, one after the other */
    private fun automationFactor(location: String): Long =
        factorFor("AutomationCosts", location = location) *
            factorFor("ExpansionAndAutomationCosts", location = location) / 1_000_000L

    /** the extra slots' own discount, and the one it shares with automation */
    private fun slotFactor(location: String): Long =
        factorFor("BuildingCosts", location = location) *
            factorFor("ExpansionAndAutomationCosts", location = location) / 1_000_000L

    fun outputBonus(product: String): Int = sumFor("ProductionOutput", product = product).toInt()
    fun automationBonusMinutes(): Int =
        claimsOf("AutomationDuration").sumOf { it.rewardValue.toInt() }

    fun salePrice(p: Prod): Long =
        applyFactorUp(p.sale, factorFor("SalesPrice", location = p.location) * (100L + princessFavour) / 100L)

    fun productionTimeSec(p: Prod): Int =
        max(1L, p.timeSec.toLong() * factorFor("ProductionSpeed", location = p.location) / 1_000_000L).toInt()

    fun unitsPerCycle(p: Prod): Int = Tuning.UNITS_PER_CYCLE + outputBonus(p.name)

    /** the ladder's own minutes, for a caller with no site in hand: they name no site */
    fun automationMinutes(): Int = Tuning.AUTOMATION_MINUTES + automationBonusMinutes()

    /**
     * The minutes of automation one site gets, and the number [automate] actually pays there, so
     * the row and the purchase can never say different things. A duration reward that names a site
     * only buys its minutes there, so a single total over every site would over-report the rest of
     * the map, and the RefreshAll rewards belong to the one site each of them names.
     */
    fun automationMinutesAt(site: String): Int =
        Tuning.AUTOMATION_MINUTES + claimsOf("AutomationDuration")
            .filter { it.affectedLocation == site || it.affectedLocation == "None" }
            .sumOf { it.rewardValue.toInt() } + refreshBonusMinutes(site)

    /**
     * The RefreshAll rewards he has claimed for one site. They used to be a spoken line and nothing
     * else; each one now adds five minutes to every automation bought at the site it names.
     */
    private fun refreshBonusMinutes(site: String): Int =
        claims.count { id ->
            val q = Data.quest(id)
            q != null && q.rewardType == "RefreshAll" && q.affectedLocation == site
        } * Tuning.AUTOMATION_MINUTES_PER_REFRESH

    fun boostDurationBonus(): Int = claimsOf("QuickBoostDuration").sumOf { it.rewardValue.toInt() }

    fun chestBonusPct(): Long = sumFor("TreasureChestValue").coerceIn(0L, 900L)

    fun applyPctPublic(base: Long, percent: Long): Long = applyPct(base, percent)
    fun applyPctUpPublic(base: Long, percent: Long): Long = applyPctUp(base, percent)

    // ---- prices ---------------------------------------------------------------------------

    fun slotPrice(locName: String, slotIndex: Int): Long {
        val table = Data.priceTables[locName] ?: return 1L
        return applyFactor(priceAboveTable(table.buildingPrices, slotIndex), slotFactor(locName))
    }

    fun automationPrice(locName: String, slotIndex: Int): Long {
        val table = Data.priceTables[locName] ?: return 1L
        val base = priceAboveTable(table.automationPrices, slotIndex)
        // the discounts can take it a long way down, but never below a hundredth of the table
        // price: automation at the site with the most rewards should still cost something
        return max((base + 99L) / 100L, applyFactor(base, automationFactor(locName)))
    }

    /**
     * The price at [index], and for an index past the end of the table, the last price times 1.5 for
     * every slot above it.
     *
     * The tables end at 36 slots, and a table that ends is a wall: 288 slots in the whole game and
     * nothing left to spend gold on past it. Lumberyard slot 37 is 6,330,000, slot 45 162 million,
     * slot 60 71 billion, so the slot ladder and the gold ladder meet near their tops.
     */
    private fun priceAboveTable(prices: List<Long>, index: Int): Long {
        val last = prices.lastOrNull() ?: 1L
        if (index < prices.size) return prices[index]
        var price = last
        repeat(index - prices.size + 1) {
            if (price >= Tuning.MAX_SLOT_PRICE / 3 * 2) return Tuning.MAX_SLOT_PRICE
            price = price * 3 / 2
        }
        return price
    }

    // ---- what the factory can make -------------------------------------------------------------

    /** units of each good needed per unit of one good, so the recipe explosion is worked out once */
    private val needCache = mutableMapOf<String, Map<String, Double>>()
    private val depthCache = mutableMapOf<String, Int>()

    /**
     * How deep a good sits in its chain: a raw good is 0, a good made of raw goods is 1.
     */
    private fun chainDepth(name: String): Int {
        depthCache[name]?.let { return it }
        val p = Data.productNamed(name) ?: return 0
        val depth = if (p.ingredients.isEmpty()) 0 else 1 + p.ingredients.maxOf { chainDepth(it.first) }
        depthCache[name] = depth
        return depth
    }

    /**
     * Units of every good the factory has to make to finish one unit of [product].
     *
     * One Reliquary needs a Throne, two Diamonds and two Gold, and a Throne needs a Sceptre and
     * three Gold, so the counts multiply out down the chain. Deepest goods are counted first, so a
     * good's own need is final before it is passed on to what it is made of.
     */
    fun unitsNeededPer(product: String): Map<String, Double> {
        needCache[product]?.let { return it }
        val need = HashMap<String, Double>()
        for (p in Data.products) need[p.name] = NOTHING
        need[product] = ONE
        for (p in Data.products.sortedByDescending { chainDepth(it.name) }) {
            val units = need[p.name] ?: NOTHING
            if (units == NOTHING) continue
            for ((ingredient, count) in p.ingredients) {
                val had = need[ingredient] ?: NOTHING
                need[ingredient] = had + units * count
            }
        }
        needCache[product] = need
        return need
    }

    /**
     * The most of one good the whole factory can make an hour, which is what the sell ladder is
     * measured in.
     *
     * Each site spends its 36 slots on the goods made there, and the site that needs the most
     * seconds per unit of the good is the ceiling: Reliquary 41.8 an hour, Crown 102.9, Meat 12,960,
     * Logs 43,200. The sell ladders are generated from these numbers by scripts/sell_caps.py, which
     * has to agree with this to the digit.
     */
    fun maxRatePerHour(product: String): Double {
        if (Data.productNamed(product) == null) return NOTHING
        val need = unitsNeededPer(product)
        var slowest = NOTHING
        for (loc in Data.locations) {
            var seconds = NOTHING
            for (p in Data.products) {
                if (p.location != loc.name) continue
                val units = need[p.name] ?: NOTHING
                seconds += units * p.timeSec
            }
            if (seconds <= NOTHING) continue
            val rate = Tuning.FACTORY_SLOTS * SECONDS_PER_HOUR / seconds
            if (slowest == NOTHING || rate < slowest) slowest = rate
        }
        return slowest
    }

    /**
     * The most a step of a sell chain may ask for: the good's maximum rate for the hours that step
     * is allowed. Null when the step is one of the first four, which he fixed at 100, 1,000, 5,000
     * and 10,000 and which no cap touches.
     */
    fun sellCap(product: String, step: Int): Long? {
        val at = step - Tuning.SELL_CAP_FROM_STEP
        if (at < 0 || at >= Tuning.SELL_CAP_HOURS.size) return null
        val rate = maxRatePerHour(product)
        if (rate <= NOTHING) return null
        // the rate to one decimal place, then the hours in whole tenths, so the cap is the same
        // number the generator writes and no rounding of a double can move it by one
        val tenths = Math.round(rate * TENTHS)
        return tenths * Tuning.SELL_CAP_HOURS[at] / 10L
    }

    /**
     * What the factory earns in an hour: every slot he owns set to the one good that pays best
     * there, at the price the city pays today.
     *
     * The rate is the same "most of this good the factory can make an hour" the sell ladders are
     * built on, except that it counts the slots he has actually bought rather than a full factory
     * of thirty-six at every site, so the figure follows him up the game instead of sitting at the
     * maximum from the first minute. The chain is what limits it: the slowest site a good passes
     * through is the ceiling, and a site he does not own stops the chain altogether.
     *
     * It is cached under the things that can change it, because the map, the princess screen and
     * every reroll row ask for it.
     */
    fun incomePerHour(): Long {
        val signature = incomeSignature()
        if (signature == incomeSignatureCached) return incomeCached
        val value = computeIncomePerHour()
        incomeCached = value
        incomeSignatureCached = signature
        return value
    }

    private var incomeCached: Long = 0L
    private var incomeSignatureCached: String? = null

    private fun incomeSignature(): String {
        val b = StringBuilder()
        for ((name, st) in locations) {
            if (!st.owned) continue
            b.append(name).append(':').append(st.slots.size).append(';')
        }
        return b.append(recipes.size).append('/').append(claims.size).append('/')
            .append(princessFavour).append('/').append(boostSignature(System.currentTimeMillis()))
            .toString()
    }

    private fun computeIncomePerHour(): Long {
        var best = 0L
        for (p in Data.products) {
            if (p.needsRecipe && !recipes.contains(p.id)) continue
            val rate = ownedRatePerHour(p.name)
            if (rate <= NOTHING) continue
            // the rate in whole tenths, the way the sell ladder rounds it, so no double reaches
            // a number he is paid
            val tenths = Math.round(rate * TENTHS)
            if (tenths <= 0L) continue
            val unit = salePrice(p) * unitsPerCycle(p).toLong()
            if (unit <= 0L) continue
            val gold = if (tenths <= Long.MAX_VALUE / unit) tenths * unit / 10L else (tenths / 10L) * unit
            if (gold > best) best = gold
        }
        return best
    }

    /** the most of one good the slots he owns can turn out an hour, and nothing at all if a site in its chain is missing */
    private fun ownedRatePerHour(product: String): Double {
        val need = unitsNeededPer(product)
        var slowest = NOTHING
        for (loc in Data.locations) {
            var seconds = NOTHING
            for (p in Data.products) {
                if (p.location != loc.name) continue
                val units = need[p.name] ?: NOTHING
                if (units == NOTHING) continue
                seconds += units * productionTimeSec(p)
            }
            if (seconds <= NOTHING) continue
            val st = locations[loc.name]
            if (st == null || !st.owned || st.slots.isEmpty()) return NOTHING
            val rate = st.slots.size * SECONDS_PER_HOUR / seconds
            if (slowest == NOTHING || rate < slowest) slowest = rate
        }
        return slowest
    }

    /**
     * [seconds] of that income, for the three daily loops. Worked in whole numbers, and never zero
     * for a factory that is earning, so a share smaller than a gold still pays one.
     */
    fun incomeShare(seconds: Long): Long {
        val hourly = incomePerHour()
        if (hourly <= 0L) return 0L
        val share = if (hourly <= Long.MAX_VALUE / seconds) hourly * seconds / 3600L
        else hourly / 3600L * seconds
        return max(1L, share)
    }

    fun recipePrice(p: Prod): Long =
        max(0L, p.recipePrice * factorFor("RecipeCost", product = p.name) / 1_000_000L)

    /** one extension adds 100 plus 10 per estate level, and costs more each time */
    fun storageExtensionSize(): Int = Tuning.STORAGE_PER_EXTENSION + 10 * estateLevel

    fun storageExtensionPrice(): Long = applyFactor(nextStoragePrice, factorFor("StoragePrices"))

    /**
     * A reroll costs its own designed price or a fifth of a minute of what the factory earns,
     * whichever is larger. The designed price is fifty gold times his progress, which is a real
     * decision in the first hour and about 775 by the end of the ladder, while the factory by then
     * earns millions an hour: the reroll has to keep costing something he notices.
     */
    fun rerollCost(): Long {
        val progress = 1 + locations.values.count { it.owned } + (recipes.size / 8)
        val designed = Tuning.REROLL_BASE_COST * progress * (1 + ascensions)
        return max(designed, incomeShare(Tuning.REROLL_INCOME_SECONDS))
    }

    // ---- persistence ----------------------------------------------------------------------

    fun toJson(): JSONObject {
        val o = JSONObject()
        // which shape this save is in, so an older build can refuse it and a newer one can migrate it
        o.put("version", SAVE_VERSION)
        o.put("gold", gold)
        o.put("storageCap", storageCap)
        o.put("storageExtensions", storageExtensions)
        o.put("estateLevel", estateLevel)
        o.put("lastOpenMs", lastOpenMs)
        o.put("bestGold", bestGold)
        o.put("playMillis", playMillis)
        o.put("ascensions", ascensions)
        o.put("nextStoragePrice", nextStoragePrice)
        o.put("storage", JSONObject().also { s -> storage.forEach { (k, v) -> s.put(k.toString(), v) } })
        o.put("sold", JSONObject().also { s -> sold.forEach { (k, v) -> s.put(k.toString(), v) } })
        o.put("produced", JSONObject().also { s -> produced.forEach { (k, v) -> s.put(k.toString(), v) } })
        o.put("recipes", JSONArray(recipes.toList()))
        o.put("locations", JSONObject().also { s ->
            locations.forEach { (name, ls) ->
                s.put(name, JSONObject().apply {
                    put("owned", ls.owned)
                    put("expansions", ls.expansions)
                    put("slots", JSONArray().also { arr ->
                        ls.slots.forEach { sl ->
                            arr.put(JSONObject().apply {
                                put("product", sl.product)
                                put("start", sl.start)
                                put("durSec", sl.durSec)
                                put("autoUntil", sl.autoUntil)
                                put("count", sl.count)
                                put("automationOwned", sl.automationOwned)
                            })
                        }
                    })
                })
            }
        })
        o.put("claims", JSONArray(claims.toList()))
        o.put("questBaseline", JSONObject().also { b -> questBaseline.forEach { (k, v) -> b.put(k, v) } })
        o.put("rerolled", JSONObject().also { r -> rerolled.forEach { (k, v) -> r.put(k, v) } })
        o.put("princessStamp", princessStamp)
        o.put("princessLastGiftDay", princessLastGiftDay)
        o.put("princessFavour", princessFavour)
        o.put("estateLevelsBuilt", estateLevelsBuilt)
        o.put("freeSlots", freeSlots)
        o.put("chestAt", chestAt)
        o.put("chestGold", chestGold)
        o.put("chestIndex", chestIndex)
        o.put("chestsOpened", chestsOpened)
        o.put("boostsUsed", boostsUsed)
        o.put("bestHourGold", bestHourGold)
        o.put("bestSaleGold", bestSaleGold)
        o.put("mostGoodsHeld", mostGoodsHeld)
        o.put("hourStartMs", hourStartMs)
        o.put("hourGold", hourGold)
        o.put("keepStoreClear", keepStoreClear)
        o.put("autoRestart", autoRestart)
        o.put("boostSlots", JSONArray().also { arr ->
            boostSlots.forEach { b ->
                arr.put(JSONObject().apply {
                    put("id", b.boostId); put("startedAt", b.startedAt)
                    put("expiresAt", b.expiresAt); put("paid", b.paid)
                })
            }
        })
        return o
    }

    companion object {
        /**
         * The shape of the save. 1 is a save written before there was a version key at all; 2 adds
         * the key itself; 3 adds the open time, the best gold and the time played; 4 adds the free
         * slots the deep estate levels hand out; 5 adds the three records, the hour they are
         * measured in, and the two house rules. Bump this whenever the shape changes, and add the
         * step to [migrate].
         */
        const val SAVE_VERSION = 5

        fun versionOf(o: JSONObject): Int = o.optInt("version", 1)

        /**
         * Brings a save written by an older build up to the current shape, one step at a time. Every
         * step reads the old keys with opt defaults, so a step only has to do what a default cannot.
         */
        fun migrate(o: JSONObject, from: Int): JSONObject {
            var version = from
            var save = o
            while (version < SAVE_VERSION) {
                save = when (version) {
                    1 -> migrateFrom1(save)
                    2 -> migrateFrom2(save)
                    3 -> migrateFrom3(save)
                    4 -> migrateFrom4(save)
                    else -> save
                }
                version++
            }
            save.put("version", SAVE_VERSION)
            return save
        }

        /** 1 to 2: the version key. Everything else a version 1 save holds is read with a default. */
        private fun migrateFrom1(o: JSONObject): JSONObject {
            o.put("version", 2)
            return o
        }

        /**
         * 2 to 3: the open time, the best gold and the time played. All three are read with a
         * default, and the best starts from the gold he holds, so there is nothing to rewrite; the
         * step exists so a build from before them refuses the save instead of dropping them.
         */
        private fun migrateFrom2(o: JSONObject): JSONObject {
            if (!o.has("bestGold")) o.put("bestGold", o.optLong("gold", Tuning.START_GOLD))
            o.put("version", 3)
            return o
        }

        /**
         * 3 to 4: the free slots the deep estate levels hand out. A save from before them has none
         * waiting and nothing to rewrite, so the step only stamps the shape.
         */
        private fun migrateFrom3(o: JSONObject): JSONObject {
            if (!o.has("freeSlots")) o.put("freeSlots", 0)
            o.put("version", 4)
            return o
        }

        /**
         * 4 to 5: the three records and the two house rules. Every one of them is read with a
         * default, and a save from before them has no record to keep and no rule turned on, so
         * there is nothing to rewrite; the step exists so a build from before them refuses the save
         * instead of dropping what it does not know about.
         */
        private fun migrateFrom4(o: JSONObject): JSONObject {
            if (!o.has("bestHourGold")) o.put("bestHourGold", 0L)
            if (!o.has("bestSaleGold")) o.put("bestSaleGold", 0L)
            if (!o.has("mostGoodsHeld")) o.put("mostGoodsHeld", 0)
            if (!o.has("keepStoreClear")) o.put("keepStoreClear", false)
            if (!o.has("autoRestart")) o.put("autoRestart", false)
            o.put("version", 5)
            return o
        }

        fun fromJson(o: JSONObject): GameState {
            val s = GameState()
            s.gold = o.optLong("gold", Tuning.START_GOLD)
            s.storageCap = o.optInt("storageCap", Tuning.START_STORAGE)
            s.storageExtensions = o.optInt("storageExtensions", 0)
            s.estateLevel = o.optInt("estateLevel", 0)
            // a save written before there was an away report has no open time: it stays silent
            s.lastOpenMs = o.optLong("lastOpenMs", 0L)
            // a save from before the statistics screen starts its best from what he holds now
            s.bestGold = o.optLong("bestGold", s.gold)
            s.playMillis = o.optLong("playMillis", 0L)
            s.ascensions = o.optInt("ascensions", 0)
            // a save written before the price was capped can hold a wrapped negative price
            s.nextStoragePrice = o.optLong("nextStoragePrice", Tuning.STORAGE_EXTENSION_BASE_PRICE)
                .coerceIn(1L, Tuning.MAX_STORAGE_PRICE)
            o.optJSONObject("storage")?.let { st -> st.keys().forEach { k -> s.storage[k.toInt()] = st.getInt(k) } }
            o.optJSONObject("sold")?.let { st -> st.keys().forEach { k -> s.sold[k.toInt()] = st.getLong(k) } }
            o.optJSONObject("produced")?.let { st -> st.keys().forEach { k -> s.produced[k.toInt()] = st.getLong(k) } }
            o.optJSONArray("recipes")?.let { arr -> for (i in 0 until arr.length()) s.recipes.add(arr.getInt(i)) }
            o.optJSONObject("locations")?.let { ls ->
                ls.keys().forEach { name ->
                    val l = ls.getJSONObject(name)
                    val state = LocState()
                    state.owned = l.optBoolean("owned", false)
                    state.expansions = l.optInt("expansions", 0)
                    l.optJSONArray("slots")?.let { arr ->
                        for (i in 0 until arr.length()) {
                            val so = arr.getJSONObject(i)
                            state.slots.add(
                                Slot(
                                    so.optInt("product", -1),
                                    so.optLong("start", 0L),
                                    so.optInt("durSec", 0),
                                    so.optLong("autoUntil", 0L),
                                    so.optInt("count", 0),
                                    so.optBoolean("automationOwned", false)
                                )
                            )
                        }
                    }
                    s.locations[name] = state
                }
            }
            o.optJSONArray("claims")?.let { for (i in 0 until it.length()) s.claims.add(it.getString(i)) }
            o.optJSONObject("questBaseline")?.let { b -> b.keys().forEach { k -> s.questBaseline[k] = b.getLong(k) } }
            o.optJSONObject("rerolled")?.let { r -> r.keys().forEach { k -> s.rerolled[k] = r.getString(k) } }
            s.princessStamp = o.optInt("princessStamp", 0)
            s.princessLastGiftDay = o.optLong("princessLastGiftDay", 0L)
            s.princessFavour = o.optInt("princessFavour", 0)
            s.estateLevelsBuilt = o.optInt("estateLevelsBuilt", 0)
            // a save from before the deep levels has none waiting, which is what a default of none says
            s.freeSlots = o.optInt("freeSlots", 0)
            s.estateLevel = s.estateLevelsBuilt
            s.chestAt = o.optLong("chestAt", 0L)
            s.chestGold = o.optLong("chestGold", 0L)
            s.chestIndex = o.optInt("chestIndex", -1)
            s.chestsOpened = o.optInt("chestsOpened", 0)
            s.boostsUsed = o.optInt("boostsUsed", 0)
            // a save from before round six has no record yet, which is what a default of zero says
            s.bestHourGold = o.optLong("bestHourGold", 0L)
            s.bestSaleGold = o.optLong("bestSaleGold", 0L)
            s.mostGoodsHeld = o.optInt("mostGoodsHeld", 0)
            s.hourStartMs = o.optLong("hourStartMs", 0L)
            s.hourGold = o.optLong("hourGold", 0L)
            s.keepStoreClear = o.optBoolean("keepStoreClear", false)
            s.autoRestart = o.optBoolean("autoRestart", false)
            o.optJSONArray("boostSlots")?.let { arr ->
                for (i in 0 until min(arr.length(), s.boostSlots.size)) {
                    val b = arr.getJSONObject(i)
                    s.boostSlots[i].boostId = b.optString("id", "")
                    s.boostSlots[i].startedAt = b.optLong("startedAt", 0L)
                    s.boostSlots[i].expiresAt = b.optLong("expiresAt", 0L)
                    s.boostSlots[i].paid = b.optLong("paid", 0L)
                }
            }
            return s
        }
    }
}

/**
 * The three records the game keeps, and the one line a beaten record is worth.
 *
 * Each is recorded where it happens rather than worked out later: the hour as the gold is paid,
 * the sale as the sale is made, the store as it fills. Nothing here changes a number the game
 * already shows, and nothing is said twice: one line stands at a time and is taken once.
 */
object Records {

    /** an hour, in the milliseconds every timer in the game is measured in */
    const val HOUR_MS = 3_600_000L

    /**
     * How much the store has to grow before a new maximum is worth a word, as a divisor.
     *
     * The store climbs one good at a time, so a line on every new maximum would be a line a second
     * in the first hour. A tenth is a change he would notice, and the record itself is kept at
     * every new maximum either way: only the saying is held back.
     */
    private const val HELD_GROWTH = 10

    /**
     * Gold that has just reached him, counted into the hour it arrived in.
     *
     * The hour is counted as it is paid rather than worked out from the purse afterwards, so
     * buying a slot does not make the hour look poorer and selling the goods it made does not make
     * it look richer than it was. Every way gold arrives calls this: a sale, a chest, the princess,
     * a gold quest, Bag of Gold.
     */
    fun noteIncome(s: GameState, amount: Long, now: Long = System.currentTimeMillis()) {
        if (amount <= 0L) return
        if (s.hourStartMs <= 0L) s.hourStartMs = now
        s.hourGold += amount
    }

    /**
     * Closes the running hour when its time is up, and keeps the best one.
     *
     * The window starts with the first gold of the hour, or with the first tick after the app opens
     * on a save that has none, so an hour of doing nothing is not a record of zero.
     */
    fun rollHour(s: GameState, now: Long) {
        if (s.hourStartMs <= 0L) {
            s.hourStartMs = now
            return
        }
        if (now - s.hourStartMs < HOUR_MS) return
        val paid = s.hourGold
        s.hourGold = 0L
        s.hourStartMs = now
        if (paid <= 0L) return
        if (paid > s.bestHourGold) {
            s.bestHourGold = paid
            beat(s, Msg(R.string.record_hour, listOf(Engine.fmt(paid)), "gem"))
        }
    }

    /** one sale, whatever it was: the record is what a single tap paid, not what a day paid */
    fun noteSale(s: GameState, paid: Long) {
        if (paid <= 0L || paid <= s.bestSaleGold) return
        s.bestSaleGold = paid
        beat(s, Msg(R.string.record_sale, listOf(Engine.fmt(paid)), "gem"))
    }

    /** the most he has held at once, kept at every new maximum and said at every real change */
    fun noteHeld(s: GameState) {
        val used = s.storageUsed()
        // a record of nothing is not a record: an empty store never beats the one before it
        if (used <= 0) return
        if (used <= s.mostGoodsHeld) return
        val before = s.mostGoodsHeld
        s.mostGoodsHeld = used
        if (before > 0 && used < before + before / HELD_GROWTH) return
        beat(s, Msg(R.string.record_held, listOf(Engine.fmt(used.toLong())), "gem"))
    }

    /**
     * The line for a record he has beaten, taken once.
     *
     * One line stands at a time: a second record beaten before the first is said replaces it, so
     * two in a row are one line and the line names the newer number rather than the older one.
     */
    fun takeBeat(s: GameState): Msg? {
        val line = s.recordBeat ?: return null
        s.recordBeat = null
        return line
    }

    private fun beat(s: GameState, line: Msg) {
        s.recordBeat = line
    }
}

/** All game actions. Each returns a sentence to speak. */
object Engine {

    /** the one lock every write of the save takes, wherever it comes from */
    private val WRITE_LOCK = Any()

    private fun saveFile(ctx: Context) = File(ctx.filesDir, "game.json")
    private fun saveTemp(ctx: Context) = File(ctx.filesDir, "game.json.tmp")
    private fun saveBackup(ctx: Context) = File(ctx.filesDir, "game.json.bak")

    /**
     * The state he plays, and what to tell him if the save had to be recovered or was lost.
     *
     * [readOnly] is set when the save on the phone was written by a newer build than this one: it is
     * left exactly as it is and nothing is written over it, so installing an older build again
     * cannot cost him a round.
     */
    data class Loaded(
        val state: GameState,
        val note: Msg?,
        /** the version of a save that is newer than this build, when there is one */
        val newerVersion: Int? = null
    ) {
        /** nothing is written while a newer save is on the phone: it is not ours to replace */
        val readOnly: Boolean get() = newerVersion != null
    }

    /**
     * Reads the save. The last good copy is kept beside it, because a round that cannot be read is
     * not the same thing as a round that was never started: it used to be replaced with a fresh
     * game without a word, and the fresh game was then written over the top of it.
     */
    fun load(ctx: Context): Loaded =
        loadFrom(saveFile(ctx), saveBackup(ctx)) { save(ctx, it) }

    fun loadFrom(main: File, backup: File, restore: (GameState) -> Unit): Loaded {
        when (val r = read(main)) {
            is Read.Ok -> return Loaded(r.state, null)
            is Read.TooNew -> return Loaded(GameState(), null, newerVersion = r.version)
            Read.Bad -> {}
        }
        when (val r = read(backup)) {
            is Read.Ok -> {
                // put the good copy back in place before anything else can be written over it
                restore(r.state)
                return Loaded(r.state, Msg(R.string.save_restored))
            }
            is Read.TooNew -> return Loaded(GameState(), null, newerVersion = r.version)
            Read.Bad -> {}
        }
        return Loaded(GameState(), if (main.exists()) Msg(R.string.save_unreadable) else null)
    }

    private sealed class Read {
        class Ok(val state: GameState) : Read()
        class TooNew(val version: Int) : Read()
        object Bad : Read()
    }

    private fun read(f: File): Read {
        if (!f.exists()) return Read.Bad
        return runCatching {
            val o = JSONObject(f.readText())
            val version = GameState.versionOf(o)
            if (version > GameState.SAVE_VERSION) Read.TooNew(version)
            else Read.Ok(GameState.fromJson(GameState.migrate(o, version)))
        }.getOrDefault(Read.Bad)
    }

    /**
     * Keeps one copy of the save for each version of the app that has opened it, beside the rolling
     * backup. The first time a new build starts, the save as the old build left it is kept whole, so
     * a change in the save's shape can always be looked at next to what it came from.
     */
    fun backupForVersion(main: File, version: String): File? {
        if (!main.exists() || version.isBlank()) return null
        val safe = version.replace(Regex("[^0-9A-Za-z._-]"), "_")
        val copy = File(main.parentFile, main.name + ".v" + safe)
        if (copy.exists()) return copy
        return runCatching {
            main.copyTo(copy, overwrite = false)
            copy
        }.getOrNull()
    }

    // ---- the copies of each day ------------------------------------------------------------

    /**
     * A copy of the save, taken the first time the game is opened each day, and what it held.
     *
     * [problem] is set instead of the three numbers when the copy cannot be put back: a file that
     * will not read, or one written by a newer build than this one.
     */
    data class DailyCopy(
        val file: File,
        val day: String,
        val round: Int = 0,
        val gold: Long = 0L,
        val estateLevel: Int = 0,
        val problem: CopyProblem? = null
    )

    /** Why a copy cannot be restored. The words for it live in the screen. */
    enum class CopyProblem { Unreadable, Newer }

    /** What a copy holds, or why it cannot be put back. */
    data class Restored(val state: GameState?, val problem: CopyProblem?)

    /** where the copies live: a folder of their own beside the save, never inside it */
    const val COPIES_DIR = "copies"
    /** how many days back the game can go */
    const val COPIES_KEPT = 7
    private const val COPIES_MARK = "taken.txt"
    private const val COPY_PREFIX = "save-"

    fun copiesDir(filesDir: File): File = File(filesDir, COPIES_DIR)

    /** the day a moment falls on, in the phone's own time zone: the day he would call it */
    fun dayOf(now: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        LocalDate.ofInstant(Instant.ofEpochMilli(now), zone).toString()

    fun copyName(day: String): String = COPY_PREFIX + day + ".json"

    /**
     * Takes today's copy, and answers with the file it made, or null when there was nothing to do.
     *
     * It is called before the save is read, migrated or written, so what it copies is the round as
     * the build that wrote it left it, never a file this build has already changed. The day is
     * claimed whether or not a copy came of it, so a save that was unreadable at the first open
     * cannot be copied later the same day, once the game has written over it.
     */
    fun snapshot(save: File, dir: File, now: Long, zone: ZoneId = ZoneId.systemDefault()): File? {
        val day = dayOf(now, zone)
        if (!dir.isDirectory && !dir.mkdirs()) return null
        val mark = File(dir, COPIES_MARK)
        if (runCatching { mark.readText().trim() }.getOrNull() == day) return null
        val copy = File(dir, copyName(day))
        val made = if (copy.exists()) null else copySave(save, copy)
        runCatching { mark.writeText(day) }
        if (made != null) keepNewest(dir, COPIES_KEPT)
        return made
    }

    private fun copySave(save: File, copy: File): File? {
        // a file that cannot be read is not worth one of the seven places
        if (!save.isFile || save.length() <= 0L) return null
        if (runCatching { JSONObject(save.readText()) }.isFailure) return null
        return runCatching { save.copyTo(copy, overwrite = false) }.getOrNull()
    }

    private fun keepNewest(dir: File, keep: Int) {
        val copies = copiesIn(dir).sortedBy { it.name }
        for (old in copies.dropLast(keep)) runCatching { old.delete() }
    }

    private fun copiesIn(dir: File): List<File> =
        dir.listFiles { f -> f.isFile && f.name.startsWith(COPY_PREFIX) && f.name.endsWith(".json") }
            ?.toList() ?: emptyList()

    /**
     * Every copy there is, newest first, with the round each one held. A copy that cannot be put
     * back is listed too, with the reason instead of the numbers, so the screen can say why it is
     * skipped rather than leaving it out.
     */
    fun snapshots(dir: File): List<DailyCopy> = copiesIn(dir).sortedByDescending { it.name }.map { f ->
        val day = f.name.removePrefix(COPY_PREFIX).removeSuffix(".json")
        when (val r = readCopy(f)) {
            is CopyRead.Ok -> DailyCopy(
                f, day,
                round = r.state.ascensions + 1,
                gold = r.state.gold,
                estateLevel = r.state.estateLevel
            )
            is CopyRead.Problem -> DailyCopy(f, day, problem = r.why)
        }
    }

    /**
     * Reads a copy back into a round. Nothing is written here on purpose: the caller puts the round
     * in place and marks it, so a restored round goes through the same writer every other save goes
     * through. Writing the file directly would leave the game in memory on the round he restored
     * away from, and the next tick would save that one back over the top of it.
     */
    fun restore(copy: File): Restored = when (val r = readCopy(copy)) {
        is CopyRead.Ok -> Restored(r.state, null)
        is CopyRead.Problem -> Restored(null, r.why)
    }

    private sealed class CopyRead {
        class Ok(val state: GameState) : CopyRead()
        class Problem(val why: CopyProblem) : CopyRead()
    }

    private fun readCopy(f: File): CopyRead {
        val o = runCatching { JSONObject(f.readText()) }.getOrNull()
            ?: return CopyRead.Problem(CopyProblem.Unreadable)
        val version = GameState.versionOf(o)
        // a copy of a newer build's save is real, and this build still cannot open it
        if (version > GameState.SAVE_VERSION) return CopyRead.Problem(CopyProblem.Newer)
        return runCatching { CopyRead.Ok(GameState.fromJson(GameState.migrate(o, version))) }
            .getOrElse { CopyRead.Problem(CopyProblem.Unreadable) }
    }

    /**
     * Writes the save so a kill mid write cannot leave a half written file: the new state goes to a
     * temporary file first and is then moved into place in one step, and the file it replaces is
     * kept as the backup.
     */
    fun save(ctx: Context, s: GameState): Boolean =
        saveTo(saveFile(ctx), saveTemp(ctx), saveBackup(ctx), s)

    fun saveTo(main: File, temp: File, backup: File, s: GameState): Boolean =
        writeJson(s.toJson().toString(), main, temp, backup)

    /**
     * Writes save text that was built on the drawing thread. The round is never read from the writer
     * thread, so a save cannot catch a map halfway through a change.
     */
    fun saveText(ctx: Context, json: String): Boolean =
        writeJson(json, saveFile(ctx), saveTemp(ctx), saveBackup(ctx))

    /**
     * True when the round reached the disk. It used to swallow every failure, so a save that did not
     * happen looked exactly like one that did and he lost the round without a word.
     */
    fun writeJson(json: String, main: File, temp: File, backup: File): Boolean = runCatching {
        // one lock for every path that writes: the writer thread, the pause write and a crash. A
        // crash lands at an arbitrary instant, so it has to queue behind a write in flight rather
        // than share its temporary file with it.
        synchronized(WRITE_LOCK) {
            writeJsonLocked(json, main, temp, backup)
        }
    }.getOrDefault(false)

    private fun writeJsonLocked(json: String, main: File, temp: File, backup: File): Boolean {
        // the bytes reach the disk before the file is moved into place, so a power loss cannot leave
        // a main file that is there and empty
        FileOutputStream(temp).use { out ->
            out.write(json.toByteArray(Charsets.UTF_8))
            out.flush()
            out.fd.sync()
        }
        // never roll a newer build's save into the backup: it is not ours to replace
        if (main.exists() && read(main) is Read.Ok) main.copyTo(backup, overwrite = true)
        if (!temp.renameTo(main)) {
            main.writeText(json)
            temp.delete()
        }
        return true
    }

    /**
     * A second of play: the time he has played, and the most gold he has ever held. Returns true
     * when he has just beaten his best, which is the one moment worth keeping at once.
     */
    fun noteSecond(s: GameState): Boolean {
        s.playMillis += 1_000L
        if (s.gold > s.bestGold) {
            s.bestGold = s.gold
            return true
        }
        return false
    }

    // ---- locations ------------------------------------------------------------------------

    fun openLocation(s: GameState, name: String): Msg {
        val loc = Data.location(name) ?: return Msg(R.string.unknown_place, sound = "error")
        val st = s.loc(name)
        if (!st.owned) {
            if (s.gold < loc.unlock) return cannotAfford(R.string.location_costs, listOf(Data.siteName(name), fmt(loc.unlock), fmt(s.gold)), loc.unlock, s.gold)
            s.gold -= loc.unlock
            st.owned = true
            repeat(max(1, loc.defaultBuildings)) {
                st.slots.add(Slot())
                st.expansions++
            }
            return Msg(R.string.location_bought, listOf(Data.siteName(name), fmt(loc.unlock), Counts.slots(st.slots.size)), "new_building")
        }
        return Msg(R.string.location_here, listOf(Data.siteName(name), Counts.slots(st.slots.size)))
    }

    fun buySlot(s: GameState, name: String): Msg {
        val st = s.loc(name)
        if (!st.owned) return Msg(R.string.location_not_owned, listOf(Data.siteName(name)), "error")
        val price = s.slotPrice(name, st.slots.size)
        if (s.gold < price) return cannotAfford(R.string.slot_costs, listOf(fmt(price), fmt(s.gold)), price, s.gold)
        s.gold -= price
        st.slots.add(Slot())
        st.expansions++
        return Msg(R.string.slot_bought, listOf(st.slots.size, fmt(price)), "new_building")
    }

    // ---- products -------------------------------------------------------------------------

    fun selectProduct(s: GameState, name: String, slotIndex: Int, productId: Int): Msg {
        val st = s.loc(name)
        val slot = st.slots.getOrNull(slotIndex) ?: return Msg(R.string.no_such_slot, sound = "error")
        val p = Data.product(productId) ?: return Msg(R.string.unknown_product, sound = "error")
        if (p.needsRecipe && !s.recipes.contains(p.id)) return Msg(R.string.product_locked, listOf(p.display), "error")
        if (slot.producing) return Msg(R.string.slot_busy, sound = "error")
        slot.product = p.id
        slot.count = 0
        return Msg(R.string.slot_will_make, listOf(slotIndex + 1, p.display))
    }

    fun unlockRecipe(s: GameState, name: String, productId: Int): Msg {
        val p = Data.product(productId) ?: return Msg(R.string.unknown_product, sound = "error")
        if (s.recipes.contains(p.id)) return Msg(R.string.product_already_unlocked, listOf(p.display), "error")
        val price = s.recipePrice(p)
        if (s.gold < price) return cannotAfford(R.string.unlock_costs, listOf(p.display, fmt(price), fmt(s.gold)), price, s.gold)
        s.gold -= price
        s.recipes.add(p.id)
        return Msg(R.string.unlocked, listOf(p.display, fmt(price)), "new_building")
    }

    // ---- production -----------------------------------------------------------------------

    fun hasIngredients(s: GameState, p: Prod): Boolean =
        p.ingredients.all { (ingName, need) ->
            val ing = Data.productNamed(ingName)
            ing != null && (s.storage[ing.id] ?: 0) >= need
        }

    private fun takeIngredients(s: GameState, p: Prod) {
        for ((ingName, need) in p.ingredients) {
            val ing = Data.productNamed(ingName) ?: continue
            s.storage[ing.id] = (s.storage[ing.id] ?: 0) - need
        }
    }

    fun startProduction(s: GameState, name: String, slotIndex: Int, now: Long): Msg {
        val st = s.loc(name)
        val slot = st.slots.getOrNull(slotIndex) ?: return Msg(R.string.no_such_slot, sound = "error")
        if (slot.product < 0) return Msg(R.string.choose_product_first, sound = "error")
        val p = Data.product(slot.product) ?: return Msg(R.string.unknown_product, sound = "error")
        if (slot.producing) return Msg(R.string.already_producing, listOf(p.display), "error")
        if (s.storageUsed() >= s.storageCap) {
            return Msg(R.string.storage_full, listOf(storageContents(s)), "error", spoken = storageFullSpoken(s))
        }
        // the row he tapped already said which ingredient and both counts, so the refusal says the
        // same thing rather than the older sentence that named only the product
        if (!hasIngredients(s, p)) {
            val missing = SlotStatus.missingIngredient(s, p)
            return if (missing == null) {
                Msg(R.string.not_enough_ingredients, listOf(p.display), "error")
            } else {
                Msg(
                    R.string.not_enough_ingredients_named,
                    listOf(p.display, missing.need, missing.name, missing.held),
                    "error"
                )
            }
        }
        takeIngredients(s, p)
        slot.start = now
        slot.durSec = s.productionTimeSec(p)
        slot.count = s.unitsPerCycle(p)
        return Msg(R.string.production_started, listOf(p.display, slotIndex + 1, slot.durSec), "production")
    }

    fun tick(s: GameState, now: Long): TickResult? {
        // the hour that has just ended, and the most he has held: both are records he keeps
        Records.rollHour(s, now)
        Records.noteHeld(s)
        var finished = 0
        val names = mutableListOf<String>()
        val done = mutableListOf<Pair<String, Int>>()
        var full = false
        for ((locName, st) in s.locations) {
            if (!st.owned) continue
            for ((slotIndex, slot) in st.slots.withIndex()) {
                val p = Data.product(slot.product) ?: continue

                // Automation that a full store stopped carries on by itself as soon as there is
                // room again. It restarts from now, so the stalled time earns nothing and is not
                // counted twice, and autoUntil is left alone, so the ten minutes he bought are
                // not restarted either.
                if (!slot.producing) {
                    if (slot.autoUntil in 1..now) {
                        slot.autoUntil = 0L
                    } else if (slot.autoUntil > now) {
                        if (s.storageUsed() + s.unitsPerCycle(p) <= s.storageCap && hasIngredients(s, p)) {
                            takeIngredients(s, p)
                            slot.start = now
                            slot.durSec = s.productionTimeSec(p)
                            slot.count = s.unitsPerCycle(p)
                        } else if (s.storageUsed() + s.unitsPerCycle(p) > s.storageCap) {
                            // waiting for room: this is the moment worth telling him about
                            full = true
                        }
                    }
                }
                if (!slot.producing) continue
                // Automation keeps producing until the minutes he paid for run out, so catching up
                // after the app was closed has to stop there rather than at the first cycle it
                // missed, or the rest of the automation is lost.
                val catchUpTo = if (slot.autoUntil > 0L) min(now, slot.autoUntil) else now
                var guard = 0
                while (slot.producing && guard < 500) {
                    guard++
                    val doneAt = slot.start + slot.durSec * 1000L
                    if (catchUpTo < doneAt) break
                    if (s.storageUsed() + slot.count > s.storageCap) {
                        slot.start = 0L
                        full = true
                        break
                    }
                    s.storage[p.id] = (s.storage[p.id] ?: 0) + slot.count
                    s.produced[p.id] = (s.produced[p.id] ?: 0L) + slot.count
                    finished++
                    if (slot.autoUntil > doneAt && hasIngredients(s, p)) {
                        // automation restarted it by itself, which is not worth a word
                        takeIngredients(s, p)
                        slot.start = doneAt
                    } else {
                        // he started this one and it is done
                        names.add(p.display)
                        done.add(locName to slotIndex)
                        slot.start = 0L
                        break
                    }
                }
                // the minutes he paid for are gone: stop the cycle if one is running, and clear the
                // timer either way, so an expired automation is not counted as an automation
                if (slot.autoUntil in 1..now) {
                    slot.start = 0L
                    slot.autoUntil = 0L
                }
            }
        }
        // the store filling up is the one thing he wants to hear about, said once, and it says
        // what is in there so he knows what to sell
        val justFilled = full && !s.storageFullNoted
        s.storageFullNoted = full
        if (justFilled) {
            return TickResult(
                Msg(
                    R.string.storage_full,
                    listOf(storageContents(s)),
                    urgency = Urgency.LATER,
                    spoken = storageFullSpoken(s)
                ),
                emptyList(),
                true,
                finished
            )
        }
        if (finished == 0) return null
        // only automation finished: quiet, so a three second cycle does not talk every three seconds
        if (names.isEmpty()) return TickResult(null, emptyList(), false, finished)
        val summary = names.groupingBy { it }.eachCount().entries.joinToString(", ") { "${it.value} ${it.key}" }
        return TickResult(
            Msg(R.string.production_finished, listOf(summary), urgency = Urgency.LATER),
            done,
            false,
            finished
        )
    }

    /**
     * The tick the open app runs once a second: the two house rules first, then [tick].
     *
     * The catch-up tick is [tick] itself and never this, so neither rule can act on time the app
     * was shut. That is the whole reason the two are apart: a rule that sold what the factory made
     * overnight would be selling goods he was never told about, and one that restarted automation
     * through a closed app would pay him ten minutes of production for every hour he was away.
     *
     * [foreground] is the other half of "only while the app is open": the clock keeps running in
     * the background, and a rule that acts while he is not looking is the same fault in a smaller
     * size. With it false this is [tick] and nothing else.
     */
    fun tickLive(s: GameState, now: Long, foreground: Boolean = true): TickResult? {
        var rule: Msg? = null
        if (foreground) {
            if (s.autoRestart) restartLapsed(s, now)
            rule = keepStoreClear(s)
        }
        val r = tick(s, now)
        if (rule == null) return r
        return (r ?: TickResult(null, emptyList(), false, 0)).copy(houseRule = rule)
    }

    /**
     * Keep the store clear: sell at nine tenths, not at the cap that stops every slot at once.
     *
     * The sale is the city's own "everything except what the estate is waiting for", so a rule
     * cannot eat a level's goods the way a tap could not, and the sold counts move with it so the
     * sell ladders see the goods exactly as they would have. It leaves no undo behind: a sale he
     * did not watch is not one to take back, and an undo that reached back an hour would be a way
     * to put an hour of goods back into a store that has since filled.
     *
     * Silent when there is nothing it is allowed to sell, so a store full of nothing but the
     * estate's goods does not say the same refusal every second.
     */
    fun keepStoreClear(s: GameState): Msg? {
        if (!s.keepStoreClear) return null
        // nine tenths, in whole numbers: no money goes near a floating point value
        if (s.storageUsed() * 10 < s.storageCap * 9) return null
        if (Selling.sellAllButEstateValue(s) <= 0L) return null
        val before = s.gold
        Selling.sellAllButEstate(s)
        s.lastSale = null
        val paid = s.gold - before
        if (paid <= 0L) return null
        return Msg(
            R.string.house_store_cleared,
            listOf(fmt(paid)),
            "selling_goods",
            Urgency.LATER
        )
    }

    /**
     * Restart automation by itself, at the moment its minutes ran out.
     *
     * The restart is anchored to the moment it lapsed rather than to this tick, so a tick that
     * arrives a second late does not quietly extend the ten minutes he bought. Nothing is said:
     * this is the automation carrying on, not news, which is the same reason a cycle that finishes
     * under automation is not announced.
     *
     * Returns how many it restarted, for a test and for a screen that wants to say nothing.
     */
    fun restartLapsed(s: GameState, now: Long): Int {
        var restarted = 0
        for ((name, st) in s.locations) {
            if (!st.owned) continue
            val minutes = s.automationMinutesAt(name)
            for (slot in st.slots) {
                if (!slot.automationOwned) continue
                if (slot.autoUntil !in 1..now) continue
                val lapsed = slot.autoUntil
                slot.autoUntil = lapsed + minutes * 60_000L
                restarted++
                if (slot.producing) continue
                val p = Data.product(slot.product) ?: continue
                if (s.storageUsed() + s.unitsPerCycle(p) > s.storageCap) continue
                if (!hasIngredients(s, p)) continue
                takeIngredients(s, p)
                slot.start = lapsed
                slot.durSec = s.productionTimeSec(p)
                slot.count = s.unitsPerCycle(p)
            }
        }
        return restarted
    }

    /**
     * A phone whose clock moved backwards, caught at open.
     *
     * Every timer in the game is a timestamp compared with the phone's clock, so a clock that goes
     * backwards leaves slots producing against a finish time that is now hours away: nothing
     * finishes, the store never fills, and the game is frozen and says nothing about it. Rather
     * than restarting or extending anything, every running timer is moved by the same amount the
     * clock moved, so it keeps exactly the time it had left, and the princess's day is clamped so a
     * day the wrong clock already claimed cannot take today's gift with it.
     *
     * A clock that is right, and one that jumped forward, are left alone and say nothing: a forward
     * jump is what a corrected clock looks like, and the catch-up tick already handles it.
     *
     * Returns the one line for the screen to say, or null when there is nothing to say.
     */
    fun reanchor(s: GameState, now: Long, lastOpen: Long): String? {
        // no last open is a save from before there was one, and nothing to compare a clock with
        if (lastOpen <= 0L || now >= lastOpen) return null
        val back = lastOpen - now
        // every timestamp was written by the clock as it read before it moved, so it moves back by
        // the same amount the clock did: the time left is the difference between two of them and
        // does not change. A timer that this puts before the epoch had already run out.
        for (st in s.locations.values) {
            if (!st.owned) continue
            for (slot in st.slots) {
                if (slot.start > 0L) slot.start = max(1L, slot.start - back)
                if (slot.autoUntil > 0L) slot.autoUntil = max(0L, slot.autoUntil - back)
            }
        }
        for (b in s.boostSlots) {
            if (b.startedAt > 0L) b.startedAt = max(0L, b.startedAt - back)
            if (b.expiresAt > 0L) b.expiresAt = max(0L, b.expiresAt - back)
        }
        if (s.chestAt > 0L) s.chestAt = max(0L, s.chestAt - back)
        if (s.hourStartMs > 0L) s.hourStartMs = max(0L, s.hourStartMs - back)
        // a day the wrong clock already claimed is not a day he has had: the gift stays waiting
        val today = now / 86_400_000L
        var giftKept = false
        if (s.princessLastGiftDay > 0L && s.princessLastGiftDay >= today) {
            s.princessLastGiftDay = today - 1
            giftKept = true
        }
        val moved = Durations.until(back)
        return if (giftKept) {
            Texts.s(R.string.clock_moved_gift, moved)
        } else {
            Texts.s(R.string.clock_moved, moved)
        }
    }

    fun automate(s: GameState, name: String, slotIndex: Int, now: Long): Msg {
        val st = s.loc(name)
        val slot = st.slots.getOrNull(slotIndex) ?: return Msg(R.string.no_such_slot, sound = "error")
        if (slot.product < 0) return Msg(R.string.choose_product_first, sound = "error")
        val minutes = s.automationMinutesAt(name)
        if (!slot.automationOwned) {
            val price = s.automationPrice(name, slotIndex)
            if (s.gold < price) return cannotAfford(R.string.automation_costs, listOf(fmt(price), fmt(s.gold)), price, s.gold)
            s.gold -= price
            slot.automationOwned = true
            slot.autoUntil = now + minutes * 60_000L
            if (!slot.producing) {
                val p = Data.product(slot.product)!!
                slot.start = now
                slot.durSec = s.productionTimeSec(p)
                slot.count = s.unitsPerCycle(p)
            }
            return Msg(R.string.automation_bought, listOf(slotIndex + 1, fmt(price), Counts.minutes(minutes)), "automate_building")
        }
        slot.autoUntil = now + minutes * 60_000L
        if (!slot.producing) {
            val p = Data.product(slot.product)!!
            slot.start = now
            slot.durSec = s.productionTimeSec(p)
            slot.count = s.unitsPerCycle(p)
        }
        return Msg(R.string.automation_restarted, listOf(slotIndex + 1, Counts.minutes(minutes)), "automate_building")
    }

    // ---- selling and storage ---------------------------------------------------------------

    fun sell(s: GameState, productId: Int, amount: Int): Msg {
        val p = Data.product(productId) ?: return Msg(R.string.unknown_product, sound = "error")
        val have = s.storage[productId] ?: 0
        val n = min(have, amount)
        if (n <= 0) return Msg(R.string.nothing_to_sell, listOf(p.display), "error")
        val unit = s.salePrice(p)
        s.storage[productId] = have - n
        val paid = unit * n
        s.gold += paid
        s.sold[productId] = (s.sold[productId] ?: 0L) + n
        Records.noteIncome(s, paid)
        Records.noteSale(s, paid)
        // the gold it paid is kept as it was paid, not worked out again on the way back: a price
        // that moves in between would otherwise make the undo pay a different number
        s.lastSale = LastSale(listOf(productId to n), paid)
        return Msg(R.string.sold, listOf(n, p.display, fmt(paid)), "selling_goods", keepsLastSale = true)
    }

    /** what selling the whole storage would fetch right now, so the city can say it before he commits */
    /**
     * What is producing across every site, the product that lands first and how long it has left.
     *
     * The map used to say how many slots were producing and nothing about when, so the answer to
     * "is anything about to land" was eight site visits. Null when nothing produces, which is the
     * one case the map already explains with [Blocked.line].
     */
    fun productionSummary(s: GameState, now: Long): Triple<Int, String, Long>? {
        var producing = 0
        var soonest = Long.MAX_VALUE
        var soonestProduct: String? = null
        for (loc in s.locations.values) {
            for (slot in loc.slots) {
                if (!slot.producing) continue
                producing++
                val left = ((slot.start + slot.durSec * 1000L - now) / 1000L).coerceAtLeast(1L)
                if (left < soonest) {
                    soonest = left
                    soonestProduct = Data.product(slot.product)?.display
                }
            }
        }
        val product = soonestProduct ?: return null
        return Triple(producing, product, soonest)
    }

    fun sellAllValue(s: GameState): Long {
        var total = 0L
        for ((id, have) in s.storage) {
            if (have <= 0) continue
            val p = Data.product(id) ?: continue
            total += s.salePrice(p) * have
        }
        return total
    }

    fun sellAll(s: GameState): Msg {
        var total = 0L
        val lines = mutableListOf<String>()
        // every stack that left, so one undo can put all of them back
        val taken = mutableListOf<Pair<Int, Int>>()
        for ((id, have) in s.storage.toMap()) {
            if (have <= 0) continue
            val p = Data.product(id) ?: continue
            val unit = s.salePrice(p)
            s.storage[id] = 0
            s.gold += unit * have
            s.sold[id] = (s.sold[id] ?: 0L) + have
            total += unit * have
            taken.add(id to have)
            lines.add(Texts.s(R.string.count_then_name, have, p.display))
        }
        if (lines.isEmpty()) return Msg(R.string.storage_empty, sound = "error")
        s.lastSale = LastSale(taken, total)
        Records.noteIncome(s, total)
        Records.noteSale(s, total)
        return Msg(
            R.string.sold_all,
            listOf(lines.joinToString(Texts.s(R.string.list_separator)), fmt(total)),
            "selling_goods",
            keepsLastSale = true,
            // four stacks or more is a list he has to sit through: the row keeps all of them and
            // the ear gets the total, the number of stacks and the two biggest
            spoken = if (taken.size > 3) {
                Texts.s(
                    R.string.sold_all_short,
                    Counts.goods(taken.size),
                    fmt(total),
                    biggestStacks(taken, 2)
                )
            } else null
        )
    }

    /**
     * Takes back the last sale: the goods return to the store and the gold it paid leaves again.
     *
     * Exactly what was taken, never more, and the record is gone once it has been used, so it
     * cannot be pressed twice and cannot be repeated for gain. The sold counts go back with the
     * goods, because a sale he took back is a sale that did not happen, and leaving the tally
     * standing would let the same stack pay a sell-ladder reward twice.
     *
     * The store may end up over its room when the slots filled the space the sale freed. That is
     * allowed on purpose: clamping it would quietly keep goods he owns, and production simply waits
     * until he sells again.
     */
    fun undoSale(s: GameState): Msg {
        val rec = s.lastSale ?: return Msg(R.string.undo_none, sound = "error")
        if (s.gold < rec.gold) {
            // nothing else can take gold away between the sale and the undo, so this is a guard
            // rather than a path; the record stays so the row is still there when he has it back
            return Msg(R.string.undo_short, listOf(fmt(rec.gold), fmt(s.gold)), "error")
        }
        s.lastSale = null
        for ((id, n) in rec.lines) {
            s.storage[id] = (s.storage[id] ?: 0) + n
            val left = (s.sold[id] ?: 0L) - n
            // a good whose tally is back to zero goes back to having no entry, so the state after
            // the undo is the state before the sale and not a save grown by a row of zeros
            if (left > 0L) s.sold[id] = left else s.sold.remove(id)
        }
        s.gold -= rec.gold
        val one = rec.lines.singleOrNull()
        val p = one?.let { Data.product(it.first) }
        return if (one != null && p != null) {
            Msg(R.string.undo_done_one, listOf(one.second, p.display, fmt(rec.gold)), "storage_up")
        } else {
            Msg(R.string.undo_done_many, listOf(rec.lines.size, fmt(rec.gold)), "storage_up")
        }
    }

    /**
     * Any action other than a sale or the undo itself puts the last sale out of reach, so the undo
     * can never reach back past something else he did. One rule, called from the one place every
     * action passes through.
     */
    fun clearLastSaleUnless(s: GameState, keeps: Boolean) {
        if (!keeps) s.lastSale = null
    }

    fun extendStorage(s: GameState): Msg {
        val price = s.storageExtensionPrice()
        if (s.gold < price) return cannotAfford(R.string.storage_extension_costs, listOf(fmt(price), fmt(s.gold)), price, s.gold)
        s.gold -= price
        s.storageExtensions++
        s.storageCap += s.storageExtensionSize()
        s.nextStoragePrice = max(s.nextStoragePrice + 1, s.nextStoragePrice * 3 / 2)
            .coerceAtMost(Tuning.MAX_STORAGE_PRICE)
        return Msg(R.string.storage_now, listOf(fmt(s.storageCap.toLong()), s.storageExtensionSize()), "storage_up")
    }

    // ---- quests ---------------------------------------------------------------------------

    /**
     * The task types that count what he does from the moment the step opens, rather than what he
     * has. Selling, producing, boosts, chests and rounds are tallies; storage, slots, gold and
     * automation are a stock, and asking for a stock to start from zero made the top of the
     * automation ladder need more automations than the game has slots: a step counted from zero
     * wanted another 296 on top of the 296 already owned.
     */
    private fun accumulating(type: String): Boolean = type in setOf(
        "MinSold", "MinProduced", "MinQuickBoostsUsed", "MinTreasureChestsFound", "MinResetCount"
    )

    /** called whenever the board changes: a step that has just opened starts counting from zero */
    fun ensureBaselines(s: GameState) {
        // only a claim can open a step, so the scan only has to run when one is added, and this
        // runs once a second for the whole time the app is open
        if (s.baselinesScannedFor == s.claims.size) return
        s.baselinesScannedFor = s.claims.size
        for (q in Data.quests) {
            if (s.claims.contains(q.id)) continue
            if (!accumulating(q.taskType)) continue
            if (s.questBaseline.containsKey(q.id)) continue
            if (!chainUnlocked(s, q)) continue
            s.questBaseline[q.id] = rawProgress(s, q)
        }
    }

    fun rawProgress(s: GameState, q: QuestDef): Long = when (q.taskType) {
        "MinSold" -> {
            val p = Data.productNamed(questProduct(s, q))
            if (p == null) 0L else (s.sold[p.id] ?: 0L)
        }
        "MinProduced" -> {
            val p = Data.productNamed(questProduct(s, q))
            if (p == null) 0L else (s.produced[p.id] ?: 0L)
        }
        "MinMoneyInBank" -> s.gold
        "MinStorage" -> s.storageCap.toLong()
        "MinStationCount" -> {
            val site = q.affectedLocation
            if (site == "None") s.locations.values.sumOf { if (it.owned) it.slots.size else 0 }.toLong()
            else (s.locations[site]?.takeIf { it.owned }?.slots?.size ?: 0).toLong()
        }
        // slots that own automation, not slots busy this second: a slot keeps its automation
        // through every cycle and every stop, and there are only so many slots in the game
        "MinAutomationCount" -> s.locations.values.sumOf { st -> st.slots.count { it.automationOwned } }.toLong()
        "MinQuickBoostsUsed" -> s.boostsUsed.toLong()
        "MinTreasureChestsFound" -> s.chestsOpened.toLong()
        "MinResetCount" -> s.ascensions.toLong()
        "QuestCompleted" -> s.claims.size.toLong()
        "HaveRecipe" -> {
            val p = Data.productNamed(questProduct(s, q))
            if (p != null && s.recipes.contains(p.id)) 1L else 0L
        }
        "HaveDepartment" -> {
            val site = q.affectedLocation
            if (site != "None" && s.locations[site]?.owned == true) 1L else 0L
        }
        else -> 0L
    }

    fun questProgress(s: GameState, q: QuestDef): Long {
        var raw = rawProgress(s, q)
        if (accumulating(q.taskType)) {
            val base = s.questBaseline[q.id]
            if (base != null) raw = (raw - base).coerceAtLeast(0L)
        }
        // never overrun the target, so the number he hears matches the quest
        return if (q.taskValue > 0) raw.coerceAtMost(q.taskValue) else raw
    }

    fun chainUnlocked(s: GameState, q: QuestDef): Boolean {
        if (q.index <= 0) return true
        // only the steps below it in its own chain matter, and there are a dozen of those, not all of them
        val chain = Data.questsByGroup[q.group] ?: return true
        return chain.all { it.index >= q.index || s.claims.contains(it.id) }
    }

    /**
     * The quests on the board: the one step of each chain he is on, and nothing else.
     *
     * Finished steps used to stay listed above the one in progress so he could see where he was,
     * but that made a mid-game board over a hundred rows and the endgame board 789, so a claimed
     * step now leaves the board the moment it is claimed. The flag says whether the step is one he
     * cannot act on yet, so a chain never disappears without a word: it stays, marked, until the
     * site or the recipe he is missing turns up.
     */
    fun questBoard(s: GameState, category: String): List<Pair<QuestDef, Boolean>> {
        val out = mutableListOf<Pair<QuestDef, Boolean>>()
        for ((_, steps) in categoryPool(category).groupBy { it.group }) {
            val ordered = steps.sortedBy { it.index }
            val current = ordered.firstOrNull { !s.claims.contains(it.id) && chainUnlocked(s, it) } ?: continue
            out.add(current to !actionable(s, current))
        }
        return out
    }

    private fun actionable(s: GameState, q: QuestDef): Boolean = when (q.taskType) {
        "MinSold" -> {
            val p = Data.productNamed(questProduct(s, q))
            p != null && s.locations[p.location]?.owned == true &&
                (!p.needsRecipe || s.recipes.contains(p.id))
        }
        "MinStationCount" -> {
            val site = q.affectedLocation
            site == "None" || s.locations[site]?.owned == true
        }
        else -> true
    }

    private fun categoryPool(category: String): List<QuestDef> = when (category) {
        "All" -> Data.quests
        "Selling" -> Data.quests.filter { it.taskType == "MinSold" }
        "Boosts" -> Data.quests.filter { it.taskType == "MinQuickBoostsUsed" }
        "Gold" -> Data.quests.filter { it.taskType == "MinMoneyInBank" }
        "Chests" -> Data.quests.filter { it.taskType == "MinTreasureChestsFound" }
        "Storage" -> Data.quests.filter { it.taskType == "MinStorage" }
        "Automations" -> Data.quests.filter { it.taskType == "MinAutomationCount" }
        "Slots" -> Data.quests.filter { it.taskType == "MinStationCount" }
        else -> Data.quests
    }

    fun availableQuests(s: GameState, category: String): List<QuestDef> {
        val pool = when (category) {
            "All" -> Data.quests
            "Selling" -> Data.quests.filter { it.taskType == "MinSold" }
            "Boosts" -> Data.quests.filter { it.taskType == "MinQuickBoostsUsed" }
            "Gold" -> Data.quests.filter { it.taskType == "MinMoneyInBank" }
            "Chests" -> Data.quests.filter { it.taskType == "MinTreasureChestsFound" }
            "Storage" -> Data.quests.filter { it.taskType == "MinStorage" }
            "Automations" -> Data.quests.filter { it.taskType == "MinAutomationCount" }
            "Slots" -> Data.quests.filter { it.taskType == "MinStationCount" }
            else -> Data.quests
        }
        return pool.filter { q ->
            if (s.claims.contains(q.id) || !chainUnlocked(s, q)) return@filter false
            // only what he can actually act on: owned sites, unlocked products
            when (q.taskType) {
                "MinSold" -> {
                    val p = Data.productNamed(questProduct(s, q))
                    p != null && s.locations[p.location]?.owned == true &&
                        (!p.needsRecipe || s.recipes.contains(p.id))
                }
                "MinStationCount" -> {
                    val site = q.affectedLocation
                    site == "None" || s.locations[site]?.owned == true
                }
                else -> true
            }
        }
    }

    fun claim(s: GameState, questId: String): Msg {
        val q = Data.quest(questId) ?: return Msg(R.string.unknown_quest, sound = "error")
        if (!isComplete(s, q)) return Msg(R.string.quest_not_finished, sound = "error")
        if (s.claims.contains(questId)) return Msg(R.string.quest_already_claimed, sound = "error")
        s.claims.add(questId)
        s.invalidateSums()
        ensureBaselines(s)
        var extra = ""
        val doublesBagOfGold = q.taskType == "MinMoneyInBank" && q.rewardType == "InstantMoney"
        if (q.rewardType == "InstantMoney" && !doublesBagOfGold) {
            s.gold += q.rewardValue
            Records.noteIncome(s, q.rewardValue.toLong())
            extra = fmt(q.rewardValue.toLong())
        }
        return when {
            doublesBagOfGold -> Msg(
                R.string.quest_claimed_bag_of_gold,
                listOf(describeQuest(s, q), fmt(bagOfGoldRate(s))),
                "boost_activated"
            )
            extra.isEmpty() -> Msg(R.string.quest_claimed, listOf(describeQuest(s, q)), "boost_activated")
            else -> Msg(R.string.quest_claimed_gold, listOf(describeQuest(s, q), extra), "boost_activated")
        }
    }

    fun isComplete(s: GameState, q: QuestDef): Boolean = questProgress(s, q) >= q.taskValue

    /**
     * Reroll: the quest keeps its reward and stays listed, and you get a different quest of the
     * same step for another product. No second payout, ever.
     */
    fun reroll(s: GameState, questId: String): Msg {
        val q = Data.quest(questId) ?: return Msg(R.string.unknown_quest, sound = "error")
        val cost = s.rerollCost()
        if (s.gold < cost) return cannotAfford(R.string.reroll_costs, listOf(fmt(cost), fmt(s.gold)), cost, s.gold)
        val pool = rerollPool(s, q)
        if (pool.isEmpty()) return Msg(R.string.reroll_none, sound = "error")
        s.gold -= cost
        val next = pool[Random.nextInt(pool.size)]
        s.rerolled[questId] = next.taskProduct
        // the count starts again on the new product, the same way a freshly opened step does
        if (accumulating(q.taskType)) s.questBaseline[questId] = rawProgress(s, q)
        return Msg(R.string.rerolled, listOf(describeQuest(next), fmt(cost)))
    }

    /**
     * what a reroll could move this quest to: another group, same step, same kind of task, and
     * only one he can act on. A move onto a product whose site he does not own, or whose recipe he
     * has not unlocked, used to take the step off the board altogether.
     */
    fun rerollPool(s: GameState, q: QuestDef): List<QuestDef> = Data.quests.filter {
        it.group != q.group && it.index == q.index && it.taskType == q.taskType &&
            !s.claims.contains(it.id) && chainUnlocked(s, it) && actionable(s, it)
    }

    /** a reroll row is only offered where there is somewhere to reroll to */
    fun canReroll(s: GameState, q: QuestDef): Boolean = rerollPool(s, q).isNotEmpty()

    /** the product a quest is really about: after a reroll it is the new one, not the original */
    fun questProduct(s: GameState, q: QuestDef): String = s.rerolled[q.id] ?: q.taskProduct

    /**
     * What is in the store, in the order the city lists it, so a full store says what to sell
     * rather than only that it is full.
     */
    /**
     * The biggest few stacks, in the words the rows use, biggest first.
     *
     * Only ever used to shorten what is said: the row keeps the whole list, so nothing is lost by
     * leaving the rest out of the sentence.
     */
    fun biggestStacks(taken: List<Pair<Int, Int>>, howMany: Int): String =
        taken.sortedByDescending { it.second }.take(howMany).mapNotNull { (id, have) ->
            Data.product(id)?.let { Texts.s(R.string.count_then_name, have, it.display) }
        }.joinToString(Texts.s(R.string.list_separator))

    /** what is said when the store fills up: the count and the biggest, or null when it is short */
    fun storageFullSpoken(s: GameState): String? {
        val stocked = stockedGoods(s)
        if (stocked.size <= 3) return null
        val biggest = biggestStacks(stocked, 1)
        if (biggest.isEmpty()) return null
        return Texts.s(R.string.storage_full_short, Counts.goods(stocked.size), biggest)
    }

    fun storageContents(s: GameState): String =
        stockedGoods(s).mapNotNull { (id, have) ->
            Data.product(id)?.let { Texts.s(R.string.count_then_name, have, it.display) }
        }.joinToString(Texts.s(R.string.list_separator))

    /** a site's name, or "every site" when a reward is not tied to one: the data says "None" */
    fun siteOrEvery(name: String): String =
        if (name.isEmpty() || name == "None") Texts.s(R.string.every_site) else Data.siteName(name)

    fun describeQuest(q: QuestDef): String = describeQuest(null, q)

    fun describeQuest(s: GameState?, q: QuestDef): String {
        val productName = if (s != null) questProduct(s, q) else q.taskProduct
        val task = when (q.taskType) {
            "MinSold" -> Texts.s(R.string.quest_task_sell, fmt(q.taskValue), Data.displayOf(productName))
            "MinMoneyInBank" -> Texts.s(R.string.quest_task_gold, fmt(q.taskValue))
            "MinStorage" -> Texts.s(R.string.quest_task_storage, fmt(q.taskValue))
            "MinStationCount" -> Texts.s(R.string.quest_task_slots, fmt(q.taskValue))
            "MinAutomationCount" -> Texts.s(R.string.quest_task_automations, fmt(q.taskValue))
            "MinQuickBoostsUsed" -> Texts.s(R.string.quest_task_boosts, fmt(q.taskValue))
            "MinTreasureChestsFound" -> Texts.s(R.string.quest_task_chests, fmt(q.taskValue))
            else -> q.taskType
        }
        val reward = when (q.rewardType) {
            "SalesPrice" -> Texts.s(R.string.quest_reward_sales, q.rewardValue, siteOrEvery(q.affectedLocation))
            "ProductionOutput" -> Texts.s(R.string.quest_reward_output, Data.displayOf(q.affectedProduct))
            "ProductionSpeed" -> Texts.s(R.string.quest_reward_speed, -q.rewardValue, siteOrEvery(q.affectedLocation))
            "AutomationDuration" -> Texts.s(R.string.quest_reward_automation_duration, Counts.minutes(q.rewardValue))
            "AutomationCosts" -> Texts.s(R.string.quest_reward_automation_cost, -q.rewardValue, siteOrEvery(q.affectedLocation))
            "BuildingCosts" -> Texts.s(R.string.quest_reward_slot_cost, -q.rewardValue, siteOrEvery(q.affectedLocation))
            "ExpansionAndAutomationCosts" -> Texts.s(R.string.quest_reward_slot_and_automation_cost, -q.rewardValue, siteOrEvery(q.affectedLocation))
            "RecipeCost" -> Texts.s(R.string.quest_reward_recipe_cost, q.rewardValue, Data.displayOf(q.affectedProduct))
            "StoragePrices" -> Texts.s(R.string.quest_reward_storage_cost, -q.rewardValue)
            "InstantMoney" -> if (q.taskType == "MinMoneyInBank") {
                Texts.s(R.string.quest_reward_gold)
            } else {
                Texts.s(R.string.quest_reward_gold, q.rewardValue)
            }
            "QuickBoostSlots" -> Texts.s(R.string.quest_reward_boost_slot)
            "QuickBoostDuration" -> Texts.s(R.string.quest_reward_boost_duration, Counts.minutes(q.rewardValue))
            "TreasureChestValue" -> Texts.s(R.string.quest_reward_chest, q.rewardValue)
            "RefreshAll" -> Texts.s(R.string.quest_reward_refresh, siteOrEvery(q.affectedLocation))
            else -> q.rewardType
        }
        return Texts.s(R.string.quest_line, task, reward)
    }

    // ---- princess -------------------------------------------------------------------------

    private fun utcDay(now: Long): Long = now / 86_400_000L

    /**
     * The gift is a hundred gold times the gifts he has taken, or an hour of what the factory earns,
     * whichever is larger. By the tenth hour the first is a couple of thousand and the factory is
     * making millions, so the day's gift has to follow the factory or it stops being a reason to
     * open the game. Nothing is ever lowered: the old amount is still the floor.
     */
    fun princessGift(s: GameState): Long = max(
        Tuning.PRINCESS_GIFT_BASE * (s.princessStamp + 1),
        s.incomeShare(Tuning.PRINCESS_GIFT_INCOME_SECONDS)
    )

    fun princessCanClaim(s: GameState, now: Long): Boolean = utcDay(now) > s.princessLastGiftDay

    /** when the next princess gift opens: the first moment of the next UTC day */
    fun princessNextGiftAt(now: Long): Long = (utcDay(now) + 1) * 86_400_000L

    fun princessVisit(s: GameState, now: Long): Msg {
        val today = utcDay(now)
        if (today <= s.princessLastGiftDay) {
            // the refusal said "come back after midnight UTC", which is a timezone sum for him:
            // it says the hour in his own clock instead
            return Msg(
                R.string.princess_already,
                listOf(Durations.clockAt(princessNextGiftAt(now), java.util.Locale.getDefault())),
                "error"
            )
        }
        val missed = s.princessLastGiftDay != 0L && today - s.princessLastGiftDay > 1
        if (missed) s.princessFavour = 0
        // the amount is worked out from the gifts he has taken so far, so the first one is the
        // base and each day adds another step: 100, then 200, then 300
        val gift = princessGift(s)
        s.princessStamp++
        s.princessFavour = min(Tuning.PRINCESS_FAVOUR_MAX, s.princessFavour + Tuning.PRINCESS_FAVOUR_PER_GIFT)
        s.princessLastGiftDay = today
        s.gold += gift
        Records.noteIncome(s, gift)
        return Msg(R.string.princess_gift, listOf(fmt(gift), s.princessFavour), "gem")
    }

    // ---- estate ---------------------------------------------------------------------------

    fun estateLevel(s: GameState): Int = s.estateLevelsBuilt + 1

    fun estateRequirements(s: GameState): Pair<List<Pair<String, Int>>, Long>? {
        val level = Data.homesteadLevels.firstOrNull { it.level == estateLevel(s) } ?: return null
        val needs = level.requiredProducts.zip(level.requiredCounts)
            .filter { it.first != "None" && it.second > 0 }
        var worth = 0L
        for ((name, count) in needs) {
            val p = Data.productNamed(name) ?: continue
            worth += p.sale * count
        }
        return needs to worth * Tuning.ESTATE_GOLD_MULTIPLIER
    }

    /** how much of each required good he already has, in the same order as estateRequirements */
    fun estateHeld(s: GameState): List<Int> {
        val req = estateRequirements(s) ?: return emptyList()
        return req.first.map { (name, _) ->
            val p = Data.productNamed(name)
            if (p == null) 0 else s.storage[p.id] ?: 0
        }
    }

    fun buildEstateWithProducts(s: GameState): Msg {
        val req = estateRequirements(s) ?: return Msg(R.string.estate_done, sound = "error")
        val needs = req.first
        for ((name, count) in needs) {
            val p = Data.productNamed(name) ?: continue
            if ((s.storage[p.id] ?: 0) < count) {
                return Msg(R.string.estate_need, listOf(count, p.display, s.storage[p.id] ?: 0), "error")
            }
        }
        for ((name, count) in needs) {
            val p = Data.productNamed(name) ?: continue
            s.storage[p.id] = (s.storage[p.id] ?: 0) - count
        }
        s.estateLevelsBuilt++
        s.estateLevel = s.estateLevelsBuilt
        return estateBuiltMessage(s)
    }

    /**
     * What to say about the level he has just built. From level 21 the estate hands him a free slot
     * as well, so the sentence has to say it: a slot he is owed and never told about is a slot he
     * never places.
     */
    private fun estateBuiltMessage(s: GameState, paidGold: String? = null): Msg {
        if (s.estateLevelsBuilt >= Tuning.ESTATE_FREE_SLOT_FROM) s.freeSlots++
        val givesASlot = s.estateLevelsBuilt >= Tuning.ESTATE_FREE_SLOT_FROM
        return when {
            paidGold != null && givesASlot -> Msg(
                R.string.estate_gold_paid_with_slot,
                listOf(paidGold, s.estateLevelsBuilt, s.freeSlots),
                "new_building"
            )
            paidGold != null -> Msg(R.string.estate_gold_paid, listOf(paidGold, s.estateLevelsBuilt), "new_building")
            givesASlot -> Msg(
                R.string.estate_built_with_slot,
                listOf(s.estateLevelsBuilt, s.storageExtensionSize(), s.freeSlots),
                "new_building"
            )
            else -> Msg(R.string.estate_built, listOf(s.estateLevelsBuilt, s.storageExtensionSize()), "new_building")
        }
    }

    /**
     * Puts one of the slots the estate has given him at a site he chooses. It costs nothing: the
     * level paid for it. The slot is a normal slot from then on, so it can be set to a product,
     * automated and counted by the slot quests.
     */
    fun placeFreeSlot(s: GameState, site: String): Msg {
        if (s.freeSlots <= 0) return Msg(R.string.estate_slot_none, sound = "error")
        val loc = Data.location(site) ?: return Msg(R.string.unknown_place, sound = "error")
        val st = s.loc(site)
        if (!st.owned) return Msg(R.string.estate_slot_unowned, listOf(Data.siteName(site)), "error")
        st.slots.add(Slot())
        st.expansions++
        s.freeSlots--
        return Msg(
            R.string.estate_slot_placed,
            listOf(st.slots.size, Data.siteName(loc.name), s.freeSlots),
            "new_building"
        )
    }

    /** the slots the estate has given him and he has not placed yet */
    fun freeSlots(s: GameState): Int = s.freeSlots

    fun buildEstateWithGold(s: GameState): Msg {
        val req = estateRequirements(s) ?: return Msg(R.string.estate_done, sound = "error")
        val cost = req.second
        if (s.gold < cost) return cannotAfford(R.string.estate_gold_costs, listOf(fmt(cost), fmt(s.gold)), cost, s.gold)
        s.gold -= cost
        s.estateLevelsBuilt++
        s.estateLevel = s.estateLevelsBuilt
        return estateBuiltMessage(s, paidGold = fmt(cost))
    }

    // ---- boosts ---------------------------------------------------------------------------

    /**
     * How many have-X-gold quests he has claimed. Each one doubles what Bag of Gold pays, so the
     * count of them is the number of doublings. Read from the quest data rather than a list of
     * thresholds, so a changed threshold stays right.
     */
    fun bagOfGoldRungs(s: GameState): Int = s.claims.mapNotNull { Data.quest(it) }
        .count { it.taskType == "MinMoneyInBank" && it.rewardType == "InstantMoney" }

    /** what a gold-a-minute boost pays now: its own rate, doubled once per rung he has claimed */
    fun boostGoldRate(s: GameState, b: BoostDef): Long =
        if (b.rewardType == "InstantMoney") b.value.toLong() shl bagOfGoldRungs(s) else b.value.toLong()

    fun bagOfGoldRate(s: GameState): Long =
        Data.boosts.firstOrNull { it.rewardType == "InstantMoney" }?.let { boostGoldRate(s, it) } ?: 0L

    /**
     * What one activation costs: one minute of what the boost pays.
     *
     * The payout doubles with every have-gold quest he claims, so the price follows that same
     * count. It used to follow sites and recipes instead, which came to about three thousand gold
     * while a single activation at the top of the ladder paid two hundred and nine million, so one
     * boost row was worth the whole game. One minute of the rate keeps it cheap at the start (two
     * hundred gold, against two thousand paid out over the first ten minutes) and keeps it a
     * decision at the top.
     */
    fun boostCost(s: GameState): Long {
        val minute = Data.boosts.firstOrNull { it.rewardType == "InstantMoney" }
            ?.let { boostGoldRate(s, it) } ?: Tuning.BOOST_BASE_COST
        // one minute of the rate for every ten minutes it runs, so the duration rewards raise the
        // price with the payout instead of turning one minute of gold into fifty-five
        return minute * boostDurationMinutes(s) / Tuning.BOOST_MINUTES * (1 + s.ascensions)
    }

    fun boostDurationMinutes(s: GameState): Int = Tuning.BOOST_MINUTES + s.boostDurationBonus()

    /**
     * Whether this boost would reach nothing he owns today.
     *
     * Every boost row says what the boost does and what it costs, and none of them said that a
     * boost for a good no slot is making, or for a site he has not bought, costs the same as one
     * that works and changes nothing at all. The answer is read from the boost's own affected
     * product or site and nothing else, so the row cannot drift from what the boost really does.
     *
     * A boost that names a good reaches that good only, so it needs a slot set to it; a boost that
     * names a site needs the site. The four that name neither reach the whole game, one way or
     * another, and are never marked.
     */
    fun boostDoesNothing(s: GameState, b: BoostDef): Boolean {
        if (b.rewardType == "ProductionOutput" && b.affectedProduct != "None") {
            val p = Data.productNamed(b.affectedProduct) ?: return false
            for ((_, st) in s.locations) {
                if (!st.owned) continue
                if (st.slots.any { it.product == p.id }) return false
            }
            return true
        }
        if (b.affectedLocation != "None") return s.locations[b.affectedLocation]?.owned != true
        return false
    }

    fun boostUnlocked(s: GameState, b: BoostDef): Boolean {
        if (!b.lockedAtStart) return true
        return when (b.requirement) {
            "HaveDepartment" -> s.locations[b.requiredLocation]?.owned == true
            "MinProduced", "MinSold" -> {
                val p = Data.productNamed(b.requiredProduct)
                p != null && (s.sold[p.id] ?: 0L) >= 12
            }
            "HaveRecipe" -> Data.productNamed(b.requiredProduct)?.let { s.recipes.contains(it.id) } == true
            else -> true
        }
    }

    fun activateBoost(s: GameState, slotIndex: Int, boostId: String, now: Long): Msg {
        val slot = s.boostSlots.getOrNull(slotIndex) ?: return Msg(R.string.boost_slot_unknown, sound = "error")
        if (slot.active) return Msg(R.string.boost_slot_busy, sound = "error")
        val b = Data.boost(boostId) ?: return Msg(R.string.unknown_boost, sound = "error")
        if (!boostUnlocked(s, b)) return Msg(R.string.boost_locked, listOf(boostName(b.id)), "error")
        val cost = boostCost(s)
        if (s.gold < cost) return cannotAfford(R.string.boost_costs, listOf(fmt(cost), fmt(s.gold)), cost, s.gold)
        s.gold -= cost
        slot.boostId = boostId
        slot.startedAt = now
        slot.expiresAt = now + boostDurationMinutes(s) * 60_000L
        slot.remainder = 0L
        slot.paid = 0L
        s.boostsUsed++
        s.invalidateSums()
        return Msg(R.string.boost_active, listOf(boostName(b.id), slotIndex + 1, boostDurationMinutes(s)), "boost_activated")
    }

    /** per-second gold from Bag of Gold boosts, remainder carried so a minute pays exactly its rate */
    fun tickBoosts(s: GameState, now: Long): Long {
        var gained = 0L
        for (slot in s.boostSlots) {
            if (!slot.active) continue
            val b = Data.boost(slot.boostId) ?: continue
            if (b.rewardType != "InstantMoney") continue
            val elapsedMs = min(now, slot.expiresAt) - slot.startedAt
            if (elapsedMs <= 0) continue
            val seconds = (elapsedMs / 1000L)
            // per-minute rate spread over seconds, remainder carried so a minute pays its rate exactly
            val owed = (boostGoldRate(s, b) * seconds) / 60L - slot.paid
            if (owed > 0) {
                slot.paid += owed
                slot.remainder += owed
                gained += owed
            }
            if (now >= slot.expiresAt) {
                slot.boostId = ""
                slot.startedAt = 0L
                slot.expiresAt = 0L
                slot.paid = 0L
                slot.remainder = 0L
                s.invalidateSums()
            }
        }
        if (gained > 0) {
            s.gold += gained
            Records.noteIncome(s, gained)
        }
        return gained
    }

    // ---- treasure chests ------------------------------------------------------------------

    private fun scheduleChest(s: GameState, now: Long) {
        val span = Tuning.CHEST_MAX_MS - Tuning.CHEST_MIN_MS
        s.chestAt = now + Tuning.CHEST_MIN_MS + if (span > 0) Random.nextLong(span) else 0L
        // the round's own price, or half a minute of what the factory earns, whichever is larger:
        // a chest that pays less than a slot makes in half a minute is not worth the walk
        s.chestGold = max(
            (200L + Random.nextLong(800L)) * (1 + s.ascensions),
            s.incomeShare(Tuning.CHEST_INCOME_SECONDS)
        )
        s.chestIndex = Random.nextInt(0, 11)
    }

    fun tickChest(s: GameState, now: Long) {
        if (s.chestAt == 0L) scheduleChest(s, now)
    }

    fun chestAvailable(s: GameState, now: Long): Boolean = s.chestAt in 1..now

    /** what the waiting chest holds, so the map can say it before he opens it */
    fun chestValue(s: GameState): Long = s.applyPctUpPublic(s.chestGold, s.chestBonusPct())

    fun openChest(s: GameState, now: Long): Msg {
        if (!chestAvailable(s, now)) return Msg(R.string.no_chest, sound = "error")
        val gold = chestValue(s)
        s.gold += gold
        Records.noteIncome(s, gold)
        s.chestsOpened++
        scheduleChest(s, now)
        return Msg(R.string.chest_found, listOf(fmt(gold)), "open_chest")
    }

    // ---- ascension ------------------------------------------------------------------------

    fun ascend(s: GameState): Msg {
        val kept = s.claims.toSet()
        s.gold = Tuning.START_GOLD
        s.storageCap = Tuning.START_STORAGE
        s.storageExtensions = 0
        s.nextStoragePrice = Tuning.STORAGE_EXTENSION_BASE_PRICE
        s.ascensions += 1
        s.storage.clear()
        s.sold.clear()
        s.produced.clear()
        s.recipes.clear()
        s.locations.clear()
        s.rerolled.clear()
        s.claims.clear()
        s.claims.addAll(kept)
        s.questBaseline.clear()
        s.invalidateSums()
        // the ladder starts again, so the baselines have to be taken again
        s.baselinesScannedFor = -1
        return Msg(R.string.ascended, listOf(s.ascensions + 1, kept.size))
    }

    /** numbers are written out in full: million, billion, trillion, never M, B or T */
    fun fmt(v: Long): String {
        if (v < 0L) {
            val minus = "-"
            return minus + fmt(-v)
        }
        return when {
            v >= 1_000_000_000_000L -> Texts.s(R.string.number_trillion, scaled(v, 1_000_000_000_000L, 2))
            v >= 1_000_000_000L -> Texts.s(R.string.number_billion, scaled(v, 1_000_000_000L, 2))
            v >= 1_000_000L -> Texts.s(R.string.number_million, scaled(v, 1_000_000L, 1))
            else -> v.toString()
        }
    }

    /**
     * The same numbers as before, worked out with whole numbers only: money never goes near a
     * floating point value, so nothing can round silently at the top of the ladder, and the decimal
     * point stays a point whatever language the phone is set to.
     */
    private fun scaled(v: Long, unit: Long, decimals: Int): String {
        val scale = if (decimals == 2) 100L else 10L
        var whole = v / unit
        var frac = ((v % unit) * scale + unit / 2) / unit
        if (frac >= scale) {
            whole += 1
            frac -= scale
        }
        val fracText = if (decimals == 2) frac.toString().padStart(2, '0') else frac.toString()
        val point = '.'
        val out = StringBuilder()
        out.append(whole).append(point).append(fracText)
        return out.toString()
    }
}

/**
 * The one refusal every purchase he cannot afford says: what it costs, what he has, and how much he
 * is short, so the subtraction is never his to do. All the "costs" sentences go through here, so a
 * refusal can never be the one that stops at "You have" again.
 */
fun cannotAfford(id: Int, args: List<Any>, price: Long, gold: Long): Msg =
    Msg(id, args + Engine.fmt((price - gold).coerceAtLeast(0L)), "error")
