package dev.habita.app.feature.expense.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MoneyDueTest {
    private fun day(text: String) = Day.parse(text)!!

    private val claude = Bill(id = "c", name = "Claude Pro", amountPaise = 239_900, day = 4, via = "Card")
    private val loan = Bill(id = "m", name = "mpokket", amountPaise = 66_500, day = 11, via = "GPay autopay", until = "2027-04")
    private val purifier = Bill(id = "f", name = "Return purifier", amountPaise = 70_700, day = 5, from = "2027-01", until = "2027-01", note = "Furlenco app")

    @Test
    fun daysRoundTrip() {
        listOf("1970-01-01", "2000-02-29", "2026-12-19", "2027-03-01", "2100-12-31").forEach {
            val d = day(it)
            assertEquals(d, Day.ofEpochDay(d.epochDay))
            assertEquals(it, d.toString())
        }
        assertEquals(0L, day("1970-01-01").epochDay)
        assertEquals(day("2027-01-01"), day("2026-12-31").plus(1))
        assertNull(Day.parse("2027-02-29"))
        assertNull(Day.parse("2027-13-01"))
    }

    @Test
    fun monthlyBillComesNextMonthOncePassed() {
        assertEquals(day("2027-01-04"), claude.nextDue(day("2026-12-19")))
        assertEquals(day("2027-01-04"), claude.nextDue(day("2027-01-04")))
        assertEquals(day("2027-02-04"), claude.nextDue(day("2027-01-05")))
    }

    @Test
    fun day31FallsOnTheLastDayOfShortMonths() {
        val rent = Bill(name = "Rent", amountPaise = 1, day = 31)
        assertEquals(day("2027-02-28"), rent.nextDue(day("2027-02-01")))
        assertEquals(day("2028-02-29"), rent.nextDue(day("2028-02-01")))
        assertEquals(day("2027-04-30"), rent.nextDue(day("2027-04-01")))
    }

    @Test
    fun billWithAnEndStopsAndKnowsItsLastOne() {
        assertEquals(day("2027-04-11"), loan.nextDue(day("2027-03-12")))
        assertTrue(loan.isLast(day("2027-04-11")))
        assertFalse(loan.isLast(day("2027-03-11")))
        assertNull(loan.nextDue(day("2027-04-12")))
        assertEquals(listOf(loan), ended(listOf(loan, claude), day("2027-05-01")))
    }

    @Test
    fun oneTimeBillOnlyInItsMonth() {
        assertTrue(purifier.once)
        assertEquals(day("2027-01-05"), purifier.nextDue(day("2026-12-19")))
        assertNull(purifier.nextDue(day("2027-01-06")))
        assertFalse(purifier.isLast(day("2027-01-05")))
    }

    @Test
    fun upcomingIsSoonestFirstAndTotalSkipsOneTime() {
        val list = upcoming(listOf(loan, purifier, claude), day("2026-12-19"))
        assertEquals(listOf("Claude Pro", "Return purifier", "mpokket"), list.map { it.bill.name })
        assertEquals(239_900L + 66_500L, monthlyTotal(listOf(loan, purifier, claude), day("2026-12-19")))
    }

    @Test
    fun reminderSaysTodayAndTomorrow() {
        val text = reminderText(listOf(claude, purifier, loan), emptyList(), day("2027-01-04"))
        assertEquals("Today: Claude Pro ₹2,399 (Card)\nTomorrow: Return purifier ₹707. Furlenco app", text)
        assertNull(reminderText(listOf(claude), emptyList(), day("2027-01-10")))
    }

    @Test
    fun reminderMarksLastPaymentAndTheDayAfter() {
        assertEquals("Tomorrow: mpokket ₹665 (GPay autopay). Last one", reminderText(listOf(loan), emptyList(), day("2027-04-10")))
        assertEquals("mpokket is done. No more ₹665 a month.", reminderText(listOf(loan), emptyList(), day("2027-04-12")))
    }

    @Test
    fun lentMoneyIsAskedForEveryThreeDaysUntilBack() {
        val shiv = Lent(person = "Shiv", amountPaise = 100_000, lentOn = "2026-12-02")
        // No due date: a week after lending, then every 3 days.
        assertFalse(shiv.askOn(day("2026-12-08")))
        assertTrue(shiv.askOn(day("2026-12-09")))
        assertFalse(shiv.askOn(day("2026-12-10")))
        assertTrue(shiv.askOn(day("2026-12-12")))
        assertEquals("Shiv owes you ₹1,000 since 2 Dec. Ask today.", reminderText(emptyList(), listOf(shiv), day("2026-12-12")))
        assertFalse(shiv.copy(returnedOn = "2026-12-11").askOn(day("2026-12-12")))
        val withDate = shiv.copy(dueOn = "2026-12-20")
        assertFalse(withDate.askOn(day("2026-12-09")))
        assertTrue(withDate.askOn(day("2026-12-20")))
        assertTrue(withDate.askOn(day("2026-12-23")))
    }

    @Test
    fun savedValuesRoundTrip() {
        assertEquals(loan, Bill.decode("m", loan.encode()))
        assertNull(Bill.decode("x", "not json"))
        val lent = Lent(id = "l", person = "A", amountPaise = 5, lentOn = "2026-12-19")
        assertEquals(lent, Lent.decode("l", lent.encode()))
    }

    @Test
    fun labels() {
        assertEquals("Today", whenLabel(day("2027-01-04"), day("2027-01-04")))
        assertEquals("Tomorrow", whenLabel(day("2027-01-05"), day("2027-01-04")))
        assertEquals("In 3 days", whenLabel(day("2027-01-07"), day("2027-01-04")))
        assertEquals("11 Jan", whenLabel(day("2027-01-11"), day("2027-01-04")))
        assertEquals("Apr 2027", shortMonth(YearMonth(2027, 4)))
    }
}