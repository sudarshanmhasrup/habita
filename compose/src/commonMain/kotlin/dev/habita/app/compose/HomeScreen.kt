package dev.habita.app.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.habita.app.core.theme.Accent
import dev.habita.app.core.theme.HabitaTheme
import dev.habita.app.core.theme.Space
import dev.habita.app.core.update.UpdateState
import dev.habita.app.core.ui.CountingText
import dev.habita.app.core.ui.Divider
import dev.habita.app.core.ui.Gap
import dev.habita.app.core.ui.HText
import dev.habita.app.core.ui.HabitaCard
import dev.habita.app.core.ui.HabitaIcons
import dev.habita.app.core.ui.IconCircleButton
import dev.habita.app.core.ui.LocalWideLayout
import dev.habita.app.core.ui.Overline
import dev.habita.app.core.ui.PrimaryButton
import dev.habita.app.core.ui.ProgressBar
import dev.habita.app.core.ui.SecondaryButton
import dev.habita.app.core.ui.TwoPane
import dev.habita.app.core.ui.appear
import dev.habita.app.feature.expense.ExpenseToday
import dev.habita.app.feature.expense.data.formatRupees
import dev.habita.app.feature.expense.ui.AmountLeft
import dev.habita.app.feature.gym.GymToday
import dev.habita.app.feature.food.FoodToday
import dev.habita.app.feature.routine.RoutineToday

/**
 * The only screen: the date, a greeting and today at a glance. The routine card ticks the next
 * task of the day, the gym card starts today's workout in one tap, and the expense card shows
 * what's left this month and adds a payment. A style lays the same day out its own way
 * ([StyleHero] and [StyleBody]). With the mascot on, Pip sits under the greeting ([MascotCard]).
 */
@Composable
internal fun HomeScreen(
    userName: String,
    hour: Int,
    dateLabel: String,
    darkTheme: Boolean,
    accent: Accent,
    styleColour: Int,
    mascot: Boolean,
    gym: GymToday?,
    expense: ExpenseToday?,
    routine: RoutineToday?,
    food: FoodToday?,
    update: UpdateState,
    onInstallUpdate: () -> Unit,
    onDarkTheme: (Boolean) -> Unit,
    onAccent: (Accent) -> Unit,
    onStyleColour: (Int) -> Unit,
    onMascot: (Boolean) -> Unit,
    onStartWorkout: (workoutId: String) -> Unit,
    onOpenGym: () -> Unit,
    onOpenRoutine: () -> Unit,
    onOpenFood: () -> Unit,
    onOpenRecipe: (mealId: String) -> Unit,
    onFoodRefill: () -> Unit,
    onRoutineDone: (taskId: String) -> Unit,
    onOpenExpense: () -> Unit,
    onAddExpense: () -> Unit,
) {
    val colors = HabitaTheme.colors
    val type = HabitaTheme.typography
    val wide = LocalWideLayout.current
    var themeOpen by remember { mutableStateOf(false) }
    val today = HomeToday(gym, expense, routine, food)
    val actions = HomeActions(
        startWorkout = onStartWorkout,
        openGym = onOpenGym,
        openRoutine = onOpenRoutine,
        openFood = onOpenFood,
        openRecipe = onOpenRecipe,
        refillFood = onFoodRefill,
        routineDone = onRoutineDone,
        openExpense = onOpenExpense,
        addExpense = onAddExpense,
    )
    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = Space.screen, end = Space.screen, top = Space.item),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Overline(dateLabel, Modifier.weight(1f).padding(end = Space.inside))
            IconCircleButton(
                icon = HabitaIcons.Palette,
                contentDescription = "Theme",
                onClick = { themeOpen = true },
            )
        }
        TwoPane(
            Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = Space.screen, vertical = if (wide) 48.dp else Space.card),
            first = {
                Column(Modifier.appear(0)) {
                    HText(if (userName.isBlank()) partOfDay(hour) else partOfDay(hour) + ",", type.body, color = colors.muted)
                    if (userName.isNotBlank()) {
                        Gap(Space.tiny)
                        HText(userName, type.display)
                    }
                }
                if (mascot) {
                    Gap(Space.card)
                    MascotCard(hour, today, Modifier.appear(1))
                }
                if (accent.isStyle) {
                    Gap(Space.section)
                    StyleHero(accent, today, actions)
                }
            },
            second = {
                if (update != UpdateState.None) {
                    UpdateCard(update, onInstallUpdate, Modifier.appear(0))
                    Gap(Space.item)
                }
                if (accent.isStyle) {
                    StyleBody(accent, today, actions)
                    Gap(Space.card)
                    return@TwoPane
                }
                if (routine != null) {
                    RoutineCard(routine, onOpenRoutine, onRoutineDone, Modifier.appear(1))
                    Gap(Space.item)
                }
                // Hidden while loading, like the others, so a saved plan never flashes the setup card.
                if (food != null) {
                    FoodCard(food, actions, Modifier.appear(2))
                    Gap(Space.item)
                }
                if (gym != null) {
                    GymCard(gym, onStartWorkout, onOpenGym, Modifier.appear(3))
                    Gap(Space.item)
                }
                if (expense != null) {
                    ExpenseCard(expense, onOpenExpense, onAddExpense, Modifier.appear(4))
                }
                Gap(Space.card)
            },
        )
    }
    ThemeSheet(
        visible = themeOpen,
        darkTheme = darkTheme,
        accent = accent,
        styleColour = styleColour,
        mascot = mascot,
        onDarkTheme = onDarkTheme,
        onAccent = onAccent,
        onStyleColour = onStyleColour,
        onMascot = onMascot,
        onClose = { themeOpen = false },
    )
    }
}

/** A newer build on the server: install it, follow the download, or see why it failed. */
@Composable
private fun UpdateCard(update: UpdateState, onInstall: () -> Unit, modifier: Modifier) {
    val colors = HabitaTheme.colors
    val type = HabitaTheme.typography
    val release = when (update) {
        is UpdateState.Available -> update.release
        is UpdateState.Downloading -> update.release
        is UpdateState.Installing -> update.release
        is UpdateState.Failed -> update.release
        UpdateState.None -> return
    }
    HabitaCard(modifier.fillMaxWidth(), borderColor = colors.accent) {
        Overline("Update", color = colors.accent)
        Gap(Space.tiny)
        HText("Habita ${release.versionName} is ready", type.title)
        Gap(Space.tiny)
        HText(
            when (update) {
                is UpdateState.Downloading -> "Downloading… ${(update.progress * 100).toInt()}%"
                is UpdateState.Installing -> update.hint
                is UpdateState.Failed -> update.message
                else -> "${release.sizeBytes / (1024 * 1024)} MB · your data stays as it is."
            },
            type.caption,
            color = if (update is UpdateState.Failed) colors.error else colors.muted,
        )
        Gap(Space.item)
        when (update) {
            is UpdateState.Downloading -> ProgressBar(update.progress, height = 6.dp)
            is UpdateState.Installing -> Unit
            else -> PrimaryButton(if (update is UpdateState.Failed) "Try again" else "Install", onInstall, Modifier.fillMaxWidth())
        }
    }
}

/**
 * Food: the next meal and the day's protein, and the refill question while it stands. Before
 * there's a plan, a nudge to add one.
 */
@Composable
internal fun FoodCard(food: FoodToday, actions: HomeActions, modifier: Modifier) {
    val colors = HabitaTheme.colors
    val type = HabitaTheme.typography
    HabitaCard(modifier.fillMaxWidth(), onClick = actions.openFood) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Overline(food.nextMealTime?.let { "Food · $it" } ?: "Food", Modifier.weight(1f).padding(end = Space.inside), color = colors.accent)
            if (food.hasPlan) HText("${food.proteinGrams} g protein a day", type.caption, color = colors.muted)
        }
        Gap(Space.inside)
        HText(if (food.hasPlan) food.nextMeal ?: "Your meals" else "Add your meal plan", type.headline)
        Gap(Space.tiny)
        HText(
            when {
                !food.hasPlan -> "Recipes for every meal, a pantry that counts itself, and refills that ask first."
                food.nextMealProtein != null -> "${food.nextMealProtein} g protein"
                else -> "Up next"
            },
            type.body,
            color = colors.muted,
        )
        val question = food.refillQuestion
        Gap(Space.card)
        if (question != null) {
            HText(question, type.label)
            Gap(Space.item)
            Row(horizontalArrangement = Arrangement.spacedBy(Space.inside)) {
                SecondaryButton("Meals", actions.openFood, Modifier.weight(1f))
                PrimaryButton("Refill", actions.refillFood, Modifier.weight(1f))
            }
        } else {
            val mealId = food.nextMealId
            when {
                !food.hasPlan -> SecondaryButton("Set it up", actions.openFood, Modifier.fillMaxWidth())
                mealId != null -> SecondaryButton("See the recipe", { actions.openRecipe(mealId) }, Modifier.fillMaxWidth())
                else -> SecondaryButton("See meals", actions.openFood, Modifier.fillMaxWidth())
            }
        }
    }
}

/** Today's routine: how much is done, the next task, and a button that ticks it. */
@Composable
internal fun RoutineCard(routine: RoutineToday, onOpen: () -> Unit, onDone: (String) -> Unit, modifier: Modifier) {
    val colors = HabitaTheme.colors
    val type = HabitaTheme.typography
    HabitaCard(modifier.fillMaxWidth(), onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Overline(routine.nextGroup?.let { "Routine · $it" } ?: "Routine", Modifier.weight(1f).padding(end = Space.inside), color = colors.accent)
            HText("${routine.done} of ${routine.total}", type.caption, color = colors.muted)
        }
        Gap(Space.inside)
        HText(routine.nextTask ?: "All done for today", type.headline)
        if (routine.nextTask == null) {
            Gap(Space.tiny)
            HText("Reset it in the routine to start again.", type.body, color = colors.muted)
        }
        Gap(Space.item)
        ProgressBar(if (routine.total > 0) routine.done.toFloat() / routine.total else 0f, height = 6.dp)
        Gap(Space.card)
        val next = routine.nextTaskId
        if (next != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.inside)) {
                SecondaryButton("See all", onOpen, Modifier.weight(1f))
                PrimaryButton("Done", { onDone(next) }, Modifier.weight(1f))
            }
        } else {
            SecondaryButton("See the list", onOpen, Modifier.fillMaxWidth())
        }
    }
}

@Composable
internal fun GymCard(gym: GymToday, onStart: (String) -> Unit, onOpen: () -> Unit, modifier: Modifier) {
    val colors = HabitaTheme.colors
    val type = HabitaTheme.typography
    HabitaCard(modifier.fillMaxWidth(), onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Overline(if (gym.inProgress) "Gym · in progress" else "Gym · up next", Modifier.weight(1f).padding(end = Space.inside), color = colors.accent)
            HText(weekLineOf(gym), type.caption, color = colors.muted)
        }
        Gap(Space.inside)
        HText(gym.name, type.headline)
        Gap(Space.tiny)
        HText(gym.detail, type.body, color = colors.muted)
        Gap(Space.card)
        WeekDots(gym.trainedDays, gym.todayIndex)
        if (gym.waistDue) {
            Gap(Space.card)
            HText("Sunday: measure your waist and log it in the gym.", type.caption, color = colors.accent)
        }
        Gap(Space.card)
        PrimaryButton(if (gym.inProgress) "Resume workout" else "Start workout", { onStart(gym.workoutId) }, Modifier.fillMaxWidth())
    }
}

/** Monday to Sunday as dots: filled for a day with a workout, ringed for today. */
@Composable
private fun WeekDots(trained: Set<Int>, today: Int) {
    val colors = HabitaTheme.colors
    val type = HabitaTheme.typography
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        listOf("M", "T", "W", "T", "F", "S", "S").forEachIndexed { index, letter ->
            val done = index in trained
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.semantics(mergeDescendants = true) { if (done) contentDescription = "Worked out" },
            ) {
                HText(letter, type.caption, color = if (index == today) colors.text else colors.muted)
                Gap(Space.inside)
                Box(
                    Modifier
                        .size(28.dp)
                        .background(if (done) colors.accent else Color.Transparent, CircleShape)
                        .then(if (done) Modifier else Modifier.border(1.5.dp, if (index == today) colors.accent else colors.border, CircleShape)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (done) HText("✓", type.caption, color = colors.onAccent, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
internal fun ExpenseCard(expense: ExpenseToday, onOpen: () -> Unit, onAdd: () -> Unit, modifier: Modifier) {
    val colors = HabitaTheme.colors
    val type = HabitaTheme.typography
    HabitaCard(modifier.fillMaxWidth(), onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Overline("${expense.monthName} · expenses", Modifier.weight(1f).padding(end = Space.inside), color = colors.accent)
            if (expense.toSort > 0) {
                HText(if (expense.toSort == 1) "1 to sort" else "${expense.toSort} to sort", type.caption, color = colors.accent)
            }
        }
        Gap(Space.inside)
        if (expense.incomeSet) {
            val over = expense.leftPaise < 0
            AmountLeft(
                paise = if (over) -expense.leftPaise else expense.leftPaise,
                style = type.number,
                color = if (over) colors.error else colors.text,
            )
            HText(
                if (over) "over this month's income" else "left of ${formatRupees(expense.incomePaise)}",
                type.body,
                color = colors.muted,
            )
            Gap(Space.item)
            ProgressBar(
                progress = if (expense.incomePaise > 0) expense.spentPaise.toFloat() / expense.incomePaise else 0f,
                height = 6.dp,
                color = if (over) colors.error else colors.accent,
            )
        } else {
            CountingText(value = expense.spentPaise, format = { formatRupees(it) }, style = type.number)
            HText("spent this month · set an income to see what's left", type.body, color = colors.muted)
        }
        if (expense.recent.isNotEmpty()) {
            Gap(Space.card)
            expense.recent.forEachIndexed { index, payment ->
                if (index > 0) Divider(Modifier.padding(vertical = 12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        HText(payment.description, type.bodyStrong, maxLines = 1)
                        HText(payment.category, type.caption, color = colors.muted, maxLines = 1)
                    }
                    HText(formatRupees(payment.amountPaise), type.bodyStrong)
                }
            }
        }
        Gap(Space.card)
        SecondaryButton("Add expense", onAdd, Modifier.fillMaxWidth())
    }
}

/** "2 of 5 this week"; just the count once the week's goal is passed. */
internal fun weekLineOf(gym: GymToday): String = when {
    gym.workoutsThisWeek == 0 -> "None yet this week"
    gym.workoutsThisWeek > gym.weeklyGoal -> "${gym.workoutsThisWeek} this week"
    else -> "${gym.workoutsThisWeek} of ${gym.weeklyGoal} this week"
}

internal fun partOfDay(hour: Int): String = when (hour) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    else -> "Good evening"
}