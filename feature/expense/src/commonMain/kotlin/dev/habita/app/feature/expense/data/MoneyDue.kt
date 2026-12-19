package dev.habita.app.feature.expense.data

import dev.habita.app.shared.api.SyncJson
import kotlinx.serialization.Serializable

/**
 * A payment that comes back on a set day, such as a subscription, an autopay or a loan instalment.
 * [day] is the day of the month (a 31 in a short month falls on its last day). [from] and [until]
 * are months as "2027-01"; blank means no start or no end. A one-time payment has the same month
 * in both. [via] says how it is paid, such as "GPay autopay".
 */
@Serializable
internal data class Bill(
    val id: String = "",
    val name: String,
    val amountPaise: Long,
    val day: Int,
    val via: String = "",
    val from: String = "",
    val until: String = "",
    val note: String = "",
) {
    val once: Boolean get() = from.isNotBlank() && from == until

    private fun runsIn(month: YearMonth): Boolean {
        val start = parseMonth(from)
        val end = parseMonth(until)
        return (start == null || month >= start) && (end == null || month <= end)
    }

    /** The day it is paid in [month], or `null` when it doesn't run that month. */
    fun dueIn(month: YearMonth): Day? = if (runsIn(month)) Day(month.year, month.month, day.coerceIn(1, daysIn(month))) else null

    /** The next time it is paid, on [today] or later, or `null` when it has ended. */
    fun nextDue(today: Day): Day? {
        val end = parseMonth(until)
        var month = YearMonth(today.year, today.month)
        repeat(MONTHS_AHEAD) {
            if (end != null && month > end) return null
            dueIn(month)?.let { if (it >= today) return it }
            month = month.next()
        }
        return null
    }

    /** Whether the payment on [due] is the last one, so a loan can say it is nearly done. */
    fun isLast(due: Day): Boolean = !once && parseMonth(until) == YearMonth(due.year, due.month)

    /** The day of the very last payment, or `null` when it has no end. */
    fun lastDue(): Day? = parseMonth(until)?.let { dueIn(it) }

    fun encode(): String = SyncJson.encodeToString(serializer(), this)

    companion object {
        const val PREFIX = "bill@"
        private const val MONTHS_AHEAD = 36

        fun decode(id: String, value: String): Bill? =
            runCatching { SyncJson.decodeFromString(serializer(), value) }.getOrNull()?.copy(id = id)
    }
}

/**
 * Money lent to someone. Dates are days as "2026-12-19". Until [returnedOn] is set, Habita keeps
 * asking to collect it: from [dueOn], or a week after [lentOn] when there is no due date.
 */
@Serializable
internal data class Lent(
    val id: String = "",
    val person: String,
    val amountPaise: Long,
    val lentOn: String,
    val dueOn: String = "",
    val returnedOn: String = "",
) {
    val open: Boolean get() = returnedOn.isBlank()

    /** The first day to ask for it back. */
    fun askFrom(): Day? = Day.parse(dueOn) ?: Day.parse(lentOn)?.plus(WEEK)

    /** Whether to ask for it back on [today]: on the first day, then every [EVERY] days. */
    fun askOn(today: Day): Boolean {
        if (!open) return false
        val start = askFrom() ?: return false
        val since = today.epochDay - start.epochDay
        return since >= 0 && since % EVERY == 0L
    }

    fun encode(): String = SyncJson.encodeToString(serializer(), this)

    companion object {
        const val PREFIX = "lent@"
        const val EVERY = 3
        private const val WEEK = 7

        fun decode(id: String, value: String): Lent? =
            runCatching { SyncJson.decodeFromString(serializer(), value) }.getOrNull()?.copy(id = id)
    }
}

/** A calendar day, with no time or time zone. */
internal data class Day(val year: Int, val month: Int, val day: Int) : Comparable<Day> {
    /** Days since 1 January 1970. */
    val epochDay: Long
        get() {
            // Howard Hinnant's days-from-civil.
            val y = if (month <= 2) year - 1 else year
            val era = (if (y >= 0) y else y - 399) / 400
            val yoe = y - era * 400
            val mp = (month + 9) % 12
            val doy = (153 * mp + 2) / 5 + day - 1
            val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
            return era * 146097L + doe - 719468
        }

    fun plus(days: Int): Day = ofEpochDay(epochDay + days)

    override fun compareTo(other: Day): Int = epochDay.compareTo(other.epochDay)

    override fun toString(): String = "${year.toString().padStart(4, '0')}-${month.toString().padStart(2, '0')}-${day.toString().padStart(2, '0')}"

    companion object {
        fun ofEpochDay(epochDay: Long): Day {
            val z = epochDay + 719468
            val era = (if (z >= 0) z else z - 146096) / 146097
            val doe = z - era * 146097
            val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
            val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
            val mp = (5 * doy + 2) / 153
            val d = (doy - (153 * mp + 2) / 5 + 1).toInt()
            val m = (if (mp < 10) mp + 3 else mp - 9).toInt()
            val y = (yoe + era * 400 + if (m <= 2) 1 else 0).toInt()
            return Day(y, m, d)
        }

        fun parse(text: String): Day? {
            val parts = text.trim().split('-')
            if (parts.size != 3) return null
            val year = parts[0].toIntOrNull() ?: return null
            val month = parts[1].toIntOrNull()?.takeIf { it in 1..12 } ?: return null
            val day = parts[2].toIntOrNull()?.takeIf { it in 1..daysIn(YearMonth(year, month)) } ?: return null
            return Day(year, month, day)
        }

        /** The day holding [millis], in the device's time zone. */
        fun of(millis: Long): Day {
            val month = monthOf(millis)
            val day = ((startOfDay(millis) - startOf(month) + DAY_MILLIS / 2) / DAY_MILLIS).toInt() + 1
            return Day(month.year, month.month, day)
        }
    }
}

internal fun daysIn(month: YearMonth): Int = when (month.month) {
    2 -> if (month.year % 4 == 0 && (month.year % 100 != 0 || month.year % 400 == 0)) 29 else 28
    4, 6, 9, 11 -> 30
    else -> 31
}

/** "2027-04" as a month, or `null` when blank or not a month. */
internal fun parseMonth(text: String): YearMonth? {
    val parts = text.trim().split('-')
    if (parts.size != 2) return null
    val year = parts[0].toIntOrNull() ?: return null
    val month = parts[1].toIntOrNull()?.takeIf { it in 1..12 } ?: return null
    return YearMonth(year, month)
}

internal fun monthKey(month: YearMonth): String = "${month.year.toString().padStart(4, '0')}-${month.month.toString().padStart(2, '0')}"

private val MONTH_NAMES = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

/** "Apr 2027". */
internal fun shortMonth(month: YearMonth): String = "${MONTH_NAMES[month.month - 1]} ${month.year}"

/** "4 Jan". */
internal fun shortDay(day: Day): String = "${day.day} ${MONTH_NAMES[day.month - 1]}"

/** "Today", "Tomorrow", "In 3 days" or "4 Jan". */
internal fun whenLabel(due: Day, today: Day): String = when (val days = due.epochDay - today.epochDay) {
    0L -> "Today"
    1L -> "Tomorrow"
    in 2L..6L -> "In $days days"
    else -> shortDay(due)
}

/** One bill's next payment, for lists. */
internal data class DueBill(val bill: Bill, val due: Day) {
    val last: Boolean get() = bill.isLast(due)
}

/** Every bill still to come, soonest first. */
internal fun upcoming(bills: List<Bill>, today: Day): List<DueBill> =
    bills.mapNotNull { bill -> bill.nextDue(today)?.let { DueBill(bill, it) } }.sortedWith(compareBy({ it.due }, { it.bill.name }))

/** Bills with no payment left. */
internal fun ended(bills: List<Bill>, today: Day): List<Bill> = bills.filter { it.nextDue(today) == null }.sortedBy { it.name }

/** What a bill costs a month once it is running: one-time bills don't count. */
internal fun monthlyTotal(bills: List<Bill>, today: Day): Long =
    bills.filter { !it.once && it.nextDue(today) != null }.sumOf { it.amountPaise }

/**
 * The 9 am reminder for [today]: bills due today or tomorrow, a bill whose last payment was
 * yesterday, and money to ask back. `null` when there is nothing to say.
 */
internal fun reminderText(bills: List<Bill>, lent: List<Lent>, today: Day): String? {
    val lines = mutableListOf<String>()
    val tomorrow = today.plus(1)
    for (due in upcoming(bills, today)) {
        if (due.due > tomorrow) break
        val whenText = if (due.due == today) "Today" else "Tomorrow"
        val how = due.bill.via.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
        val amount = if (due.bill.amountPaise > 0) " ${formatRupees(due.bill.amountPaise)}" else ""
        val extra = when {
            due.bill.note.isNotBlank() -> ". ${due.bill.note}"
            due.last -> ". Last one"
            else -> ""
        }
        lines += "$whenText: ${due.bill.name}$amount$how$extra"
    }
    bills.filter { !it.once && it.lastDue()?.plus(1) == today }.sortedBy { it.name }.forEach {
        lines += "${it.name} is done. No more ${formatRupees(it.amountPaise)} a month."
    }
    lent.filter { it.askOn(today) }.sortedBy { it.person }.forEach {
        val since = Day.parse(it.lentOn)?.let { day -> " since ${shortDay(day)}" }.orEmpty()
        lines += "${it.person} owes you ${formatRupees(it.amountPaise)}$since. Ask today."
    }
    return lines.takeIf { it.isNotEmpty() }?.joinToString("\n")
}