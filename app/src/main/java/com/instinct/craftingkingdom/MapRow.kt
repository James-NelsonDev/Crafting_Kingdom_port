package com.instinct.craftingkingdom

/**
 * The map's row for a site he owns: its name, how many slots it has and how many are producing.
 *
 * It is out of the screen so its words can be read in a test. The slots go through [Counts], so a
 * site with one slot says "1 slot" rather than "1 slots", which is what a fresh game used to say
 * about the one site he had just bought.
 */
fun siteRowText(name: String, slots: Int, producing: Int): String =
    Texts.s(R.string.loc_yours, Data.siteName(name), Counts.slots(slots), producing)
