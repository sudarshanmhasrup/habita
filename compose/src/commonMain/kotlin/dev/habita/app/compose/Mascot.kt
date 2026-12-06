package dev.habita.app.compose

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.habita.app.core.theme.HabitaTheme
import dev.habita.app.core.theme.Space
import dev.habita.app.core.ui.ContentSwap
import dev.habita.app.core.ui.Gap
import dev.habita.app.core.ui.HText
import dev.habita.app.core.ui.HabitaCard
import dev.habita.app.core.ui.Overline
import dev.habita.app.core.ui.Pip
import dev.habita.app.core.ui.PipMood
import dev.habita.app.core.ui.rememberPipHop
import dev.habita.app.feature.expense.data.formatRupees

/** One thing Pip can say on home, and the face it says it with. */
internal data class MascotLine(val text: String, val mood: PipMood)

/**
 * Pip on home: the plain Pip, saying one line about the day. A tap on Pip or the bubble moves to
 * the next line with a hop. Shown only with the mascot on; the other screens have their own Pip.
 */
@Composable
internal fun MascotCard(hour: Int, today: HomeToday, modifier: Modifier = Modifier) {
    val lines = mascotLines(hour, today)
    var index by remember { mutableIntStateOf(0) }
    val line = lines[index % lines.size]
    val hop = rememberPipHop()
    val next = {
        index++
        hop.hop()
    }
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Pip(
            mood = line.mood,
            hop = hop.value,
            modifier = Modifier
                .size(width = 76.dp, height = 84.dp)
                .clickable(interactionSource = null, indication = null, role = Role.Button, onClickLabel = "Next line", onClick = next),
        )
        Gap(Space.inside)
        HabitaCard(Modifier.weight(1f), onClick = next) {
            Overline("Pip", color = HabitaTheme.colors.accent)
            Gap(Space.tiny)
            ContentSwap(line, key = { it.text }) { shown ->
                HText(shown.text, HabitaTheme.typography.bodyStrong)
            }
        }
    }
}

/**
 * Everything worth saying right now, most useful first. Never empty: a greeting for the time of
 * day always comes last.
 */
internal fun mascotLines(hour: Int, today: HomeToday): List<MascotLine> = buildList {
    val gym = today.gym
    val routine = today.routine
    val expense = today.expense
    val food = today.food
    if (hour >= 23 || hour < 5) add(MascotLine("It's late. Sleep counts as training too.", PipMood.SLEEPY))
    if (expense != null && expense.incomeSet && expense.leftPaise < 0) {
        add(MascotLine("We're over this month's income. Easy on the spending for a bit?", PipMood.WORRIED))
    }
    when {
        gym == null -> Unit
        gym.inProgress -> add(MascotLine("A workout is still going. Let's finish it!", PipMood.HAPPY))
        gym.todayIndex in gym.trainedDays -> add(MascotLine("You trained today. Proud of you!", PipMood.PROUD))
        else -> add(MascotLine("${gym.name} is up next. I'll cheer from here.", PipMood.HAPPY))
    }
    if (routine != null && routine.total > 0) {
        val task = routine.nextTask
        if (task == null) {
            add(MascotLine("Routine all done for today. Look at you go!", PipMood.PROUD))
        } else {
            add(MascotLine("Next on the routine: $task.", PipMood.HAPPY))
        }
    }
    if (expense != null) {
        when {
            expense.toSort == 1 -> add(MascotLine("One payment is waiting to be sorted.", PipMood.HAPPY))
            expense.toSort > 1 -> add(MascotLine("${expense.toSort} payments are waiting to be sorted.", PipMood.HAPPY))
            expense.incomeSet && expense.leftPaise >= 0 -> {
                add(MascotLine("${formatRupees(expense.leftPaise)} left this month. Nice and steady.", PipMood.HAPPY))
            }
        }
    }
    val meal = food?.nextMeal
    if (food != null && food.hasPlan && meal != null) add(MascotLine("Up next to eat: $meal.", PipMood.HAPPY))
    add(
        when (hour) {
            in 5..11 -> MascotLine("Morning! One small step at a time.", PipMood.HAPPY)
            in 12..16 -> MascotLine("Afternoon check-in: had some water?", PipMood.HAPPY)
            else -> MascotLine("Evening! Be proud of what you did today.", PipMood.HAPPY)
        },
    )
}