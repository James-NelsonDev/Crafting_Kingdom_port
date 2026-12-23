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
    val selectSite: (String) -> Unit = {},
    /** what he has typed into the find row, read when the screen is drawn */
    val query: () -> String = { "" },
    val setQuery: (String) -> Unit = {}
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

    // The find row sits at the top, above everything he can browse: a good he has just heard named
    // is answered here rather than by opening eight sites in turn.
    val query = nav.query()
    items.add(
        Item(
            Texts.s(R.string.codex_find_row),
            textInput = TextInput(value = nav.query, onChange = nav.setQuery)
        )
    )
    val found = Find.goods(query)
    if (query.isNotBlank()) {
        if (found.isEmpty()) {
            items.add(Item(Texts.s(R.string.codex_find_none, query.trim())))
        } else {
            // the count first, then the goods themselves, above the browse rather than instead of it
            items.add(
                Item(
                    if (found.size == 1) Texts.s(R.string.codex_find_one, query.trim())
                    else Texts.s(R.string.codex_find_many, found.size, query.trim())
                )
            )
            for (p in found) {
                items.add(Item(findLine(s, p)) {
                    // picking one opens that good's own line: its site, in the products section
                    nav.selectSection(Codex.PRODUCTS)
                    nav.selectSite(p.location)
                })
            }
        }
        items.add(Item(Texts.s(R.string.codex_find_clear)) { nav.setQuery("") })
    }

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

/**
 * One search result: the good, the site that makes it, the price it sells for now and what it
 * earns a minute there.
 *
 * The rate is the good's own, worked out by [Rates] from the same three numbers the picker uses,
 * and not the slot's: he is asking what this good is worth, whether or not he owns the site or has
 * a slot free. A good the model has no number for says only its price rather than inventing a rate.
 */
private fun findLine(s: GameState, p: Prod): String {
    val site = Data.siteName(p.location)
    val price = Engine.fmt(s.salePrice(p))
    val rate = Rates.rateOf(s, p)
    return if (rate is Rate.Earns) {
        Texts.s(R.string.codex_find_result, p.display, site, price, RateWords.perMinute(rate))
    } else {
        Texts.s(R.string.codex_find_result_plain, p.display, site, price)
    }
}

/** What the top of the codex says: the section, and how much is in it */
private fun codexHeading(s: GameState, section: String, site: String): String = codexHeading(
    section = section,
    site = site,
    goods = Data.products.size,
    sites = Data.locations.size,
    products = if (site.isNotEmpty() && Data.location(site) != null) Codex.productsAt(site).size else 0,
    levels = Data.homesteadLevels.size,
    chains = Codex.finishedGoods().size
)

/**
 * The header's words from the counts themselves, so the count of one can be read in a test: no
 * section of the codex ever holds one of anything in this game, and the plural still has to be
 * right if one ever does.
 */
internal fun codexHeading(
    section: String,
    site: String,
    goods: Int,
    sites: Int,
    products: Int,
    levels: Int,
    chains: Int
): String = when (section) {
    Codex.SITES -> Texts.s(R.string.codex_header_sites, sites)
    Codex.BOOSTS -> Texts.s(R.string.codex_header_boosts, Data.boosts.size)
    Codex.ESTATE -> Texts.s(R.string.codex_header_estate, Counts.levels(levels))
    Codex.CHAINS -> Texts.s(R.string.codex_header_chains, Counts.chainGoods(chains))
    else -> if (site.isNotEmpty() && Data.location(site) != null) {
        Texts.s(R.string.codex_header_site, Data.siteName(site), Counts.products(products))
    } else {
        Texts.s(R.string.codex_header_products, Counts.goods(goods), Counts.sites(sites))
    }
}
