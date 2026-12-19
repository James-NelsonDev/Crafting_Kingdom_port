package com.instinct.craftingkingdom

/**
 * One short line saying what each product is, so the product list does not only give a price and a
 * recipe. The original game carries no product descriptions in its data, so these are written for
 * the ear: what the thing is or what it is for, in one sentence, in both languages.
 */
object ProductDescriptions {

    /** null when a product has no line yet, so the list falls back to what it said before */
    fun of(p: Prod): String? = text(p.name)?.let { Texts.s(it) }

    fun text(name: String): Int? = when (name) {
        "Logs" -> R.string.product_desc_Logs
        "Timber" -> R.string.product_desc_Timber
        "Ladder" -> R.string.product_desc_Ladder
        "FishingRod" -> R.string.product_desc_FishingRod
        "Grain" -> R.string.product_desc_Grain
        "Meat" -> R.string.product_desc_Meat
        "Leather" -> R.string.product_desc_Leather
        "Wool" -> R.string.product_desc_Wool
        "Salt" -> R.string.product_desc_Salt
        "SilverOre" -> R.string.product_desc_SilverOre
        "GoldOre" -> R.string.product_desc_GoldOre
        "RawDiamonds" -> R.string.product_desc_RawDiamonds
        "Coal" -> R.string.product_desc_Coal
        "Stone" -> R.string.product_desc_Stone
        "IronOre" -> R.string.product_desc_IronOre
        "CopperOre" -> R.string.product_desc_CopperOre
        "MetalParts" -> R.string.product_desc_MetalParts
        "Tools" -> R.string.product_desc_Tools
        "Armor" -> R.string.product_desc_Armor
        "Weapon" -> R.string.product_desc_Weapon
        "Pot" -> R.string.product_desc_Pot
        "SilverNecklace" -> R.string.product_desc_SilverNecklace
        "Diamonds" -> R.string.product_desc_Diamonds
        "DiamondRing" -> R.string.product_desc_DiamondRing
        "Metal" -> R.string.product_desc_Metal
        "Copper" -> R.string.product_desc_Copper
        "Silver" -> R.string.product_desc_Silver
        "Gold" -> R.string.product_desc_Gold
        "Fabric" -> R.string.product_desc_Fabric
        "Clothes" -> R.string.product_desc_Clothes
        "Food" -> R.string.product_desc_Food
        "Belt" -> R.string.product_desc_Belt
        "Barrel" -> R.string.product_desc_Barrel
        "Cart" -> R.string.product_desc_Cart
        "Cheese" -> R.string.product_desc_Cheese
        "Stew" -> R.string.product_desc_Stew
        "Cut Stone" -> R.string.product_desc_CutStone
        "Marble Block" -> R.string.product_desc_MarbleBlock
        "Quartz" -> R.string.product_desc_Quartz
        "Platinum Ore" -> R.string.product_desc_PlatinumOre
        "Steel" -> R.string.product_desc_Steel
        "Alloy" -> R.string.product_desc_Alloy
        "Horseshoe" -> R.string.product_desc_Horseshoe
        "Sword" -> R.string.product_desc_Sword
        "Tiara" -> R.string.product_desc_Tiara
        "Crown" -> R.string.product_desc_Crown
        "Regalia" -> R.string.product_desc_Regalia
        "Sceptre" -> R.string.product_desc_Sceptre
        "Throne" -> R.string.product_desc_Throne
        "Reliquary" -> R.string.product_desc_Reliquary
        "Rug" -> R.string.product_desc_Rug
        "Gown" -> R.string.product_desc_Gown
        else -> null
    }
}
