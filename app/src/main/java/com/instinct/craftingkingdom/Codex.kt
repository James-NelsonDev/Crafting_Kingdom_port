package com.instinct.craftingkingdom

/**
 * The codex, worked out from the game's own tables: every good with what it is made of and what
 * uses it, every site, every boost and every estate level, and the chain that each finished good
 * sits at the top of.
 *
 * The reverse edge is the one the game has never shown anywhere. The picker says what a good
 * needs, and nothing anywhere says what needs it, so with thirteen raw goods, chains up to nine
 * deep and eighteen goods nothing consumes, the graph is invisible to a player who cannot see it.
 *
 * Nothing here changes the game: every line is read from the tables and the save, and the whole
 * file is free of Android types so the lines can be tested on their own.
 */
object Codex {

    const val PRODUCTS = "products"
    const val SITES = "sites"
    const val BOOSTS = "boosts"
    const val ESTATE = "estate"
    const val CHAINS = "chains"

    /** the sections in the order the codex offers them */
    val sections = listOf(PRODUCTS, SITES, BOOSTS, ESTATE, CHAINS)

    /** Engine unlocks a boost that wants a sold good at twelve of them; the codex says the same */
    private const val BOOST_SOLD_NEEDED = 12

    fun sectionName(key: String): String = when (key) {
        SITES -> Texts.s(R.string.codex_section_sites)
        BOOSTS -> Texts.s(R.string.codex_section_boosts)
        ESTATE -> Texts.s(R.string.codex_section_estate)
        CHAINS -> Texts.s(R.string.codex_section_chains)
        else -> Texts.s(R.string.codex_section_products)
    }

    /** the sites in the order the map shows them, so the codex reads the way the map does */
    fun sites(): List<Loc> = mapOrder().mapNotNull { Data.location(it) }

    /** the goods one site makes, cheapest first, which is the order the picker uses */
    fun productsAt(site: String): List<Prod> = Data.productsFor(site)

    /** the goods that need this one: the edge the game never shows him */
    fun usedIn(name: String): List<Prod> =
        Data.products.filter { p -> p.ingredients.any { it.first == name } }

    /** the goods nothing else uses, deepest chain first: the ends of the chains */
    fun finishedGoods(): List<Prod> =
        Data.products
            .filter { p -> p.ingredients.isNotEmpty() && usedIn(p.name).isEmpty() }
            .sortedWith(compareByDescending<Prod> { depth(it) }.thenBy { it.display })

    /** how many goods deep this one is, counting itself: a raw good is one */
    fun depth(p: Prod): Int {
        if (p.ingredients.isEmpty()) return 1
        val deepest = p.ingredients.mapNotNull { Data.productNamed(it.first) }.maxOfOrNull { depth(it) }
        return 1 + (deepest ?: 0)
    }

    /**
     * The longest run of goods that ends at this one, from the raw good up: Logs, Timber, Ladder,
     * Cart. Where two ingredients are as deep as each other the first of them is taken, so the
     * read-out is the same every time he hears it.
     */
    fun spine(p: Prod): List<Prod> {
        if (p.ingredients.isEmpty()) return listOf(p)
        var best: Prod? = null
        var bestDepth = 0
        for ((name, _) in p.ingredients) {
            val ingredient = Data.productNamed(name) ?: continue
            val d = depth(ingredient)
            if (d > bestDepth) {
                best = ingredient
                bestDepth = d
            }
        }
        val next = best ?: return listOf(p)
        return spine(next) + p
    }

    /** how much more a storage extension gives for each estate level, as the engine has it */
    val storagePerLevel: Int by lazy {
        val base = GameState().storageExtensionSize()
        val oneLevel = GameState().also { it.estateLevel = 1 }.storageExtensionSize()
        oneLevel - base
    }

    // ---- one line each ---------------------------------------------------------------------

    /**
     * One good: what it is, what it sells for now, how long it takes, what it is made of, what
     * needs it, and the recipe if that is still locked.
     */
    fun productLine(s: GameState, p: Prod): String {
        // a few of the descriptions end in a full stop already, and this line adds its own
        val description = ProductDescriptions.of(p)?.trimEnd('.')
        val price = Engine.fmt(s.salePrice(p))
        val time = Durations.spoken(s.productionTimeSec(p).toLong())
        var line = if (description == null) {
            Texts.s(R.string.codex_product_line_plain, p.display, price, time)
        } else {
            Texts.s(R.string.codex_product_line, p.display, description, price, time)
        }
        val needs = if (p.ingredients.isEmpty()) null else ProductLine.needs(p)
        line = sentence(
            line,
            if (needs == null) Texts.s(R.string.codex_nothing_needed)
            else Texts.s(R.string.codex_made_from, needs)
        )
        val used = usedIn(p.name).map { it.display }
        line = sentence(
            line,
            if (used.isEmpty()) Texts.s(R.string.codex_nothing_uses)
            else Texts.s(R.string.codex_used_in, join(used))
        )
        if (p.needsRecipe && !s.recipes.contains(p.id)) {
            line = sentence(line, Texts.s(R.string.codex_recipe_locked, Engine.fmt(s.recipePrice(p))))
        }
        return line
    }

    /** One site: what it makes, and either what it costs to open or what the next slot costs */
    fun siteLine(s: GameState, loc: Loc): String {
        val name = Data.siteName(loc.name)
        val flavour = flavour(loc.name)
        val makes = join(productsAt(loc.name).map { it.display })
        val st = s.loc(loc.name)
        return if (!st.owned) {
            Texts.s(R.string.codex_site_line, name, flavour, makes, Engine.fmt(loc.unlock))
        } else {
            Texts.s(
                R.string.codex_site_owned,
                name,
                flavour,
                makes,
                Counts.slots(st.slots.size),
                Engine.fmt(s.slotPrice(loc.name, st.slots.size)),
                // the next slot's automation, not the first slot's: automationPrice(name, 0) is
                // the price of the slot he has probably already automated
                Engine.fmt(s.automationPrice(loc.name, st.slots.size)),
                Counts.minutes(s.automationMinutesAt(loc.name))
            )
        }
    }

    /**
     * One boost: what it does, what it costs, what is still holding it shut, and whether it would
     * change anything he owns today.
     *
     * The last part is the one thing neither the boosts screen nor this section ever said: a boost
     * for a good no slot is making, or for a site he has not bought, costs the same as one that
     * works and does nothing at all. It is worked out from the boost's own affected product or
     * site, so it cannot drift from what the boost really does.
     *
     * It lives here rather than on the boosts screen alone because this line is the one description
     * of a boost the app has: the screen and the codex both read it, and a second copy would let
     * the two say different things about the same boost.
     */
    fun boostLine(s: GameState, b: BoostDef): String {
        val name = boostName(b.id)
        val effect = boostEffectText(s, b)
        val cost = Engine.fmt(Engine.boostCost(s))
        val minutes = Engine.boostDurationMinutes(s)
        val line = if (Engine.boostUnlocked(s, b)) {
            Texts.s(R.string.codex_boost_line, name, effect, cost, minutes)
        } else {
            Texts.s(R.string.codex_boost_locked, name, effect, cost, minutes, boostRequirement(b))
        }
        if (!Engine.boostDoesNothing(s, b)) return line
        return line + " " + Texts.s(R.string.boost_nothing_today)
    }

    fun boostRequirement(b: BoostDef): String = when (b.requirement) {
        "HaveDepartment" -> Texts.s(R.string.codex_need_site, Data.siteName(b.requiredLocation))
        "MinProduced", "MinSold" ->
            Texts.s(R.string.codex_need_sold, BOOST_SOLD_NEEDED, Data.displayOf(b.requiredProduct))
        "HaveRecipe" -> Texts.s(R.string.codex_need_recipe, Data.displayOf(b.requiredProduct))
        else -> Texts.s(R.string.codex_need_later)
    }

    /** One estate level: the goods it wants, the gold that buys it instead, and what it gives */
    fun estateLine(s: GameState, level: EstateLevel): String {
        val needs = level.requiredProducts.zip(level.requiredCounts)
            .filter { it.first != "None" && it.second > 0 }
        if (needs.isEmpty()) {
            return Texts.s(R.string.codex_estate_free, level.level, storagePerLevel)
        }
        val needText = needs.joinToString(Texts.s(R.string.list_separator)) { (name, count) ->
            Texts.s(R.string.count_then_name, count, Data.displayOf(name))
        }
        var worth = 0L
        for ((name, count) in needs) {
            val p = Data.productNamed(name) ?: continue
            worth += p.sale * count
        }
        val gold = Engine.fmt(worth * Tuning.ESTATE_GOLD_MULTIPLIER)
        return if (level.level <= s.estateLevelsBuilt) {
            Texts.s(R.string.codex_estate_built, level.level, needText, gold, storagePerLevel)
        } else {
            Texts.s(R.string.codex_estate_level, level.level, needText, gold, storagePerLevel)
        }
    }

    /** One finished good, read from the raw goods up, with the ingredients that sit off that run */
    fun chainLine(p: Prod): String {
        val spine = spine(p)
        val names = spine.joinToString(Texts.s(R.string.chain_separator)) { it.display }
        val others = p.ingredients.filter { (name, _) -> spine.none { it.name == name } }
        if (others.isEmpty()) {
            return Texts.s(R.string.codex_chain_line, p.display, spine.size, names)
        }
        // a semicolon, so "from" cannot be read as the start of the next ingredient
        val also = others.joinToString(Texts.s(R.string.chain_item_separator)) { (name, count) ->
            val made = Data.productNamed(name)
            // an ingredient that is itself made says what it is made of, so the branch of the
            // chain that the deepest run does not follow is not left as a name on its own
            if (made != null && made.ingredients.isNotEmpty()) {
                Texts.s(R.string.codex_count_from, count, made.display, ProductLine.needs(made))
            } else {
                Texts.s(R.string.count_then_name, count, Data.displayOf(name))
            }
        }
        return Texts.s(R.string.codex_chain_line_also, p.display, spine.size, names, also)
    }

    /** One short line of scene setting for each site, so a place is more than a price */
    fun flavour(site: String): String = when (site) {
        "Lumberyard" -> Texts.s(R.string.codex_flavour_Lumberyard)
        "Farm" -> Texts.s(R.string.codex_flavour_Farm)
        "Quarry" -> Texts.s(R.string.codex_flavour_Quarry)
        "Blacksmith" -> Texts.s(R.string.codex_flavour_Blacksmith)
        "Furnace" -> Texts.s(R.string.codex_flavour_Furnace)
        "Workshop" -> Texts.s(R.string.codex_flavour_Workshop)
        "Mine" -> Texts.s(R.string.codex_flavour_Mine)
        "Jeweler" -> Texts.s(R.string.codex_flavour_Jeweler)
        else -> ""
    }

    // ---- joining words --------------------------------------------------------------------

    private fun join(parts: List<String>): String =
        parts.joinToString(Texts.s(R.string.list_separator))

    /** two whole sentences, each already ending in a full stop, joined by a space */
    private fun sentence(first: String, second: String): String =
        Texts.s(R.string.codex_join, first, second)
}
