package dev.habita.app.compose

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.habita.app.core.theme.Accent
import dev.habita.app.core.theme.HabitaTheme
import dev.habita.app.core.theme.Space
import dev.habita.app.core.ui.Gap
import dev.habita.app.core.ui.HText
import dev.habita.app.core.ui.HabitaCard
import dev.habita.app.core.ui.Overline
import dev.habita.app.core.ui.PrimaryButton
import dev.habita.app.core.ui.ProgressBar
import dev.habita.app.core.ui.SecondaryButton
import dev.habita.app.core.ui.appear
import dev.habita.app.feature.expense.ExpenseToday
import dev.habita.app.feature.expense.data.formatRupees
import dev.habita.app.feature.food.FoodToday
import dev.habita.app.feature.gym.GymToday
import dev.habita.app.feature.routine.RoutineToday

/** Today's data for home. Any part is null while it loads. */
internal class HomeToday(
    val gym: GymToday?,
    val expense: ExpenseToday?,
    val routine: RoutineToday?,
    val food: FoodToday?,
)

/** What home's buttons and cards do. */
internal class HomeActions(
    val startWorkout: (workoutId: String) -> Unit,
    val openGym: () -> Unit,
    val openRoutine: () -> Unit,
    val openFood: () -> Unit,
    val refillFood: () -> Unit,
    val routineDone: (taskId: String) -> Unit,
    val openExpense: () -> Unit,
    val addExpense: () -> Unit,
)

/** The top of home in a style, under the greeting: each style's own way to show the day. */
@Composable
internal fun ColumnScope.StyleHero(style: Accent, today: HomeToday, actions: HomeActions) {
    when (style) {
        Accent.DIAL -> DialHero(today, actions)
        Accent.PAPER -> PaperHero(today, actions)
        Accent.POSTER -> PosterHero(today, actions)
        Accent.CHALK -> today.gym?.let { PlatesHero(it, actions) }
        Accent.TONAL -> TonalHero(today, actions)
        Accent.RECEIPT -> ReceiptHero(today, actions)
        Accent.RIVER -> RiverHero(today, actions)
        Accent.FOCUS -> FocusHero(today, actions)
        Accent.NIGHT -> OrbitsHero(today, actions)
        Accent.STAMPS -> StampsHero(today, actions)
        else -> Unit
    }
}

/** The rest of home in a style: the cards the hero doesn't already cover, in the style's order. */
@Composable
internal fun ColumnScope.StyleBody(style: Accent, today: HomeToday, actions: HomeActions) {
    @Composable
    fun cards(vararg parts: Part) = parts.forEachIndexed { index, part ->
        val modifier = Modifier.appear(index + 1)
        when (part) {
            Part.ROUTINE -> today.routine?.let { RoutineCard(it, actions.openRoutine, actions.routineDone, modifier); Gap(Space.item) }
            Part.FOOD -> today.food?.let { FoodCard(it, actions.openFood, actions.refillFood, modifier); Gap(Space.item) }
            Part.GYM -> today.gym?.let { GymCard(it, actions.startWorkout, actions.openGym, modifier); Gap(Space.item) }
            Part.EXPENSE -> today.expense?.let { ExpenseCard(it, actions.openExpense, actions.addExpense, modifier); Gap(Space.item) }
        }
    }
    when (style) {
        Accent.DIAL -> cards(Part.ROUTINE, Part.GYM, Part.FOOD, Part.EXPENSE)
        Accent.PAPER -> cards(Part.EXPENSE, Part.FOOD, Part.GYM)
        Accent.POSTER -> cards(Part.ROUTINE, Part.GYM, Part.FOOD, Part.EXPENSE)
        Accent.CHALK -> cards(Part.ROUTINE, Part.FOOD, Part.EXPENSE)
        Accent.TONAL -> cards(Part.FOOD, Part.GYM, Part.EXPENSE)
        Accent.RECEIPT -> cards(Part.ROUTINE, Part.GYM, Part.FOOD)
        Accent.RIVER -> cards(Part.EXPENSE)
        Accent.FOCUS -> LaterList(today, actions)
        Accent.NIGHT -> cards(Part.ROUTINE, Part.GYM, Part.FOOD, Part.EXPENSE)
        Accent.STAMPS -> cards(Part.ROUTINE, Part.FOOD, Part.EXPENSE)
        else -> Unit
    }
}

private enum class Part { ROUTINE, FOOD, GYM, EXPENSE }

private fun RoutineToday.fraction(): Float = if (total > 0) done.toFloat() / total else 0f

private fun ExpenseToday.spentFraction(): Float = if (incomeSet && incomePaise > 0) spentPaise.toFloat() / incomePaise else 0f

/** What's left this month, or what's been spent when there's no income set. */
private fun ExpenseToday.headline(): Pair<String, String> = when {
    !incomeSet -> formatRupees(spentPaise) to "spent in $monthName"
    leftPaise < 0 -> formatRupees(-leftPaise) to "over in $monthName"
    else -> formatRupees(leftPaise) to "left in $monthName"
}

// Dial: an instrument panel. A gauge for the routine and a row of keys for the rest.

@Composable
private fun ColumnScope.DialHero(today: HomeToday, actions: HomeActions) {
    val colors = HabitaTheme.colors
    val type = HabitaTheme.typography
    val routine = today.routine
    HabitaCard(Modifier.fillMaxWidth().appear(0), onClick = actions.openRoutine) {
        Overline("Routine", color = colors.muted)
        Gap(Space.item)
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Gauge(routine?.fraction() ?: 0f, 180.dp, 14.dp, track = colors.border, color = colors.highlight)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                HText(routine?.let { "${it.done}/${it.total}" } ?: "–", type.number)
                HText("done today", type.caption, color = colors.muted)
            }
        }
    }
    Gap(Space.item)
    Row(Modifier.fillMaxWidth().appear(1), horizontalArrangement = Arrangement.spacedBy(Space.inside)) {
        Key("Gym", today.gym?.let { "${it.workoutsThisWeek}/7" } ?: "–", "this week", actions.openGym, Modifier.weight(1f))
        Key("Food", today.food?.takeIf { it.hasPlan }?.let { "${it.proteinGrams} g" } ?: "–", "protein", actions.openFood, Modifier.weight(1f))
        Key(
            "Money",
            today.expense?.let { if (it.incomeSet) "${(100 - it.spentFraction() * 100).toInt().coerceAtLeast(0)}%" else "–" } ?: "–",
            "left",
            actions.openExpense,
            Modifier.weight(1f),
        )
    }
}

/** A hardware key: a small label, a big reading, a unit. */
@Composable
private fun Key(label: String, value: String, unit: String, onClick: () -> Unit, modifier: Modifier) {
    val colors = HabitaTheme.colors
    val type = HabitaTheme.typography
    HabitaCard(modifier, onClick = onClick, contentPadding = PaddingValues(16.dp)) {
        Overline(label, color = colors.muted)
        Gap(Space.tiny)
        HText(value, type.stat, maxLines = 1)
        HText(unit, type.caption, color = colors.muted, maxLines = 1)
    }
}

/** A three-quarter dial filled to [progress], from the bottom left round to the bottom right. */
@Composable
private fun Gauge(progress: Float, size: Dp, stroke: Dp, track: Color, color: Color) {
    Canvas(Modifier.size(size)) {
        val width = stroke.toPx()
        val inset = width / 2
        val arc = Size(this.size.width - width, this.size.height - width)
        val style = Stroke(width, cap = StrokeCap.Round)
        drawArc(track, 135f, 270f, false, Offset(inset, inset), arc, style = style)
        if (progress > 0f) drawArc(color, 135f, 270f * progress.coerceIn(0f, 1f), false, Offset(inset, inset), arc, style = style)
    }
}

// Paper: a planner page, written by hand. Today's list with boxes to tick.

@Composable
private fun ColumnScope.PaperHero(today: HomeToday, actions: HomeActions) {
    val colors = HabitaTheme.colors
    val type = HabitaTheme.typography
    HabitaCard(Modifier.fillMaxWidth().appear(0)) {
        HText("Today", type.hand.copy(fontSize = 34.sp, lineHeight = 38.sp))
        Gap(Space.item)
        today.routine?.let { routine ->
            val next = routine.nextTaskId
            PlannerLine(
                checked = next == null,
                text = routine.nextTask ?: "Routine all done",
                note = "${routine.done} of ${routine.total}",
                onCheck = next?.let { { actions.routineDone(it) } },
                onClick = actions.openRoutine,
            )
        }
        today.food?.let { food ->
            PlannerLine(
                checked = false,
                text = if (food.hasPlan) food.nextMeal ?: "Your meals" else "Add a meal plan",
                note = food.nextMealTime ?: "",
                onCheck = null,
                onClick = actions.openFood,
            )
        }
        today.gym?.let { gym ->
            PlannerLine(
                checked = gym.todayIndex in gym.trainedDays,
                text = gym.name,
                note = if (gym.inProgress) "going" else "gym",
                onCheck = null,
                onClick = { actions.startWorkout(gym.workoutId) },
            )
        }
        today.expense?.let { expense ->
            val (amount, label) = expense.headline()
            PlannerLine(checked = false, text = "$amount $label", note = "", onCheck = null, onClick = actions.openExpense)
        }
        if (today.routine?.nextTaskId != null) {
            Gap(Space.item)
            HText("Tick a box when it's done.", type.caption, color = colors.muted)
        }
    }
}

/** One line of the planner: a box, the thing, a note in the margin, and a rule underneath. */
@Composable
private fun PlannerLine(checked: Boolean, text: String, note: String, onCheck: (() -> Unit)?, onClick: () -> Unit) {
    val colors = HabitaTheme.colors
    val type = HabitaTheme.typography
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(26.dp)
                .border(1.5.dp, colors.text, RoundedCornerShape(4.dp))
                .then(if (onCheck != null) Modifier.clickable(role = Role.Checkbox, onClickLabel = "Done", onClick = onCheck) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) HText("✓", type.hand, color = colors.accent)
        }
        Gap(Space.item)
        HText(text, type.hand, Modifier.weight(1f), color = if (checked) colors.muted else colors.text, maxLines = 1)
        if (note.isNotEmpty()) HText(note, type.caption, color = colors.accent)
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
}

// Poster: huge type on a block of colour.

@Composable
private fun ColumnScope.PosterHero(today: HomeToday, actions: HomeActions) {
    val colors = HabitaTheme.colors
    val type = HabitaTheme.typography
    val routine = today.routine
    Column(
        Modifier
            .fillMaxWidth()
            .appear(0)
            .background(colors.accent)
            .clickable(role = Role.Button, onClick = actions.openRoutine)
            .padding(Space.card),
    ) {
        Overline("Routine today", color = colors.onAccent)
        HText(
            routine?.let { "${it.done}/${it.total}" } ?: "–",
            type.display.copy(fontSize = 96.sp, lineHeight = 100.sp),
            color = colors.onAccent,
            maxLines = 1,
        )
        HText(routine?.nextTask?.let { "Next: $it" } ?: "All done", type.bodyStrong, color = colors.onAccent, maxLines = 2)
    }
    today.expense?.let { expense ->
        val (amount, label) = expense.headline()
        Column(
            Modifier
                .fillMaxWidth()
                .appear(1)
                .background(colors.highlight)
                .clickable(role = Role.Button, onClick = actions.openExpense)
                .padding(Space.card),
        ) {
            HText(amount, type.display.copy(fontSize = 44.sp, lineHeight = 48.sp), color = colors.onHighlight, maxLines = 1)
            HText(label, type.bodyStrong, color = colors.onHighlight)
        }
    }
}

// Chalk: the gym first, its week drawn as plates on a bar.

@Composable
private fun ColumnScope.PlatesHero(gym: GymToday, actions: HomeActions) {
    val colors = HabitaTheme.colors
    val type = HabitaTheme.typography
    HabitaCard(Modifier.fillMaxWidth().appear(0), onClick = actions.openGym) {
        Overline(if (gym.inProgress) "In progress" else "Today's lift", color = colors.accent)
        Gap(Space.tiny)
        HText(gym.name, type.display, maxLines = 2)
        Gap(Space.tiny)
        HText(gym.detail, type.body, color = colors.muted)
        Gap(Space.card)
        Plates(gym.trainedDays, gym.todayIndex)
        Gap(Space.inside)
        HText(weekLineOf(gym.workoutsThisWeek), type.caption, color = colors.muted)
        if (gym.waistDue) {
            Gap(Space.inside)
            HText("Sunday: measure your waist and log it in the gym.", type.caption, color = colors.accent)
        }
        Gap(Space.card)
        PrimaryButton(if (gym.inProgress) "Resume workout" else "Start workout", { actions.startWorkout(gym.workoutId) }, Modifier.fillMaxWidth())
    }
}

/** The week as plates on a bar: a tall, filled plate for each day trained, a thin ring for the rest. */
@Composable
private fun Plates(trained: Set<Int>, today: Int) {
    val colors = HabitaTheme.colors
    Row(
        Modifier.fillMaxWidth().height(64.dp).semantics { contentDescription = "${trained.size} days trained this week" },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (day in 0 until 7) {
            val done = day in trained
            Box(
                Modifier
                    .width(if (done) 22.dp else 14.dp)
                    .height(if (done) 64.dp else 40.dp)
                    .background(if (done) colors.accent else colors.border, RoundedCornerShape(6.dp))
                    .then(if (day == today) Modifier.border(2.dp, colors.text, RoundedCornerShape(6.dp)) else Modifier),
            )
        }
    }
}

// Tonal: one deep card for the routine, the rest in softer tones below.

@Composable
private fun ColumnScope.TonalHero(today: HomeToday, actions: HomeActions) {
    val colors = HabitaTheme.colors
    val type = HabitaTheme.typography
    val routine = today.routine ?: return
    HabitaCard(Modifier.fillMaxWidth().appear(0), onClick = actions.openRoutine, color = colors.highlight) {
        Overline(routine.nextGroup ?: "Routine", color = colors.onHighlight)
        Gap(Space.inside)
        HText(routine.nextTask ?: "All done for today", type.headline, color = colors.onHighlight)
        Gap(Space.item)
        HText("${routine.done} of ${routine.total} done", type.body, color = colors.onHighlight)
        Gap(Space.inside)
        ProgressBar(routine.fraction(), height = 6.dp, color = colors.onHighlight)
        val next = routine.nextTaskId
        if (next != null) {
            Gap(Space.card)
            SecondaryButton("Done", { actions.routineDone(next) }, Modifier.fillMaxWidth())
        }
    }
}

// Receipt: the day printed as a slip, with a total at the bottom.

@Composable
private fun ColumnScope.ReceiptHero(today: HomeToday, actions: HomeActions) {
    val colors = HabitaTheme.colors
    val type = HabitaTheme.typography
    val expense = today.expense ?: return
    HabitaCard(Modifier.fillMaxWidth().appear(0), onClick = actions.openExpense) {
        HText("HABITA · ${expense.monthName.uppercase()}", type.bodyStrong, Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Gap(Space.inside)
        DashedRule()
        Gap(Space.inside)
        if (expense.recent.isEmpty()) ReceiptLine("No payments yet", "")
        expense.recent.forEach { ReceiptLine(it.description, formatRupees(it.amountPaise)) }
        Gap(Space.inside)
        DashedRule()
        Gap(Space.inside)
        ReceiptLine("Spent", formatRupees(expense.spentPaise))
        if (expense.incomeSet) ReceiptLine("Income", formatRupees(expense.incomePaise))
        if (expense.toSort > 0) ReceiptLine("To sort", expense.toSort.toString())
        Gap(Space.inside)
        DashedRule()
        Gap(Space.inside)
        if (expense.incomeSet) {
            val over = expense.leftPaise < 0
            Row {
                HText(if (over) "OVER" else "LEFT", type.title, Modifier.weight(1f))
                HText(formatRupees(if (over) -expense.leftPaise else expense.leftPaise), type.title, color = if (over) colors.error else colors.text)
            }
            Gap(Space.card)
        }
        PrimaryButton("Add expense", actions.addExpense, Modifier.fillMaxWidth())
    }
}

@Composable
private fun ReceiptLine(label: String, value: String) {
    val type = HabitaTheme.typography
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        HText(label, type.body, Modifier.weight(1f), maxLines = 1)
        if (value.isNotEmpty()) HText(value, type.body)
    }
}

@Composable
private fun DashedRule() {
    val color = HabitaTheme.colors.muted
    Canvas(Modifier.fillMaxWidth().height(1.dp)) {
        drawLine(color, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())))
    }
}

// River: the day as a line, with a stop for each thing still to come.

@Composable
private fun ColumnScope.RiverHero(today: HomeToday, actions: HomeActions) {
    val stops = buildList {
        today.routine?.let { routine ->
            val next = routine.nextTaskId
            add(
                Stop(
                    "Now",
                    routine.nextTask ?: "Routine all done",
                    "${routine.done} of ${routine.total} done",
                    next?.let { id -> "Done" to { actions.routineDone(id) } },
                    actions.openRoutine,
                ),
            )
        }
        today.food?.let { food ->
            add(
                Stop(
                    food.nextMealTime ?: "Food",
                    if (food.hasPlan) food.nextMeal ?: "Your meals" else "Add a meal plan",
                    food.refillQuestion ?: food.nextMealProtein?.let { "$it g protein" } ?: "",
                    food.refillQuestion?.let { "Refill" to actions.refillFood },
                    actions.openFood,
                ),
            )
        }
        today.gym?.let { gym ->
            add(
                Stop(
                    "Gym",
                    gym.name,
                    gym.detail,
                    (if (gym.inProgress) "Resume" else "Start") to { actions.startWorkout(gym.workoutId) },
                    actions.openGym,
                ),
            )
        }
    }
    Column(Modifier.fillMaxWidth().appear(0)) {
        stops.forEachIndexed { index, stop -> RiverStop(stop, first = index == 0, last = index == stops.lastIndex) }
    }
    if (stops.isNotEmpty()) Gap(Space.item)
}

private class Stop(val time: String, val title: String, val detail: String, val action: Pair<String, () -> Unit>?, val onOpen: () -> Unit)

@Composable
private fun RiverStop(stop: Stop, first: Boolean, last: Boolean) {
    val colors = HabitaTheme.colors
    val type = HabitaTheme.typography
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Canvas(Modifier.width(24.dp).fillMaxHeight()) {
            val x = size.width / 2
            val dot = 22.dp.toPx()
            drawLine(colors.accent, Offset(x, if (first) dot else 0f), Offset(x, if (last) dot else size.height), 3.dp.toPx())
            drawCircle(colors.background, 8.dp.toPx(), Offset(x, dot))
            drawCircle(colors.accent, 8.dp.toPx(), Offset(x, dot), style = Stroke(3.dp.toPx()))
            if (first) drawCircle(colors.accent, 4.dp.toPx(), Offset(x, dot))
        }
        Gap(Space.item)
        Column(Modifier.weight(1f).clickable(role = Role.Button, onClick = stop.onOpen).padding(top = 12.dp, bottom = Space.card)) {
            Overline(stop.time, color = colors.accent)
            Gap(Space.tiny)
            HText(stop.title, type.title)
            if (stop.detail.isNotEmpty()) HText(stop.detail, type.body, color = colors.muted)
            stop.action?.let { (label, onClick) ->
                Gap(Space.inside)
                PrimaryButton(label, onClick, Modifier.width(140.dp))
            }
        }
    }
}

// Focus: one thing now, in big type. Everything else waits in a short list.

/** The one thing to do now: the next routine task, else the workout, else the refill. */
private class Focus(val label: String, val title: String, val detail: String, val button: String, val onClick: () -> Unit, val part: Part)

private fun focusOf(today: HomeToday, actions: HomeActions): Focus? {
    val routine = today.routine
    val next = routine?.nextTaskId
    if (routine != null && next != null) {
        return Focus(routine.nextGroup ?: "Routine", routine.nextTask.orEmpty(), "${routine.done} of ${routine.total} done", "Done", { actions.routineDone(next) }, Part.ROUTINE)
    }
    val gym = today.gym
    if (gym != null && gym.todayIndex !in gym.trainedDays) {
        return Focus("Gym", gym.name, gym.detail, if (gym.inProgress) "Resume workout" else "Start workout", { actions.startWorkout(gym.workoutId) }, Part.GYM)
    }
    val food = today.food
    if (food?.refillQuestion != null) return Focus("Food", food.refillQuestion.orEmpty(), "Your pantry is running low.", "Refill", actions.refillFood, Part.FOOD)
    return null
}

@Composable
private fun ColumnScope.FocusHero(today: HomeToday, actions: HomeActions) {
    val colors = HabitaTheme.colors
    val type = HabitaTheme.typography
    val focus = focusOf(today, actions)
    Column(Modifier.fillMaxWidth().appear(0)) {
        Overline(focus?.let { "Now · ${it.label}" } ?: "Now", color = colors.accent)
        Gap(Space.inside)
        HText(focus?.title ?: "Nothing left to do. Enjoy it.", type.display)
        Gap(Space.inside)
        HText(focus?.detail ?: "Everything for today is done.", type.body, color = colors.muted)
        if (focus != null) {
            Gap(Space.card)
            PrimaryButton(focus.button, focus.onClick, Modifier.fillMaxWidth())
        }
    }
}

/** Everything but the one thing, as quiet rows that open their screen. */
@Composable
private fun ColumnScope.LaterList(today: HomeToday, actions: HomeActions) {
    val colors = HabitaTheme.colors
    val focus = focusOf(today, actions)?.part
    Overline("Later", Modifier.appear(1))
    Gap(Space.inside)
    HabitaCard(Modifier.fillMaxWidth().appear(2), contentPadding = PaddingValues(horizontal = Space.card, vertical = Space.inside)) {
        val rows = buildList {
            today.routine?.takeIf { focus != Part.ROUTINE }?.let { add(Triple("Routine", "${it.done} of ${it.total}", actions.openRoutine)) }
            today.gym?.takeIf { focus != Part.GYM }?.let { add(Triple(it.name, weekLineOf(it.workoutsThisWeek), actions.openGym)) }
            today.food?.takeIf { focus != Part.FOOD }?.let { add(Triple(if (it.hasPlan) it.nextMeal ?: "Food" else "Add a meal plan", it.nextMealTime.orEmpty(), actions.openFood)) }
            today.expense?.let { val (amount, label) = it.headline(); add(Triple("Money", "$amount $label", actions.openExpense)) }
        }
        rows.forEachIndexed { index, (title, value, onClick) ->
            if (index > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
            LaterRow(title, value, onClick)
        }
    }
    Gap(Space.item)
    SecondaryButton("Add expense", actions.addExpense, Modifier.fillMaxWidth().appear(3))
}

@Composable
private fun LaterRow(title: String, value: String, onClick: () -> Unit) {
    val colors = HabitaTheme.colors
    val type = HabitaTheme.typography
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HText(title, type.bodyStrong, Modifier.weight(1f), maxLines = 1)
        HText(value, type.caption, color = colors.muted, maxLines = 1)
    }
}

// Night: three orbits, for the routine, the week's workouts and the month's money.

@Composable
private fun ColumnScope.OrbitsHero(today: HomeToday, actions: HomeActions) {
    val colors = HabitaTheme.colors
    val type = HabitaTheme.typography
    val orbits = listOf(
        Triple("Routine", today.routine?.fraction() ?: 0f, colors.accent),
        Triple("Gym this week", (today.gym?.workoutsThisWeek ?: 0) / 7f, colors.text),
        Triple("Money spent", today.expense?.spentFraction() ?: 0f, colors.muted),
    )
    Column(Modifier.fillMaxWidth().appear(0).clickable(role = Role.Button, onClick = actions.openRoutine), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.size(220.dp).semantics { contentDescription = orbits.joinToString { "${it.first} ${(it.second * 100).toInt()}%" } }) {
            val stroke = 6.dp.toPx()
            orbits.forEachIndexed { index, (_, progress, color) ->
                val inset = stroke / 2 + index * 26.dp.toPx()
                val arc = Size(size.width - inset * 2, size.height - inset * 2)
                drawArc(colors.border, 0f, 360f, false, Offset(inset, inset), arc, style = Stroke(1.dp.toPx()))
                if (progress > 0f) {
                    drawArc(color, -90f, 360f * progress.coerceIn(0f, 1f), false, Offset(inset, inset), arc, style = Stroke(stroke, cap = StrokeCap.Round))
                }
            }
            drawCircle(colors.accent, 10.dp.toPx())
        }
        Gap(Space.item)
        orbits.forEach { (label, progress, color) ->
            Row(Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).background(color, CircleShape))
                Gap(Space.inside)
                HText("$label · ${(progress.coerceIn(0f, 1f) * 100).toInt()}%", type.caption, color = colors.muted)
            }
        }
    }
}

// Stamps: a loyalty card, one stamp for each task done and each day trained.

@Composable
private fun ColumnScope.StampsHero(today: HomeToday, actions: HomeActions) {
    val colors = HabitaTheme.colors
    val type = HabitaTheme.typography
    val gym = today.gym ?: return
    HabitaCard(Modifier.fillMaxWidth().appear(0), onClick = actions.openGym) {
        Overline("Gym stamp card", color = colors.accent)
        Gap(Space.tiny)
        HText(weekLineOf(gym.workoutsThisWeek), type.headline)
        Gap(Space.card)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEachIndexed { day, letter ->
                val done = day in gym.trainedDays
                Box(
                    Modifier
                        .size(38.dp)
                        .border(2.dp, if (done) colors.accent else colors.border, CircleShape)
                        .padding(4.dp)
                        .background(if (done) colors.accent else Color.Transparent, CircleShape)
                        .semantics { if (done) contentDescription = "Trained" },
                    contentAlignment = Alignment.Center,
                ) {
                    HText(if (done) "★" else letter, type.caption, color = if (done) colors.onAccent else if (day == gym.todayIndex) colors.text else colors.muted)
                }
            }
        }
        Gap(Space.card)
        PrimaryButton(if (gym.inProgress) "Resume workout" else "Start workout", { actions.startWorkout(gym.workoutId) }, Modifier.fillMaxWidth())
    }
}