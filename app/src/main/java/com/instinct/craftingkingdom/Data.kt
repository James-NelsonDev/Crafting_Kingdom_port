package com.instinct.craftingkingdom

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Loc(
    val id: Int,
    val name: String,
    val unlock: Long,
    val buildingPrice: Long,
    val automationPrice: Long,
    val defaultBuildings: Int
)

data class Prod(
    val id: Int,
    /** the id used in the data files and in the save, never spoken */
    val name: String,
    /** the English name the original game showed, used when there is no translation */
    val english: String,
    val location: String,
    val sale: Long,
    val recipePrice: Long,
    val needsRecipe: Boolean,
    val timeSec: Int,
    val ingredients: List<Pair<String, Int>>
) {
    /** what he reads and hears: the translated name when there is one, else the original English */
    val display: String get() = Data.displayOf(name)
}

data class PriceTable(
    val location: String,
    val buildingPrices: List<Long>,
    val automationPrices: List<Long>
)

data class EstateLevel(
    val level: Int,
    val requiredProducts: List<String>,
    val requiredCounts: List<Int>
)

data class BoostDef(
    val id: String,
    val rewardType: String,
    val value: Int,
    val affectedProduct: String,
    val affectedLocation: String,
    val requirement: String,
    val requiredLocation: String,
    val requiredProduct: String,
    val requiredValue: Int,
    val lockedAtStart: Boolean
)

data class QuestDef(
    val id: String,
    val group: String,
    val index: Int,
    val taskType: String,
    val taskProduct: String,
    val taskValue: Long,
    val rewardType: String,
    val rewardValue: Int,
    val affectedProduct: String,
    val affectedLocation: String
)

/** All game tables, read straight out of the original APK and shipped as an asset. */
object Data {

    var locations: List<Loc> = emptyList()
    var products: List<Prod> = emptyList()
    var priceTables: Map<String, PriceTable> = emptyMap()
    var quests: List<QuestDef> = emptyList()

    /** the quests of each chain, so asking whether a step is open does not walk every quest */
    var questsByGroup: Map<String, List<QuestDef>> = emptyMap()

    // Lookups by key. A linear scan over 789 quests, once per claim, once per row, once a second, is
    // what made a full save crawl; these are built when the tables are loaded.
    private var questById: Map<String, QuestDef> = emptyMap()
    private var questsByReward: Map<String, List<QuestDef>> = emptyMap()
    private var productsById: Map<Int, Prod> = emptyMap()
    private var productsByName: Map<String, Prod> = emptyMap()
    private var sitesByName: Map<String, Loc> = emptyMap()
    var boosts: List<BoostDef> = emptyList()
    var homesteadLevels: List<EstateLevel> = emptyList()

    fun load(ctx: Context) {
        loadFromText(ctx.assets.open("gamedata.json").bufferedReader().use { it.readText() })
    }

    fun loadFromText(text: String) {
        val root = JSONObject(text)

        val locArr = root.getJSONArray("locations")
        locations = (0 until locArr.length()).map { i ->
            val o = locArr.getJSONObject(i)
            Loc(
                id = o.getInt("id"),
                name = o.getString("name"),
                unlock = o.getLong("unlockPrice"),
                buildingPrice = o.getLong("buildingPrice"),
                automationPrice = o.getLong("automationPrice"),
                defaultBuildings = o.getInt("defaultBuildings")
            )
        }

        val prodArr = root.getJSONArray("products")
        products = (0 until prodArr.length()).map { i ->
            val o = prodArr.getJSONObject(i)
            val ing = o.optJSONArray("ingredients") ?: JSONArray()
            val list = (0 until ing.length()).map { j ->
                val io = ing.getJSONObject(j)
                io.getString("product") to io.getInt("count")
            }
            Prod(
                id = o.getInt("id"),
                name = o.getString("name"),
                english = o.optString("display", o.getString("name")),
                location = o.getString("location"),
                sale = o.getLong("salePrice"),
                recipePrice = o.getLong("recipePrice"),
                needsRecipe = o.getBoolean("needsRecipe"),
                timeSec = o.getInt("productionTimeSec"),
                ingredients = list
            )
        }

        val ptArr = root.getJSONArray("priceTables")
        priceTables = (0 until ptArr.length()).associate { i ->
            val o = ptArr.getJSONObject(i)
            val b = o.getJSONArray("buildingPrices")
            val a = o.getJSONArray("automationPrices")
            o.getString("location") to PriceTable(
                o.getString("location"),
                (0 until b.length()).map { b.getLong(it) },
                (0 until a.length()).map { a.getLong(it) }
            )
        }

        val qArr = root.getJSONArray("quests")
        quests = (0 until qArr.length()).map { i ->
            val o = qArr.getJSONObject(i)
            QuestDef(
                id = o.getString("id"),
                group = o.optString("group", ""),
                index = o.optInt("indexInGroup", -1),
                taskType = o.getString("taskType"),
                taskProduct = o.optString("taskProduct", "None"),
                taskValue = o.optLong("taskValue", 0L),
                rewardType = o.getString("rewardType"),
                rewardValue = o.optInt("rewardValue", 0),
                affectedProduct = o.optString("affectedProduct", "None"),
                affectedLocation = o.optString("affectedLocation", "None")
            )
        }
        questsByGroup = quests.groupBy { it.group }
        loadBoosts(root)
        rebuildIndexes()
        val hl = root.optJSONArray("homesteadLevels")
        if (hl != null) {
            homesteadLevels = (0 until hl.length()).map { i ->
                val o = hl.getJSONObject(i)
                val prods = o.getJSONArray("requiredProducts")
                val counts = o.getJSONArray("requiredCounts")
                EstateLevel(
                    o.getInt("level"),
                    (0 until prods.length()).map { prods.getString(it) },
                    (0 until counts.length()).map { counts.getInt(it) }
                )
            }
        }
    }

    private fun rebuildIndexes() {
        questById = quests.associateBy { it.id }
        questsByReward = quests.groupBy { it.rewardType }
        productsById = products.associateBy { it.id }
        productsByName = products.associateBy { it.name }
        sitesByName = locations.associateBy { it.name }
    }

    fun boost(id: String): BoostDef? = boosts.firstOrNull { it.id == id }

    fun loadBoosts(root: JSONObject) {
        val arr = root.optJSONArray("boosts") ?: return
        boosts = (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            BoostDef(
                id = o.getString("id"),
                rewardType = o.getString("rewardType"),
                value = o.optInt("value", 0),
                affectedProduct = o.optString("affectedProduct", "None"),
                affectedLocation = o.optString("affectedLocation", "None"),
                requirement = o.optString("requirement", "None"),
                requiredLocation = o.optString("requiredLocation", "None"),
                requiredProduct = o.optString("requiredProduct", "None"),
                requiredValue = o.optInt("requiredValue", 0),
                lockedAtStart = o.optBoolean("lockedAtStart", false)
            )
        }
    }

    // the scan is kept as a fallback, so a table swapped in by a test still answers
    fun product(id: Int): Prod? = productsById[id] ?: products.firstOrNull { it.id == id }
    private val productRes: Map<String, Int> = mapOf(
        "Alloy" to R.string.product_Alloy,
        "Armor" to R.string.product_Armor,
        "Barrel" to R.string.product_Barrel,
        "Belt" to R.string.product_Belt,
        "Cart" to R.string.product_Cart,
        "Cheese" to R.string.product_Cheese,
        "Clothes" to R.string.product_Clothes,
        "Coal" to R.string.product_Coal,
        "Copper" to R.string.product_Copper,
        "CopperOre" to R.string.product_CopperOre,
        "Crown" to R.string.product_Crown,
        "Regalia" to R.string.product_Regalia,
        "Sceptre" to R.string.product_Sceptre,
        "Throne" to R.string.product_Throne,
        "Reliquary" to R.string.product_Reliquary,
        "Cut Stone" to R.string.product_Cut_Stone,
        "DiamondRing" to R.string.product_DiamondRing,
        "Diamonds" to R.string.product_Diamonds,
        "Fabric" to R.string.product_Fabric,
        "FishingRod" to R.string.product_FishingRod,
        "Food" to R.string.product_Food,
        "Gold" to R.string.product_Gold,
        "GoldOre" to R.string.product_GoldOre,
        "Gown" to R.string.product_Gown,
        "Grain" to R.string.product_Grain,
        "Horseshoe" to R.string.product_Horseshoe,
        "IronOre" to R.string.product_IronOre,
        "Ladder" to R.string.product_Ladder,
        "Leather" to R.string.product_Leather,
        "Logs" to R.string.product_Logs,
        "Marble Block" to R.string.product_Marble_Block,
        "Meat" to R.string.product_Meat,
        "Metal" to R.string.product_Metal,
        "MetalParts" to R.string.product_MetalParts,
        "Platinum Ore" to R.string.product_Platinum_Ore,
        "Pot" to R.string.product_Pot,
        "Quartz" to R.string.product_Quartz,
        "RawDiamonds" to R.string.product_RawDiamonds,
        "Rug" to R.string.product_Rug,
        "Salt" to R.string.product_Salt,
        "Silver" to R.string.product_Silver,
        "SilverNecklace" to R.string.product_SilverNecklace,
        "SilverOre" to R.string.product_SilverOre,
        "Steel" to R.string.product_Steel,
        "Stew" to R.string.product_Stew,
        "Stone" to R.string.product_Stone,
        "Sword" to R.string.product_Sword,
        "Tiara" to R.string.product_Tiara,
        "Timber" to R.string.product_Timber,
        "Tools" to R.string.product_Tools,
        "Weapon" to R.string.product_Weapon,
        "Wool" to R.string.product_Wool,
    )

    private val siteRes: Map<String, Int> = mapOf(
        "Lumberyard" to R.string.site_Lumberyard,
        "Farm" to R.string.site_Farm,
        "Quarry" to R.string.site_Quarry,
        "Blacksmith" to R.string.site_Blacksmith,
        "Furnace" to R.string.site_Furnace,
        "Workshop" to R.string.site_Workshop,
        "Mine" to R.string.site_Mine,
        "Jeweler" to R.string.site_Jeweler,
    )

    /** a product's name as it should be spoken: translated if we have a translation */
    fun displayOf(name: String): String {
        val id = productRes[name]
        if (id != null) return Texts.s(id)
        return productNamed(name)?.english ?: name
    }

    /** a site's name as it should be spoken */
    fun siteName(name: String): String {
        val id = siteRes[name]
        if (id != null) return Texts.s(id)
        return name
    }
    fun productNamed(name: String): Prod? = productsByName[name] ?: products.firstOrNull { it.name == name }
    fun location(name: String): Loc? = sitesByName[name] ?: locations.firstOrNull { it.name == name }
    fun quest(id: String): QuestDef? = questById[id] ?: quests.firstOrNull { it.id == id }

    /** the quests of one reward type, so a claim does not walk the whole ladder to be found */
    fun questsWithReward(type: String): List<QuestDef> =
        questsByReward[type] ?: quests.filter { it.rewardType == type }
    fun productsFor(locationName: String): List<Prod> =
        products.filter { it.location == locationName }.sortedBy { it.recipePrice }
}

/** The boost's real name, the one the game showed. Never the internal id. */
fun boostName(id: String): String {
    val res = when (id) {
        "PrivateInvestor" -> R.string.boost_name_PrivateInvestor
        "FastLearner" -> R.string.boost_name_FastLearner
        "Salesman" -> R.string.boost_name_Salesman
        "RealEstateMogul" -> R.string.boost_name_RealEstateMogul
        "MasterJeweler" -> R.string.boost_name_MasterJeweler
        "MasterLumberjack" -> R.string.boost_name_MasterLumberjack
        "MasterFarmer" -> R.string.boost_name_MasterFarmer
        "MasterGrinder" -> R.string.boost_name_MasterGrinder
        "MasterSmelter" -> R.string.boost_name_MasterSmelter
        "MasterBlacksmith" -> R.string.boost_name_MasterBlacksmith
        "MasterMiner" -> R.string.boost_name_MasterMiner
        "MasterWorker" -> R.string.boost_name_MasterWorker
        "MiningCart" -> R.string.boost_name_MiningCart
        "GemCutter" -> R.string.boost_name_GemCutter
        "SharpenedAxe" -> R.string.boost_name_SharpenedAxe
        "IronTongues" -> R.string.boost_name_IronTongues
        "AnimalWhisperer" -> R.string.boost_name_AnimalWhisperer
        "Loom" -> R.string.boost_name_Loom
        "Pickaxe" -> R.string.boost_name_Pickaxe
        "Anvil" -> R.string.boost_name_Anvil
        else -> return id
    }
    return Texts.s(res)
}
