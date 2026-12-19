package dev.habita.app.feature.expense.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.habita.app.core.data.nowMillis
import dev.habita.app.core.theme.HabitaTheme
import dev.habita.app.core.theme.Space
import dev.habita.app.core.ui.Chip
import dev.habita.app.core.ui.Divider
import dev.habita.app.core.ui.Gap
import dev.habita.app.core.ui.HText
import dev.habita.app.core.ui.HabitaCard
import dev.habita.app.core.ui.LabeledField
import dev.habita.app.core.ui.Overline
import dev.habita.app.core.ui.PrimaryButton
import dev.habita.app.core.ui.SecondaryButton
import dev.habita.app.core.ui.TextAction
import dev.habita.app.core.ui.TopBar
import dev.habita.app.feature.expense.data.Bill
import dev.habita.app.feature.expense.data.Day
import dev.habita.app.feature.expense.data.DueBill
import dev.habita.app.feature.expense.data.Lent
import dev.habita.app.feature.expense.data.YearMonth
import dev.habita.app.feature.expense.data.ended
import dev.habita.app.feature.expense.data.formatRupees
import dev.habita.app.feature.expense.data.monthKey
import dev.habita.app.feature.expense.data.monthlyTotal
import dev.habita.app.feature.expense.data.parseMonth
import dev.habita.app.feature.expense.data.parseRupees
import dev.habita.app.feature.expense.data.shortDay
import dev.habita.app.feature.expense.data.shortMonth
import dev.habita.app.feature.expense.data.upcoming
import dev.habita.app.feature.expense.data.whenLabel

/** How far ahead the card on the month looks. */
private const val SOON_DAYS = 10

/** Ways a bill is paid, offered as one-tap choices. */
private val PAID_BY = listOf("GPay autopay", "Google Play", "Card", "UPI", "Cash")

private fun today(): Day = Day.of(nowMillis())

/** One line under a bill's name: when it comes and how it is paid. */
internal fun billDetail(bill: Bill, due: Day?): String {
    val timing = when {
        bill.once && due != null -> "Once, ${shortDay(due)}"
        bill.once -> "Once"
        due != null && bill.isLast(due) -> "Last one, ${shortDay(due)}"
        else -> "${ordinal(bill.day)} of every month" + (parseMonth(bill.until)?.let { ", until ${shortMonth(it)}" }.orEmpty())
    }
    return listOf(timing, bill.via).filter { it.isNotBlank() }.joinToString(" · ")
}

/**
 * On the month: the next bills and what is owed to the owner, so nothing is a surprise. Tapping
 * it opens all bills and money lent.
 */
@Composable
internal fun ComingUpCard(bills: List<Bill>, lent: List<Lent>, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val type = HabitaTheme.typography
    val colors = HabitaTheme.colors
    val today = today()
    val soon = upcoming(bills, today).filter { it.due.epochDay - today.epochDay < SOON_DAYS }.take(3)
    val owed = lent.filter { it.open }.sumOf { it.amountPaise }
    HabitaCard(modifier.fillMaxWidth(), onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Overline("Coming up", Modifier.weight(1f))
            HText("Bills & lent ›", type.caption, color = colors.accent)
        }
        Gap(Space.item)
        when {
            bills.isEmpty() && lent.none { it.open } ->
                HText("Add your monthly bills. Habita reminds you the day before each one.", type.body, color = colors.muted)
            soon.isEmpty() -> HText("Nothing due in the next $SOON_DAYS days.", type.body, color = colors.muted)
            else -> soon.forEachIndexed { index, due ->
                if (index > 0) Gap(Space.inside)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HText(due.bill.name, type.bodyStrong, modifier = Modifier.weight(1f), maxLines = 1)
                    HText(whenLabel(due.due, today), type.caption, color = if (due.due.epochDay - today.epochDay <= 1) colors.accent else colors.muted)
                    Gap(Space.item)
                    HText(formatRupees(due.bill.amountPaise), type.bodyStrong)
                }
            }
        }
        if (owed > 0) {
            Gap(Space.item)
            Divider()
            Gap(Space.item)
            Row(verticalAlignment = Alignment.CenterVertically) {
                HText("Owed to you", type.body, modifier = Modifier.weight(1f))
                HText(formatRupees(owed), type.bodyStrong)
            }
        }
    }
}

/** Every bill, soonest first, and money lent. */
@Composable
internal fun MoneyScreen(
    bills: List<Bill>,
    lent: List<Lent>,
    onBack: () -> Unit,
    onBill: (String?) -> Unit,
    onLent: (String?) -> Unit,
    onReturned: (Lent, Boolean) -> Unit,
) {
    val type = HabitaTheme.typography
    val colors = HabitaTheme.colors
    val today = today()
    val next = upcoming(bills, today)
    val done = ended(bills, today)
    val open = lent.filter { it.open }.sortedBy { it.askFrom() }
    val back = lent.filter { !it.open }.sortedByDescending { it.returnedOn }.take(5)
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Space.screen, vertical = Space.inside),
    ) {
        TopBar("Expenses", onBack)
        Gap(Space.inside)
        HText("Bills & lent", type.headline)
        Gap(Space.tiny)
        HText("A reminder comes at 9 am, the day before each bill.", type.caption, color = colors.muted)

        Gap(Space.section)
        SectionHead("Bills", if (bills.isEmpty()) null else "${formatRupees(monthlyTotal(bills, today))} a month") { onBill(null) }
        Gap(Space.item)
        if (next.isEmpty()) {
            HText("No bills yet. Add rent, subscriptions and autopays.", type.body, color = colors.muted)
        } else {
            RowsCard(next) { due -> BillRow(due, today) { onBill(due.bill.id) } }
        }
        if (done.isNotEmpty()) {
            Gap(Space.card)
            Overline("Ended")
            Gap(Space.item)
            RowsCard(done) { bill ->
                ItemRow(bill.name, billDetail(bill, null), formatRupees(bill.amountPaise), muted = true) { onBill(bill.id) }
            }
        }

        Gap(Space.section)
        SectionHead("Lent money", open.takeIf { it.isNotEmpty() }?.let { list -> "${formatRupees(list.sumOf { it.amountPaise })} owed to you" }) { onLent(null) }
        Gap(Space.item)
        if (open.isEmpty()) {
            HText("Nobody owes you money. Lend some and Habita keeps asking until it's back.", type.body, color = colors.muted)
        } else {
            RowsCard(open) { item ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        ItemRow(item.person, lentDetail(item, today), formatRupees(item.amountPaise)) { onLent(item.id) }
                    }
                }
                Gap(Space.tiny)
                TextAction("Got it back", { onReturned(item, true) })
            }
        }
        if (back.isNotEmpty()) {
            Gap(Space.card)
            Overline("Paid back")
            Gap(Space.item)
            RowsCard(back) { item ->
                val on = Day.parse(item.returnedOn)?.let { "Back on ${shortDay(it)}" }.orEmpty()
                ItemRow(item.person, on, formatRupees(item.amountPaise), muted = true) { onLent(item.id) }
            }
        }
        Gap(Space.section)
    }
}

private fun lentDetail(item: Lent, today: Day): String {
    val since = Day.parse(item.lentOn)?.let { "Since ${shortDay(it)}" }
    val ask = item.askFrom()?.let { if (it > today) "ask from ${shortDay(it)}" else "ask now" }
    return listOfNotNull(since, ask).joinToString(" · ")
}

@Composable
private fun SectionHead(title: String, detail: String?, onAdd: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Overline(title)
            if (detail != null) HText(detail, HabitaTheme.typography.caption, color = HabitaTheme.colors.muted)
        }
        TextAction("Add", onAdd)
    }
}

/** Items in one card, with a line between them. */
@Composable
private fun <T> RowsCard(items: List<T>, row: @Composable ColumnScope.(T) -> Unit) {
    HabitaCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = Space.card, vertical = Space.inside)) {
        items.forEachIndexed { index, item ->
            if (index > 0) Divider()
            Column(Modifier.padding(vertical = Space.inside)) { row(item) }
        }
    }
}

@Composable
private fun BillRow(due: DueBill, today: Day, onClick: () -> Unit) {
    val colors = HabitaTheme.colors
    val days = due.due.epochDay - today.epochDay
    ItemRow(
        title = due.bill.name,
        detail = billDetail(due.bill, due.due),
        amount = formatRupees(due.bill.amountPaise),
        whenText = whenLabel(due.due, today),
        whenColor = if (days <= 1) colors.accent else colors.muted,
        onClick = onClick,
    )
}

@Composable
private fun ItemRow(
    title: String,
    detail: String,
    amount: String,
    muted: Boolean = false,
    whenText: String? = null,
    whenColor: androidx.compose.ui.graphics.Color = HabitaTheme.colors.muted,
    onClick: () -> Unit,
) {
    val type = HabitaTheme.typography
    val colors = HabitaTheme.colors
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = "Edit $title", onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            HText(title, type.bodyStrong, color = if (muted) colors.muted else colors.text, maxLines = 1)
            if (detail.isNotBlank()) HText(detail, type.caption, color = colors.muted, maxLines = 2)
        }
        Gap(Space.item)
        Column(horizontalAlignment = Alignment.End) {
            HText(amount, type.bodyStrong, color = if (muted) colors.muted else colors.text)
            if (whenText != null) HText(whenText, type.caption, color = whenColor)
        }
    }
}

/** A value with ‹ and › either side, such as a day of the month. */
@Composable
private fun StepRow(label: String, onPrevious: () -> Unit, onNext: () -> Unit, canGoBack: Boolean = true, canGoOn: Boolean = true) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        SecondaryButton("‹", onPrevious, Modifier.padding(end = Space.item), enabled = canGoBack)
        HText(label, HabitaTheme.typography.bodyStrong, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
        SecondaryButton("›", onNext, Modifier.padding(start = Space.item), enabled = canGoOn)
    }
}

/** Adding a bill ([bill] `null`) or changing one. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BillForm(bill: Bill?, onBack: () -> Unit, onSave: (Bill) -> Unit, onDelete: (String) -> Unit) {
    val type = HabitaTheme.typography
    val colors = HabitaTheme.colors
    val thisMonth = today().let { YearMonth(it.year, it.month) }
    var name by remember(bill?.id) { mutableStateOf(bill?.name.orEmpty()) }
    var amountText by remember(bill?.id) { mutableStateOf(bill?.let { amountText(it.amountPaise) }.orEmpty()) }
    var day by remember(bill?.id) { mutableStateOf(bill?.day ?: today().day) }
    var once by remember(bill?.id) { mutableStateOf(bill?.once ?: false) }
    var ends by remember(bill?.id) { mutableStateOf(bill != null && !bill.once && bill.until.isNotBlank()) }
    var month by remember(bill?.id) { mutableStateOf(parseMonth(bill?.until.orEmpty()) ?: thisMonth) }
    var via by remember(bill?.id) { mutableStateOf(bill?.via.orEmpty()) }
    var note by remember(bill?.id) { mutableStateOf(bill?.note.orEmpty()) }
    var confirmDelete by remember(bill?.id) { mutableStateOf(false) }
    val amount = parseRupees(amountText)
    val nameFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (bill == null) nameFocus.requestFocus() }
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space.screen, vertical = Space.inside),
        ) {
            TopBar("Bills & lent", onBack)
            Gap(Space.inside)
            HText(if (bill == null) "Add bill" else "Edit bill", type.headline)
            Gap(Space.card)
            LabeledField(
                label = "What",
                value = name,
                onValueChange = { name = it },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                fieldModifier = Modifier.focusRequester(nameFocus),
            )
            Gap(Space.card)
            LabeledField(
                label = "Amount (₹)",
                value = amountText,
                onValueChange = { text -> amountText = text.filter { it.isDigit() || it == '.' } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            )
            Gap(Space.section)
            Row(horizontalArrangement = Arrangement.spacedBy(Space.item)) {
                Chip("Every month", selected = !once, onClick = { once = false }, modifier = Modifier.weight(1f))
                Chip("Just once", selected = once, onClick = { once = true }, modifier = Modifier.weight(1f))
            }
            Gap(Space.section)
            Overline(if (once) "Day" else "Day of the month")
            Gap(Space.item)
            StepRow(
                label = if (once) shortDay(Day(month.year, month.month, day.coerceAtMost(dev.habita.app.feature.expense.data.daysIn(month)))) else ordinal(day),
                onPrevious = { day = if (day <= 1) 31 else day - 1 },
                onNext = { day = if (day >= 31) 1 else day + 1 },
            )
            if (once) {
                Gap(Space.item)
                StepRow(shortMonth(month), { month = month.previous() }, { month = month.next() }, canGoBack = month > thisMonth)
            } else {
                Gap(Space.section)
                Overline("Ends")
                Gap(Space.item)
                Row(horizontalArrangement = Arrangement.spacedBy(Space.item)) {
                    Chip("Never", selected = !ends, onClick = { ends = false }, modifier = Modifier.weight(1f))
                    Chip("Last payment in…", selected = ends, onClick = { ends = true }, modifier = Modifier.weight(1f))
                }
                if (ends) {
                    Gap(Space.item)
                    StepRow(shortMonth(month), { month = month.previous() }, { month = month.next() }, canGoBack = month > thisMonth)
                }
            }
            Gap(Space.section)
            Overline("Paid by")
            Gap(Space.item)
            val choices = (if (via.isNotBlank() && via !in PAID_BY) listOf(via) else emptyList()) + PAID_BY
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.inside), verticalArrangement = Arrangement.spacedBy(Space.inside)) {
                choices.forEach { choice -> SmallPill(choice, selected = via == choice) { via = if (via == choice) "" else choice } }
            }
            Gap(Space.section)
            LabeledField(
                label = "Note (optional)",
                value = note,
                onValueChange = { note = it },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            )
            if (bill != null) {
                Gap(Space.section)
                SecondaryButton(
                    text = if (confirmDelete) "Tap again to delete" else "Delete",
                    onClick = { if (confirmDelete) onDelete(bill.id) else confirmDelete = true },
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.error,
                )
            }
            Gap(Space.card)
        }
        PrimaryButton(
            text = when {
                name.isBlank() -> "Name the bill"
                amount == null -> "Enter an amount"
                else -> "Save"
            },
            onClick = {
                if (amount != null && name.isNotBlank()) {
                    onSave(
                        Bill(
                            id = bill?.id.orEmpty(),
                            name = name.trim(),
                            amountPaise = amount,
                            day = day,
                            via = via,
                            from = if (once) monthKey(month) else bill?.from?.takeIf { !bill.once }.orEmpty(),
                            until = if (once || ends) monthKey(month) else "",
                            note = note.trim(),
                        ),
                    )
                }
            },
            enabled = amount != null && name.isNotBlank(),
            modifier = Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.item),
        )
    }
}

/** Adding money lent ([lent] `null`) or changing it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LentForm(lent: Lent?, onBack: () -> Unit, onSave: (Lent) -> Unit, onDelete: (String) -> Unit, onReturned: (Lent, Boolean) -> Unit) {
    val type = HabitaTheme.typography
    val colors = HabitaTheme.colors
    val today = today()
    var person by remember(lent?.id) { mutableStateOf(lent?.person.orEmpty()) }
    var amountText by remember(lent?.id) { mutableStateOf(lent?.let { amountText(it.amountPaise) }.orEmpty()) }
    var lentOn by remember(lent?.id) { mutableStateOf(Day.parse(lent?.lentOn.orEmpty()) ?: today) }
    var dueOn by remember(lent?.id) { mutableStateOf(Day.parse(lent?.dueOn.orEmpty())) }
    var confirmDelete by remember(lent?.id) { mutableStateOf(false) }
    val amount = parseRupees(amountText)
    val nameFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (lent == null) nameFocus.requestFocus() }
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space.screen, vertical = Space.inside),
        ) {
            TopBar("Bills & lent", onBack)
            Gap(Space.inside)
            HText(if (lent == null) "Lend money" else "Money lent", type.headline)
            Gap(Space.card)
            LabeledField(
                label = "Who",
                value = person,
                onValueChange = { person = it },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                fieldModifier = Modifier.focusRequester(nameFocus),
            )
            Gap(Space.card)
            LabeledField(
                label = "Amount (₹)",
                value = amountText,
                onValueChange = { text -> amountText = text.filter { it.isDigit() || it == '.' } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            )
            Gap(Space.section)
            Overline("Lent on")
            Gap(Space.item)
            StepRow(
                label = if (lentOn == today) "Today" else shortDay(lentOn),
                onPrevious = { lentOn = lentOn.plus(-1) },
                onNext = { lentOn = lentOn.plus(1) },
                canGoOn = lentOn < today,
            )
            Gap(Space.section)
            Overline("Ask for it back")
            Gap(Space.item)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.inside), verticalArrangement = Arrangement.spacedBy(Space.inside)) {
                SmallPill("In a week", selected = dueOn == null) { dueOn = null }
                listOf("In 2 weeks" to 14, "In a month" to 30).forEach { (label, days) ->
                    SmallPill(label, selected = dueOn == lentOn.plus(days)) { dueOn = lentOn.plus(days) }
                }
            }
            if (dueOn != null) {
                Gap(Space.item)
                StepRow(shortDay(dueOn!!), { dueOn = dueOn!!.plus(-1) }, { dueOn = dueOn!!.plus(1) }, canGoBack = dueOn!! > lentOn)
            }
            Gap(Space.tiny)
            HText("Then a reminder every ${Lent.EVERY} days until it's back.", type.caption, color = colors.muted)
            if (lent != null) {
                Gap(Space.section)
                SecondaryButton(
                    text = if (lent.open) "Got it back" else "Not back yet",
                    onClick = {
                        onReturned(lent, lent.open)
                        onBack()
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Gap(Space.item)
                SecondaryButton(
                    text = if (confirmDelete) "Tap again to delete" else "Delete",
                    onClick = { if (confirmDelete) onDelete(lent.id) else confirmDelete = true },
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.error,
                )
            }
            Gap(Space.card)
        }
        PrimaryButton(
            text = when {
                person.isBlank() -> "Who did you lend to?"
                amount == null || amount <= 0 -> "Enter an amount"
                else -> "Save"
            },
            onClick = {
                if (amount != null && amount > 0 && person.isNotBlank()) {
                    onSave(
                        Lent(
                            id = lent?.id.orEmpty(),
                            person = person.trim(),
                            amountPaise = amount,
                            lentOn = lentOn.toString(),
                            dueOn = dueOn?.toString().orEmpty(),
                            returnedOn = lent?.returnedOn.orEmpty(),
                        ),
                    )
                }
            },
            enabled = amount != null && amount > 0 && person.isNotBlank(),
            modifier = Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.item),
        )
    }
}