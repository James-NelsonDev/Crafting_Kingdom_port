package com.instinct.craftingkingdom

/**
 * A minute that has not run out is a minute.
 *
 * The four rows that say how long an automation or a boost has left all worked it out the same
 * wrong way: `(end - now) / 60000` truncates, so a boost with 59 seconds left said "0 minutes left"
 * and one with 61 seconds left said "1 minutes left". Everywhere else a length of time goes through
 * [Durations], which rounds up so it never promises something sooner than it comes; these rows were
 * the only ones that did not, and each of them wrote its own noun after the number.
 *
 * The number and the noun come back together, the noun through [Counts], so a row cannot round one
 * way and count another: a minute with anything left in it is one minute, and it is "1 minute" and
 * never "1 minutes".
 */
object Minutes {

    /** whole minutes left, anything left in a minute counting as one, and never below zero */
    fun count(ms: Long): Int =
        if (ms <= 0L) 0 else ((ms + 59_999L) / 60_000L).toInt()

    /** the same, in the words he hears: "1 minute", "9 minutes" */
    fun left(ms: Long): String = Counts.minutes(count(ms))

    /** the slot rows' word order, unchanged from before this round: "1 more minute", "9 more minutes" */
    fun leftMore(ms: Long): String = Counts.minutesMore(count(ms))
}
