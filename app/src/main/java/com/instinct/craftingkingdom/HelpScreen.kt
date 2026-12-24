package com.instinct.craftingkingdom

/**
 * The help screen, built without a Context so its rows can be tested on their own.
 *
 * Two things were nowhere inside the game: how to move around it, and what each screen holds. A
 * player who has never seen it has to guess both from the map, and a gesture that is not said out
 * loud may as well not exist.
 *
 * It is kept honest by a test rather than by hand: HelpCoverage maps every row the game builds that
 * does something to the line here that describes it, and HelpCoverageTest renders every screen and
 * fails on a row with no line. A round that adds a row therefore has to describe it.
 */
fun helpRows(navigate: (Screen) -> Unit): List<Item> {
    val items = mutableListOf<Item>()

    items.add(Item(Texts.s(R.string.help_header), isHeading = true))

    items.add(Item(Texts.s(R.string.help_heading_moving), isHeading = true))
    items.add(Item(Texts.s(R.string.help_move)))
    items.add(Item(Texts.s(R.string.help_choose)))
    items.add(Item(Texts.s(R.string.help_headings)))
    items.add(Item(Texts.s(R.string.help_top)))
    items.add(Item(Texts.s(R.string.help_message)))
    items.add(Item(Texts.s(R.string.help_back)))
    items.add(Item(Texts.s(R.string.help_sound)))

    // the rules that act on their own, and the rows that report on them: they are the ones a
    // player never finds by exploring, because they do something while he is not looking
    items.add(Item(Texts.s(R.string.help_heading_rules), isHeading = true))
    items.add(Item(Texts.s(R.string.help_rule_blocked)))
    items.add(Item(Texts.s(R.string.help_rule_restart)))
    items.add(Item(Texts.s(R.string.help_rule_keep_clear)))
    items.add(Item(Texts.s(R.string.help_rule_safe_sell)))
    items.add(Item(Texts.s(R.string.help_rule_watcher)))
    items.add(Item(Texts.s(R.string.help_rule_blocked_notifications)))
    items.add(Item(Texts.s(R.string.help_rule_test_alert)))

    items.add(Item(Texts.s(R.string.help_heading_screens), isHeading = true))
    items.add(Item(Texts.s(R.string.help_screen_map)))
    items.add(Item(Texts.s(R.string.help_screen_map_more)))
    items.add(Item(Texts.s(R.string.help_screen_options)))
    items.add(Item(Texts.s(R.string.help_screen_options_more)))
    items.add(Item(Texts.s(R.string.help_screen_city)))
    items.add(Item(Texts.s(R.string.help_screen_city_more)))
    items.add(Item(Texts.s(R.string.help_screen_castle)))
    items.add(Item(Texts.s(R.string.help_screen_boosts)))
    items.add(Item(Texts.s(R.string.help_screen_princess)))
    items.add(Item(Texts.s(R.string.help_screen_estate)))
    items.add(Item(Texts.s(R.string.help_screen_site)))
    items.add(Item(Texts.s(R.string.help_screen_site_more)))
    items.add(Item(Texts.s(R.string.help_screen_picker)))
    items.add(Item(Texts.s(R.string.help_screen_codex)))
    items.add(Item(Texts.s(R.string.help_screen_statistics)))
    items.add(Item(Texts.s(R.string.help_screen_messages)))
    items.add(Item(Texts.s(R.string.help_screen_restore)))
    items.add(Item(Texts.s(R.string.help_screen_help)))

    items.add(Item(Texts.s(R.string.back_to_map)) { navigate(Screen.Map) })
    return items
}
