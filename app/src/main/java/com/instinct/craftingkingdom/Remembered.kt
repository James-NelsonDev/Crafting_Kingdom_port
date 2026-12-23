package com.instinct.craftingkingdom

/**
 * The two places in the game he was in the last time he was in it.
 *
 * Neither is part of the round: they are where he was looking, not what he owns, so they live in
 * the phone's own settings beside the volumes and the language rather than in the save. They are
 * written the moment he changes them and never on the way out, because a process killed in the
 * background never reaches a way out.
 *
 * What comes back off the phone is never trusted as it is: a category the castle no longer offers,
 * a codex section that has been renamed, or a site that is not in the game falls back to the place
 * a new player starts, so a stale setting cannot put him on a screen that does not exist.
 */
object Remembered {

    /** the castle opens on the category he was working in; a fresh install gets the first one */
    const val DEFAULT_CATEGORY = "Selling"

    /** the codex opens on the goods, which is what most visits are for */
    const val DEFAULT_SECTION = Codex.PRODUCTS

    /** "" is the codex's own list of sites, which is where a browse of the goods starts */
    const val NO_SITE = ""

    /** the castle's filter rows, in the order he hears them */
    val categories = listOf("All", "Selling", "Boosts", "Gold", "Chests", "Storage", "Automations", "Slots")

    /** the category the castle should open on, given whatever the phone kept */
    fun category(stored: String?): String {
        val name = stored?.trim().orEmpty()
        return if (name in categories) name else DEFAULT_CATEGORY
    }

    /** the codex section to open on */
    fun section(stored: String?): String {
        val name = stored?.trim().orEmpty()
        return if (name in Codex.sections) name else DEFAULT_SECTION
    }

    /**
     * the site whose goods were open, or the list of sites when there was none or it is gone.
     * A site only means anything while the goods are open, so a section that is not the goods
     * comes back with no site at all.
     */
    fun site(stored: String?, section: String): String {
        if (section != Codex.PRODUCTS) return NO_SITE
        val name = stored?.trim().orEmpty()
        if (name.isEmpty()) return NO_SITE
        return if (Data.location(name) != null) name else NO_SITE
    }
}
