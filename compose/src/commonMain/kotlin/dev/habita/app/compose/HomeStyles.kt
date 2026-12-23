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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.text.TextStyle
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
import dev.habita.app.feature.expense.ui.AmountLeft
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
    val openRecipe: (mealId: String) -> Unit,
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

/**
 * The rest of home in a style: only the cards the hero doesn't already cover, in the style's order,
 * so nothing is on the page twice. Where the hero covers food, its card still shows up to ask about
 * a refill.
 */
@Composable
internal fun ColumnScope.StyleBody(style: Accent, today: HomeToday, actions: HomeActions) {
    @Composable
    fun cards(vararg parts: Part) = parts.forEachIndexed { index, part ->
        val modifier = Modifier.appear(index + 1)
        when (part) {
            Part.ROUTINE -> today.routine?.let { RoutineCard(it, actions.openRoutine, actions.routineDone, modifier); Gap(Space.item) }
            Part.FOOD -> today.food?.let { FoodCard(it, actions, modifier); Gap(Space.item) }
            Part.GYM -> today.gym?.let { GymCard(it, actions.startWorkout, actions.openGym, modifier); Gap(Space.item) }
            Part.EXPENSE -> today.expense?.let { ExpenseCard(it, actions.openExpense, actions.addExpense, modifier); Gap(Space.item) }
        }
    }
    @Composable
    fun refill() {
        if (today.food?.refillQuestion != null) cards(Part.FOOD)
    }
    when (style) {
        Accent.DIAL -> {
            refill()
            cards(Part.GYM)
            SecondaryButton("Add expense", actions.addExpense, Modifier.fillMaxWidth())
        }
        Accent.PAPER -> {
            refill()
            cards(Part.EXPENSE)
        }
        Accent.POSTER -> cards(Part.GYM, Part.FOOD)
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

/** What [MoneyAmount] counts: what's left this month, or what's been spent when there's no income set. */
private fun ExpenseToday.amountLabel(): String = when {
    !incomeSet -> "spent in $monthName"
    leftPaise < 0 -> "over in $monthName"
    else -> "left in $monthName"
}

/** The month's amount. What's left stays hidden until its eye is tapped, as it does everywhere else. */
@Composable
private fun MoneyAmount(expense: ExpenseToday, style: TextStyle, color: Color, eyeTint: Color = HabitaTheme.colors.muted) {
    if (expense.incomeSet) {
        AmountLeft(if (expense.leftPaise < 0) -expense.leftPaise else expense.leftPaise, style, color, eyeTint = eyeTint)
    } else {
        HText(formatRupees(expense.spentPaise), style, color = color, maxLines = 1)
    }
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
        val next = routine?.nextTaskId
        if (next != null) {
            Gap(Space.item)
            Overline("Next")
            Gap(Space.tiny)
            HText(routine.nextTask.orEmpty(), type.title)
            Gap(Space.item)
            PrimaryButton("Done", { actions.routineDone(next) }, Modifier.fillMaxWidth())
        }
    }
    Gap(Space.item)
    val money = today.expense
    val over = money != null && money.incomeSet && money.leftPaise < 0
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max).appear(1), horizontalArrangement = Arrangement.spacedBy(Space.inside)) {
        Key("Gym", today.gym?.let { "${it.workoutsThisWeek}/${it.weeklyGoal}" } ?: "–", "this week", actions.openGym, Modifier.weight(1f))
        Key("Food", today.food?.takeIf { it.hasPlan }?.let { "${it.proteinGrams} g" } ?: "–", "protein", actions.openFood, Modifier.weight(1f))
        Key(
            "Money",
            when {
                money == null || !money.incomeSet -> "–"
                over -> "Over"
                else -> "${(100 - money.spentFraction() * 100).toInt()}%"
            },
            listOfNotNull(if (over) "income" else "left", money?.toSort?.takeIf { it > 0 }?.let { "$it new" }).joinToString(" · "),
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
    HabitaCard(modifier.fillMaxHeight(), onClick = onClick, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 16.dp)) {
        Overline(label, color = colors.muted)
        Gap(Space.tiny)
        HText(value, type.stat, maxLines = 1)
        HText(unit, type.caption, color = colors.muted, maxLines = 2)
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
                checked = null,
                text = if (food.hasPlan) food.nextMeal ?: "Your meals" else "Add a meal plan",
                note = food.nextMealTime ?: "",
                onCheck = null,
                onClick = actions.openFood,
            )
        }
        today.gym?.let { gym ->
            val trained = gym.todayIndex in gym.trainedDays && !gym.inProgress
            PlannerLine(
                // Once today's workout is done, [GymToday.name] is already the next one.
                checked = true.takeIf { trained },
                text = if (trained) "Workout done" else gym.name,
                note = if (gym.inProgress) "going" else "gym",
                onCheck = null,
                onClick = actions.openGym,
            )
        }
        if (today.routine?.nextTaskId != null) {
            Gap(Space.item)
            HText("Tick a box when it's done.", type.caption, color = colors.muted)
        }
    }
}

/**
 * One line of the planner: a box, the thing, a note in the margin, and a rule underneath. Only what
 * can be ticked here, or is done, gets a box; with [checked] null the line gets a bullet, so nothing
 * looks tickable that isn't.
 */
@Composable
private fun PlannerLine(checked: Boolean?, text: String, note: String, onCheck: (() -> Unit)?, onClick: () -> Unit) {
    val colors = HabitaTheme.colors
    val type = HabitaTheme.typography
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(26.dp)
                .then(if (checked != null) Modifier.border(1.5.dp, colors.text, RoundedCornerShape(4.dp)) else Modifier)
                .then(if (onCheck != null) Modifier.clickable(role = Role.Checkbox, onClickLabel = "Done", onClick = onCheck) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            when (checked) {
                true -> HText("✓", type.hand, color = colors.accent)
                null -> Box(Modifier.size(7.dp).background(colors.text, CircleShape))
                false -> Unit
            }
        }
        Gap(Space.item)
        HText(text, type.hand, Modifier.weight(1f), color = if (checked == true) colors.muted else colors.text, maxLines = 2)
        if (note.isNotEmpty()) Gap(Space.item)
        if (note.isNotEmpty()) HText(note, type.caption, color = colors.accent)
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
}

// Poster: huge type on a block of colour.

@Composable
private fun ColumnScope.PosterHero(today: HomeToday, actions: HomeActions) {
    val colors = HabitaTheme.colors
    val type = HabitaTheme.typography
    today.routine?.let { routine ->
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
                "${routine.done}/${routine.total}",
                type.display.copy(fontSize = 96.sp, lineHeight = 100.sp),
                color = colors.onAccent,
                maxLines = 1,
            )
            HText(routine.nextTask?.let { "Next: $it" } ?: "All done", type.bodyStrong, color = colors.onAccent, maxLines = 2)
            val next = routine.nextTaskId
            if (next != null) {
                Gap(Space.item)
                SecondaryButton("Done", { actions.routineDone(next) }, Modifier.fillMaxWidth())
            }
        }
    }
    today.expense?.let { expense ->
        // On dark the highlight is the accent, which would run the two blocks into one.
        val block = if (colors.highlight == colors.accent) colors.card else colors.highlight
        val ink = if (colors.highlight == colors.accent) colors.text else colors.onHighlight
        Column(
            Modifier
                .fillMaxWidth()
                .appear(1)
                .background(block)
                .clickable(role = Role.Button, onClick = actions.openExpense)
                .padding(Space.card),
        ) {
            MoneyAmount(expense, type.display.copy(fontSize = 44.sp, lineHeight = 48.sp), ink, eyeTint = ink)
            HText(expense.amountLabel(), type.bodyStrong, color = ink)
            Gap(Space.item)
            SecondaryButton("Add expense", actions.addExpense, Modifier.fillMaxWidth())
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
        HText(weekLineOf(gym), type.caption, color = colors.muted)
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
        Overline("Routine", color = colors.onHighlight)
        Gap(Space.inside)
        HText(routine.nextTask ?: "All done for today", type.headline, color = colors.onHighlight)
        Gap(Space.item)
        HText("${routine.done} of ${routine.total} done", type.body, color = colors.onHighlight)
        Gap(Space.inside)
        ProgressBar(routine.fraction(), height = 6.dp, color = colors.onHighlight, track = colors.onHighlight.copy(alpha = 0.3f))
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
        // Income and spent together would give away the hidden amount, so only one of them shows.
        if (expense.incomeSet) {
            ReceiptLine("Income", formatRupees(expense.incomePaise))
        } else {
            ReceiptLine("Spent", formatRupees(expense.spentPaise))
        }
        if (expense.toSort > 0) ReceiptLine("To sort", expense.toSort.toString())
        Gap(Space.inside)
        DashedRule()
        Gap(Space.inside)
        if (expense.incomeSet) {
            val over = expense.leftPaise < 0
            Row(verticalAlignment = Alignment.CenterVertically) {
                HText(if (over) "OVER" else "LEFT", type.title, Modifier.weight(1f))
                MoneyAmount(expense, type.title, if (over) colors.error else colors.text)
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

/**
 * The one thing to do now: the next routine task, else the workout, else the refill. [onOpen] opens
 * the screen it comes from, since that one is left out of the list below.
 */
private class Focus(
    val label: String,
    val title: String,
    val detail: String,
    val button: String,
    val onClick: () -> Unit,
    val part: Part,
    val onOpen: () -> Unit,
)

private fun focusOf(today: HomeToday, actions: HomeActions): Focus? {
    val routine = today.routine
    val next = routine?.nextTaskId
    if (routine != null && next != null) {
        return Focus("Routine", routine.nextTask.orEmpty(), "${routine.done} of ${routine.total} done", "Done", { actions.routineDone(next) }, Part.ROUTINE, actions.openRoutine)
    }
    val gym = today.gym
    if (gym != null && gym.todayIndex !in gym.trainedDays) {
        return Focus("Gym", gym.name, gym.detail, if (gym.inProgress) "Resume workout" else "Start workout", { actions.startWorkout(gym.workoutId) }, Part.GYM, actions.openGym)
    }
    val food = today.food
    if (food?.refillQuestion != null) return Focus("Food", food.refillQuestion.orEmpty(), "Your pantry is running low.", "Refill", actions.refillFood, Part.FOOD, actions.openFood)
    return null
}

@Composable
private fun ColumnScope.FocusHero(today: HomeToday, actions: HomeActions) {
    val colors = HabitaTheme.colors
    val type = HabitaTheme.typography
    // Until the day has loaded there is no telling whether anything is left.
    if (today.routine == null || today.gym == null) return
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
            Gap(Space.inside)
            SecondaryButton(if (focus.part == Part.ROUTINE) "See all" else "Open ${focus.label.lowercase()}", focus.onOpen, Modifier.fillMaxWidth())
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
            today.gym?.takeIf { focus != Part.GYM }?.let { add(Triple(it.name, weekLineOf(it), actions.openGym)) }
            today.food?.takeIf { focus != Part.FOOD }?.let { add(Triple(if (it.hasPlan) it.nextMeal ?: "Food" else "Add a meal plan", it.nextMealTime.orEmpty(), actions.openFood)) }
        }
        rows.forEachIndexed { index, (title, value, onClick) ->
            if (index > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
            LaterRow(title, onClick) { HText(value, HabitaTheme.typography.caption, color = colors.muted, maxLines = 1) }
        }
        today.expense?.let { expense ->
            if (rows.isNotEmpty()) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
            LaterRow(expense.amountLabel().replaceFirstChar { it.uppercase() }, actions.openExpense) {
                MoneyAmount(expense, HabitaTheme.typography.label, colors.text)
            }
        }
    }
    Gap(Space.item)
    SecondaryButton("Add expense", actions.addExpense, Modifier.fillMaxWidth().appear(3))
}

@Composable
private fun LaterRow(title: String, onClick: () -> Unit, value: @Composable () -> Unit) {
    val type = HabitaTheme.typography
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(role = Role.Button, onClick = onClick).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HText(title, type.bodyStrong, Modifier.weight(1f), maxLines = 1)
        value()
    }
}

// Night: three orbits, for the routine, the week's workouts and the month's money.

@Composable
private fun ColumnScope.OrbitsHero(today: HomeToday, actions: HomeActions) {
    val colors = HabitaTheme.colors
    val orbits = listOfNotNull(
        today.routine?.let { Orbit("Routine", "${it.done} of ${it.total}", it.fraction(), colors.accent) },
        today.gym?.let { Orbit("Gym", "${it.workoutsThisWeek} of ${it.weeklyGoal}", it.workoutsThisWeek.toFloat() / it.weeklyGoal.coerceAtLeast(1), colors.text) },
        today.expense?.takeIf { it.incomeSet }?.let { Orbit("Spent", "${(it.spentFraction() * 100).toInt()}%", it.spentFraction(), colors.muted) },
    )
    Row(
        Modifier.fillMaxWidth().appear(0).clickable(role = Role.Button, onClick = actions.openRoutine),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(132.dp)) {
            val stroke = 6.dp.toPx()
            orbits.forEachIndexed { index, orbit ->
                val inset = stroke / 2 + index * 17.dp.toPx()
                val arc = Size(size.width - inset * 2, size.height - inset * 2)
                drawArc(colors.border, 0f, 360f, false, Offset(inset, inset), arc, style = Stroke(1.dp.toPx()))
                if (orbit.progress > 0f) {
                    drawArc(orbit.color, -90f, 360f * orbit.progress.coerceIn(0f, 1f), false, Offset(inset, inset), arc, style = Stroke(stroke, cap = StrokeCap.Round))
                }
            }
            drawCircle(colors.accent, 7.dp.toPx())
        }
        Gap(Space.card)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.inside)) {
            orbits.forEach { OrbitKey(it) }
        }
    }
}

/** One ring: what it counts, the count in words, how full it is (0 to 1) and its colour. */
private class Orbit(val label: String, val value: String, val progress: Float, val color: Color)

@Composable
private fun OrbitKey(orbit: Orbit) {
    val type = HabitaTheme.typography
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).background(orbit.color, CircleShape))
        Gap(Space.inside)
        HText(orbit.label, type.caption, Modifier.weight(1f), color = HabitaTheme.colors.muted, maxLines = 1)
        HText(orbit.value, type.label)
    }
}

// Stamps: a loyalty card, one stamp for each task done and each day trained.

@Composable
private fun ColumnScope.StampsHero(today: HomeToday, actions: HomeActions) {
    val colors = HabitaTheme.colors
    val type = HabitaTheme.typography
    val gym = today.gym ?: return
    HabitaCard(Modifier.fillMaxWidth().appear(0), onClick = actions.openGym) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Overline(if (gym.inProgress) "Gym · in progress" else "Gym · up next", Modifier.weight(1f), color = colors.accent)
            HText(weekLineOf(gym), type.caption, color = colors.muted)
        }
        Gap(Space.inside)
        HText(gym.name, type.headline)
        Gap(Space.tiny)
        HText(gym.detail, type.body, color = colors.muted)
        Gap(Space.card)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEachIndexed { day, letter ->
                val done = day in gym.trainedDays
                Box(
                    Modifier
                        .size(38.dp)
                        .border(2.dp, if (done || day == gym.todayIndex) colors.accent else colors.border, CircleShape)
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