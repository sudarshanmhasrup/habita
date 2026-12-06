package dev.habita.app.compose

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.habita.app.core.theme.HabitaColors
import dev.habita.app.core.theme.HabitaTheme
import dev.habita.app.core.theme.Space
import dev.habita.app.core.ui.ContentSwap
import dev.habita.app.core.ui.Gap
import dev.habita.app.core.ui.HText
import dev.habita.app.core.ui.HabitaCard
import dev.habita.app.core.ui.Overline
import dev.habita.app.feature.expense.data.formatRupees
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

/** How Pip looks while saying a line. */
internal enum class Mood { HAPPY, PROUD, SLEEPY, WORRIED }

/** One thing Pip can say, and the face it says it with. */
internal data class MascotLine(val text: String, val mood: Mood)

/**
 * Pip, the optional buddy on home: a little round sprout in the theme's colours that says one line
 * about the day. A tap on Pip or the bubble moves to the next line. It is switched on in the theme
 * sheet and is off by default, so home stays exactly as it was until it is turned on.
 */
@Composable
internal fun MascotCard(hour: Int, today: HomeToday, modifier: Modifier = Modifier) {
    val lines = mascotLines(hour, today)
    var index by remember { mutableIntStateOf(0) }
    val line = lines[index % lines.size]
    val hop = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val next = {
        index++
        scope.launch {
            hop.animateTo(1f, tween(120))
            hop.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow))
        }
        Unit
    }
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Pip(
            mood = line.mood,
            hop = hop.value,
            modifier = Modifier
                .size(width = 76.dp, height = 84.dp)
                .clickable(interactionSource = null, indication = null, role = Role.Button, onClickLabel = "Next line", onClick = next)
                .semantics { contentDescription = "Pip, your Habita buddy" },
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
    if (hour >= 23 || hour < 5) add(MascotLine("It's late. Sleep counts as training too.", Mood.SLEEPY))
    if (expense != null && expense.incomeSet && expense.leftPaise < 0) {
        add(MascotLine("We're over this month's income. Easy on the spending for a bit?", Mood.WORRIED))
    }
    when {
        gym == null -> Unit
        gym.inProgress -> add(MascotLine("A workout is still going. Let's finish it!", Mood.HAPPY))
        gym.todayIndex in gym.trainedDays -> add(MascotLine("You trained today. Proud of you!", Mood.PROUD))
        else -> add(MascotLine("${gym.name} is up next. I'll cheer from here.", Mood.HAPPY))
    }
    if (routine != null && routine.total > 0) {
        val task = routine.nextTask
        if (task == null) {
            add(MascotLine("Routine all done for today. Look at you go!", Mood.PROUD))
        } else {
            add(MascotLine("Next on the routine: $task.", Mood.HAPPY))
        }
    }
    if (expense != null) {
        when {
            expense.toSort == 1 -> add(MascotLine("One payment is waiting to be sorted.", Mood.HAPPY))
            expense.toSort > 1 -> add(MascotLine("${expense.toSort} payments are waiting to be sorted.", Mood.HAPPY))
            expense.incomeSet && expense.leftPaise >= 0 -> {
                add(MascotLine("${formatRupees(expense.leftPaise)} left this month. Nice and steady.", Mood.HAPPY))
            }
        }
    }
    val meal = food?.nextMeal
    if (food != null && food.hasPlan && meal != null) add(MascotLine("Up next to eat: $meal.", Mood.HAPPY))
    add(
        when (hour) {
            in 5..11 -> MascotLine("Morning! One small step at a time.", Mood.HAPPY)
            in 12..16 -> MascotLine("Afternoon check-in: had some water?", Mood.HAPPY)
            else -> MascotLine("Evening! Be proud of what you did today.", Mood.HAPPY)
        },
    )
}

/**
 * Pip: a round body in the theme's main colour with a sprout on top. Pip bobs gently, blinks now
 * and then, and hops by [hop] (0 resting, 1 at the top of a hop).
 */
@Composable
private fun Pip(mood: Mood, hop: Float, modifier: Modifier) {
    val colors = HabitaTheme.colors
    val bob by rememberInfiniteTransition(label = "pip").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pipBob",
    )
    var blinking by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(Random.nextLong(2_500, 5_500))
            blinking = true
            delay(140)
            blinking = false
        }
    }
    Canvas(modifier) {
        val lift = (bob * 2.dp.toPx()) + hop * 14.dp.toPx()
        drawShadow(colors, squeeze = 1f - hop * 0.35f)
        translate(top = -lift) { drawPip(colors, mood, blinking) }
    }
}

private fun DrawScope.drawShadow(colors: HabitaColors, squeeze: Float) {
    val width = size.width * 0.62f * squeeze
    val height = 6.dp.toPx() * squeeze
    drawOval(
        color = colors.text.copy(alpha = 0.10f),
        topLeft = Offset((size.width - width) / 2, size.height - height - 1.dp.toPx()),
        size = Size(width, height),
    )
}

private fun DrawScope.drawPip(colors: HabitaColors, mood: Mood, blinking: Boolean) {
    val w = size.width
    val cx = w / 2
    val rx = w * 0.40f
    val ry = w * 0.36f
    val cy = size.height - ry - 6.dp.toPx()
    val top = cy - ry
    val line = 2.5.dp.toPx()
    val face = colors.onAccent

    // The sprout: a stem and two leaves, in the highlight colour.
    val stemTop = top - w * 0.16f
    drawLine(colors.highlight, Offset(cx, top + line), Offset(cx, stemTop), strokeWidth = line, cap = StrokeCap.Round)
    val leaf = Size(w * 0.20f, w * 0.10f)
    rotate(-28f, pivot = Offset(cx, stemTop)) {
        drawOval(colors.highlight, topLeft = Offset(cx, stemTop - leaf.height / 2), size = leaf)
    }
    rotate(28f, pivot = Offset(cx, stemTop)) {
        drawOval(colors.highlight, topLeft = Offset(cx - leaf.width, stemTop - leaf.height / 2), size = leaf)
    }

    // The body.
    drawOval(colors.accent, topLeft = Offset(cx - rx, cy - ry), size = Size(rx * 2, ry * 2))

    // Cheeks.
    val cheek = w * 0.06f
    drawCircle(face.copy(alpha = 0.22f), cheek, Offset(cx - rx * 0.62f, cy + ry * 0.20f))
    drawCircle(face.copy(alpha = 0.22f), cheek, Offset(cx + rx * 0.62f, cy + ry * 0.20f))

    // Eyes: dots, a line mid-blink, sleepy curves, or happy arcs when proud.
    val eyeY = cy - ry * 0.08f
    val eyeGap = rx * 0.38f
    val eye = w * 0.055f
    listOf(cx - eyeGap, cx + eyeGap).forEach { x ->
        when {
            mood == Mood.SLEEPY -> drawArc(
                face, 20f, 140f, useCenter = false,
                topLeft = Offset(x - eye * 1.3f, eyeY - eye * 1.3f), size = Size(eye * 2.6f, eye * 2.6f),
                style = Stroke(line, cap = StrokeCap.Round),
            )
            mood == Mood.PROUD -> drawArc(
                face, 200f, 140f, useCenter = false,
                topLeft = Offset(x - eye * 1.3f, eyeY - eye * 0.6f), size = Size(eye * 2.6f, eye * 2.6f),
                style = Stroke(line, cap = StrokeCap.Round),
            )
            blinking -> drawLine(face, Offset(x - eye, eyeY), Offset(x + eye, eyeY), strokeWidth = line, cap = StrokeCap.Round)
            else -> drawCircle(face, eye, Offset(x, eyeY))
        }
    }

    // Mouth.
    val mouthY = cy + ry * 0.22f
    val mouth = rx * 0.34f
    when (mood) {
        Mood.HAPPY, Mood.PROUD -> drawArc(
            face, 20f, 140f, useCenter = false,
            topLeft = Offset(cx - mouth / 2, mouthY - mouth / 2), size = Size(mouth, mouth * 0.8f),
            style = Stroke(line, cap = StrokeCap.Round),
        )
        Mood.SLEEPY -> drawCircle(face, w * 0.035f, Offset(cx, mouthY + mouth * 0.1f), style = Stroke(line * 0.8f))
        Mood.WORRIED -> {
            val wave = Path().apply {
                moveTo(cx - mouth / 2, mouthY + mouth * 0.15f)
                cubicTo(cx - mouth / 4, mouthY - mouth * 0.05f, cx + mouth / 4, mouthY + mouth * 0.35f, cx + mouth / 2, mouthY + mouth * 0.15f)
            }
            drawPath(wave, face, style = Stroke(line, cap = StrokeCap.Round))
        }
    }

    // Extras: a "z" for sleepy, a drop of sweat for worried.
    when (mood) {
        Mood.SLEEPY -> drawZ(colors.muted, Offset(cx + rx * 0.85f, top - w * 0.02f), w * 0.11f, line * 0.8f)
        Mood.WORRIED -> {
            val dropX = cx + rx * 0.88f
            val dropY = cy - ry * 0.55f
            val r = w * 0.045f
            val drop = Path().apply {
                moveTo(dropX, dropY - r * 2.2f)
                cubicTo(dropX + r * 0.4f, dropY - r, dropX + r, dropY - r * 0.4f, dropX + r, dropY)
                cubicTo(dropX + r, dropY + r * 1.3f, dropX - r, dropY + r * 1.3f, dropX - r, dropY)
                cubicTo(dropX - r, dropY - r * 0.4f, dropX - r * 0.4f, dropY - r, dropX, dropY - r * 2.2f)
                close()
            }
            drawPath(drop, colors.muted)
        }
        else -> Unit
    }
}

/** A small hand-drawn "z" with its top left corner at [at]. */
private fun DrawScope.drawZ(color: Color, at: Offset, size: Float, stroke: Float) {
    val z = Path().apply {
        moveTo(at.x, at.y)
        lineTo(at.x + size, at.y)
        lineTo(at.x, at.y + size)
        lineTo(at.x + size, at.y + size)
    }
    drawPath(z, color, style = Stroke(stroke, cap = StrokeCap.Round))
}