package com.instinct.craftingkingdom

/**
 * Which help line describes which row.
 *
 * The help screen was written in round one and corrected in round two, and five rounds of rows
 * went into the game without a word here, so it described a game that no longer existed. A screen
 * that is checked by hand goes stale; this is the table the test checks instead.
 *
 * Every row that does something, on every screen, is named here with the help row that describes
 * it. [HelpCoverageTest] renders each screen builder, takes the rows that act, adjust or take
 * typing, and fails when one of them is not in this table. A round that adds a row therefore has
 * to describe it, or the build fails with the row's own words.
 *
 * The Options rows are the exception, because that screen reads the phone's settings and cannot be
 * built without one: they are listed in [optionsRows] and the test checks each of them is still a
 * row the Options screen builds.
 */
object HelpCoverage {

    /**
     * Strings that only join other strings, so they describe nothing on their own. A row built out
     * of two of these plus a good is described by the row that says what the good is.
     */
    val passThrough: Set<Int> = setOf(
        R.string.picker_join,
        R.string.codex_join,
        R.string.onboard_join,
        R.string.list_separator,
        R.string.count_then_name,
        R.string.chain_item_separator,
        R.string.chain_separator,
        R.string.picker_chosen,
        R.string.picker_can_run,
        R.string.picker_needs,
        R.string.picker_need_count,
        R.string.picker_rate_more,
        R.string.picker_rate_less,
        R.string.picker_rate_same,
        R.string.picker_rate_only,
        R.string.rate_per_minute,
        R.string.rate_under_a_minute,
        R.string.map_hours_many,
        R.string.map_hours_one,
        R.string.map_hours_under,
        R.string.boost_nothing_today
    )

    /** the rows the screens build, each under the help line that describes it */
    val screenRows: List<Pair<Int, List<Int>>> = listOf(
        R.string.help_back to listOf(
            R.string.back_to_map,
            R.string.back
        ),
        R.string.help_screen_map to listOf(
            R.string.nav_options,
            R.string.nav_city,
            R.string.nav_castle,
            R.string.nav_boosts,
            R.string.nav_princess,
            R.string.nav_estate,
            R.string.nav_codex,
            R.string.nav_statistics,
            R.string.nav_help,
            R.string.nav_chest,
            R.string.loc_buy_ask,
            R.string.loc_price_have,
            R.string.loc_price_have_hours,
            R.string.loc_price_short,
            R.string.loc_price_short_hours,
            R.string.loc_yours
        ),
        R.string.help_rule_restart to listOf(
            R.string.restart_all_map_row,
            R.string.restart_all_map_row_one,
            R.string.restart_all_row,
            R.string.restart_all_row_one,
            R.string.auto_restart_on,
            R.string.auto_restart_off
        ),
        R.string.help_rule_keep_clear to listOf(
            R.string.keep_store_clear_on,
            R.string.keep_store_clear_off
        ),
        R.string.help_rule_safe_sell to listOf(
            R.string.city_sell_keep,
            R.string.city_sell_keep_none,
            R.string.sell_all_but_estate
        ),
        R.string.help_screen_city to listOf(
            R.string.sell_everything,
            R.string.sell_everything_estate,
            R.string.sell_an_amount,
            R.string.undo_sale_one,
            R.string.undo_sale_many,
            R.string.extend_storage,
            R.string.big_spend_storage,
            R.string.city_line,
            R.string.city_line_estate,
            R.string.sell_pick_line,
            R.string.sell_for,
            R.string.sell_quick_half,
            R.string.sell_quick_all,
            R.string.sell_amount_ask,
            R.string.sell_amount_do,
            R.string.sell_clear
        ),
        R.string.help_screen_castle to listOf(
            R.string.claim_all_row,
            R.string.claim_all_row_one,
            R.string.quest_category_show,
            R.string.quest_category_selected,
            R.string.quest_progress_claim,
            R.string.quest_reroll,
            R.string.ascend,
            R.string.ascend_ask,
            R.string.ascend_ask_nothing,
            R.string.ascend_cancel
        ),
        R.string.help_screen_boosts to listOf(
            R.string.codex_boost_line,
            R.string.codex_boost_locked,
            R.string.big_spend_boost
        ),
        R.string.help_screen_princess to listOf(
            R.string.princess_take
        ),
        R.string.help_screen_estate to listOf(
            R.string.estate_build_goods,
            R.string.estate_build_gold_enough,
            R.string.estate_build_gold_short,
            R.string.big_spend_estate
        ),
        R.string.help_screen_site to listOf(
            R.string.place_free_slot_row,
            R.string.place_free_slot_row_one,
            R.string.slot_empty,
            R.string.slot_producing,
            R.string.slot_producing_many,
            R.string.slot_producing_automated,
            R.string.slot_producing_automated_many,
            R.string.slot_idle,
            R.string.slot_idle_automated,
            R.string.slot_idle_needs,
            R.string.slot_idle_needs_named,
            R.string.slot_idle_store_full,
            R.string.slot_change_product,
            R.string.automation_buy,
            R.string.automation_restart_free,
            R.string.buy_slot,
            R.string.big_spend_slot
        ),
        R.string.help_screen_picker to listOf(
            R.string.product_line,
            R.string.product_line_needs_worth,
            R.string.product_line_desc_needs_worth,
            R.string.product_line_desc,
            R.string.product_line_desc_needs,
            R.string.product_line_needs,
            R.string.product_locked_line,
            R.string.product_locked_line_desc
        ),
        R.string.help_screen_codex to listOf(
            R.string.codex_find_row,
            R.string.codex_find_result,
            R.string.codex_find_result_plain,
            R.string.codex_find_clear,
            R.string.codex_section_show,
            R.string.codex_section_showing,
            R.string.codex_site_row
        ),
        R.string.help_screen_messages to listOf(
            R.string.messages_repeat
        ),
        R.string.help_screen_restore to listOf(
            R.string.restore_copy,
            R.string.restore_cancel
        )
    )

    /**
     * The Options rows, which need a phone to build. The test reads them out of the Options branch
     * of MainActivity instead, so a row added there without a line here still fails.
     */
    val optionsRows: List<Pair<Int, List<Int>>> = listOf(
        R.string.help_screen_options to listOf(
            R.string.options_header_on,
            R.string.options_header_off,
            R.string.language_row_system,
            R.string.language_row_set,
            R.string.music_slider,
            R.string.music_row_on,
            R.string.music_row_muted,
            R.string.sfx_slider,
            R.string.sfx_row_on,
            R.string.sfx_row_muted,
            R.string.notifications_toggle_on,
            R.string.notifications_toggle_off,
            R.string.export_save,
            R.string.import_save,
            R.string.import_save_ask,
            R.string.import_save_cancel,
            R.string.options_restore_row,
            R.string.options_messages_row,
            R.string.last_problem_none,
            R.string.last_problem_row,
            R.string.last_problem_export,
            R.string.version_row
        ),
        R.string.help_rule_watcher to listOf(
            R.string.options_watch_alive,
            R.string.options_watch_never,
            R.string.options_watch_off,
            R.string.options_watch_stale,
            R.string.watch_now_store,
            R.string.watch_now_store_empty,
            R.string.watch_now_store_full,
            R.string.watch_now_no_automation,
            R.string.watch_now_one_automation,
            R.string.watch_now_automations
        ),
        R.string.help_rule_blocked_notifications to listOf(
            R.string.options_blocked_row,
            R.string.options_silenced_row
        ),
        R.string.help_rule_test_alert to listOf(
            R.string.options_test_alert_row
        )
    )

    /** every row id the help names, and the help row that names it */
    val describedBy: Map<Int, Int> =
        (screenRows + optionsRows)
            .flatMap { (help, rows) -> rows.map { it to help } }
            .toMap()

    fun helpFor(row: Int): Int? = describedBy[row]
}
