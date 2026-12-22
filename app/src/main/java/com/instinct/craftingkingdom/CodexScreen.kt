package com.instinct.craftingkingdom

/**
 * Where the codex is browsing: which section, and which site's goods are open. The game keeps this
 * beside the quest category, so a swipe away and back leaves him where he was.
 *
 * The defaults mean the screen works before anything is wired: products, at the list of sites.
 */
class CodexNav(
    val section: String = Codex.PRODUCTS,
    val site: String = "",
    val selectSection: (String) -> Unit = {},
    val selectSite: (String) -> Unit = {}
)

/**
 * The codex screen, built without a Context so its rows can be tested on their own.
 *
 * One section at a time, and the goods of a site one site at a time, so nothing is a list of
 * fifty-two lines to swipe through. The section rows stay at the top of every section, so moving
 * from products to the chains is two rows away wherever he is.
 */
fun codexRows(s: GameState, nav: CodexNav, navigate: (Screen) -> Unit): List<Item> {
    val items = mutableListOf<Item>()
    // the site only means anything while the products are open
    val site = if (nav.section == Codex.PRODUCTS) nav.site else ""
    val known = site.isNotEmpty() && Data.location(site) != null

    items.add(Item(codexHeading(s, nav.section, site), isHeading = true))

    for (key in Codex.sections) {
        items.add(
            Item(
                if (key == nav.section) Texts.s(R.string.codex_section_showing, Codex.sectionName(key))
                else Texts.s(R.string.codex_section_show, Codex.sectionName(key))
            ) { nav.selectSection(key) }
        )
    }

    when (nav.section) {
        Codex.SITES -> for (loc in Codex.sites()) items.add(Item(Codex.siteLine(s, loc)))
        Codex.BOOSTS -> for (b in Data.boosts) items.add(Item(Codex.boostLine(s, b)))
        Codex.ESTATE -> for (level in Data.homesteadLevels) items.add(Item(Codex.estateLine(s, level)))
        Codex.CHAINS -> for (p in Codex.finishedGoods()) items.add(Item(Codex.chainLine(p)))
        else -> if (!known) {
            for (loc in Codex.sites()) {
                items.add(
                    Item(
                        Texts.s(
                            R.string.codex_site_row,
                            Data.siteName(loc.name),
                            Codex.productsAt(loc.name).size
                        )
                    ) { nav.selectSite(loc.name) }
                )
            }
        } else {
            for (p in Codex.productsAt(site)) items.add(Item(Codex.productLine(s, p)))
        }
    }

    if (known) {
        items.add(Item(Texts.s(R.string.back)) { nav.selectSite("") })
    } else {
        items.add(Item(Texts.s(R.string.back_to_map)) { navigate(Screen.Map) })
    }

    return items
}

/** What the top of the codex says: the section, and how much is in it */
private fun codexHeading(s: GameState, section: String, site: String): String = when (section) {
    Codex.SITES -> Texts.s(R.string.codex_header_sites, Data.locations.size)
    Codex.BOOSTS -> Texts.s(R.string.codex_header_boosts, Data.boosts.size)
    Codex.ESTATE -> Texts.s(R.string.codex_header_estate, Data.homesteadLevels.size)
    Codex.CHAINS -> Texts.s(R.string.codex_header_chains, Codex.finishedGoods().size)
    else -> if (site.isNotEmpty() && Data.location(site) != null) {
        Texts.s(R.string.codex_header_site, Data.siteName(site), Codex.productsAt(site).size)
    } else {
        Texts.s(R.string.codex_header_products, Data.products.size, Codex.sites().size)
    }
}
