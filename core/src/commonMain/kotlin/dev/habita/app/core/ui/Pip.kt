package dev.habita.app.core.ui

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
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.habita.app.core.theme.HabitaColors
import dev.habita.app.core.theme.HabitaTheme
import dev.habita.app.core.theme.Space
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * Whether Pip, the optional mascot, shows around the app. The app provides it from the mascot
 * setting; every screen that has a Pip checks it, so with it off nothing on screen changes.
 */
val LocalMascot = compositionLocalOf { false }

/** How Pip looks while saying something. */
enum class PipMood { HAPPY, PROUD, SLEEPY, WORRIED }

/** What Pip wears or holds, so each part of the app has its own Pip. */
enum class PipProp {
    /** Just Pip and its sprout: home. */
    NONE,

    /** A raised, waving arm: hello at the login screen. */
    WAVE,

    /** A headband and a dumbbell it curls: the gym. */
    DUMBBELL,

    /** A water bottle: the rest between sets. */
    BOTTLE,

    /** A medal: a finished workout. */
    MEDAL,

    /** A spinning coin: expenses. */
    COIN,

    /** A clipboard with ticks: the routine. */
    CLIPBOARD,

    /** A chef's hat in place of the sprout: food. */
    CHEF_HAT,
}

/** Pip's hop on a tap: [value] is 0 at rest and 1 at the top of a hop. */
class PipHop internal constructor(private val scope: CoroutineScope) {
    private val lift = Animatable(0f)

    val value: Float get() = lift.value

    fun hop() {
        scope.launch {
            lift.animateTo(1f, tween(120))
            lift.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow))
        }
    }
}

@Composable
fun rememberPipHop(): PipHop {
    val scope = rememberCoroutineScope()
    return remember(scope) { PipHop(scope) }
}

/**
 * Pip with a speech bubble saying [text], in the form [prop] gives it. A tap on Pip or the bubble
 * makes Pip hop. Show it only when [LocalMascot] is on.
 */
@Composable
fun PipSays(
    text: String,
    modifier: Modifier = Modifier,
    mood: PipMood = PipMood.HAPPY,
    prop: PipProp = PipProp.NONE,
) {
    val hop = rememberPipHop()
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Pip(
            mood = mood,
            prop = prop,
            hop = hop.value,
            modifier = Modifier
                .size(width = 64.dp, height = 72.dp)
                .clickable(interactionSource = null, indication = null, role = Role.Button, onClickLabel = "Say hi to Pip", onClick = hop::hop),
        )
        Gap(Space.inside)
        HabitaCard(Modifier.weight(1f), onClick = hop::hop) {
            Overline("Pip", color = HabitaTheme.colors.accent)
            Gap(Space.tiny)
            ContentSwap(text) { shown -> HText(shown, HabitaTheme.typography.bodyStrong) }
        }
    }
}

/**
 * Pip: a round body in the theme's main colour with a sprout on top, plus its [prop]. Pip bobs
 * gently, blinks now and then, and lifts by [hop] (0 resting, 1 at the top of a hop). Every colour
 * comes from the theme, so Pip fits every colour and style.
 */
@Composable
fun Pip(mood: PipMood, modifier: Modifier, prop: PipProp = PipProp.NONE, hop: Float = 0f) {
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
    Canvas(modifier.semantics { contentDescription = "Pip" }) {
        val body = PipBody.of(this, prop)
        drawShadow(colors, body, squeeze = 1f - hop * 0.35f)
        val lift = bob * 2.dp.toPx() + hop * 14.dp.toPx()
        translate(top = -lift) {
            if (prop != PipProp.CHEF_HAT) drawSprout(colors, body)
            drawOval(colors.accent, topLeft = Offset(body.cx - body.rx, body.cy - body.ry), size = Size(body.rx * 2, body.ry * 2))
            drawFace(colors, body, mood, blinking)
            drawProp(colors, body, prop, bob)
        }
    }
}

/** Where Pip's body sits: centred, or moved left to leave room for something held. */
private class PipBody(val cx: Float, val cy: Float, val rx: Float, val ry: Float, val w: Float, val line: Float) {
    val top: Float get() = cy - ry

    companion object {
        private val held = setOf(PipProp.DUMBBELL, PipProp.BOTTLE, PipProp.COIN, PipProp.CLIPBOARD)

        fun of(scope: DrawScope, prop: PipProp): PipBody = with(scope) {
            val w = size.width
            val side = prop in held
            val rx = w * (if (side) 0.33f else 0.40f)
            val ry = rx * 0.9f
            PipBody(
                cx = if (side) w * 0.38f else w / 2,
                cy = size.height - ry - 6.dp.toPx(),
                rx = rx,
                ry = ry,
                w = w,
                line = 2.5.dp.toPx(),
            )
        }
    }
}

private fun DrawScope.drawShadow(colors: HabitaColors, body: PipBody, squeeze: Float) {
    val width = body.rx * 1.55f * squeeze
    val height = 6.dp.toPx() * squeeze
    drawOval(
        color = colors.text.copy(alpha = 0.10f),
        topLeft = Offset(body.cx - width / 2, size.height - height - 1.dp.toPx()),
        size = Size(width, height),
    )
}

/** A stem and two leaves, in the highlight colour. */
private fun DrawScope.drawSprout(colors: HabitaColors, body: PipBody) {
    val stemTop = body.top - body.w * 0.16f
    drawLine(colors.highlight, Offset(body.cx, body.top + body.line), Offset(body.cx, stemTop), strokeWidth = body.line, cap = StrokeCap.Round)
    val leaf = Size(body.w * 0.20f, body.w * 0.10f)
    rotate(-28f, pivot = Offset(body.cx, stemTop)) {
        drawOval(colors.highlight, topLeft = Offset(body.cx, stemTop - leaf.height / 2), size = leaf)
    }
    rotate(28f, pivot = Offset(body.cx, stemTop)) {
        drawOval(colors.highlight, topLeft = Offset(body.cx - leaf.width, stemTop - leaf.height / 2), size = leaf)
    }
}

/** Cheeks, eyes and mouth for [mood], with a "z" when sleepy and a drop of sweat when worried. */
private fun DrawScope.drawFace(colors: HabitaColors, body: PipBody, mood: PipMood, blinking: Boolean) {
    val face = colors.onAccent
    val cx = body.cx
    val cy = body.cy
    val rx = body.rx
    val ry = body.ry
    val w = body.w
    val line = body.line

    val cheek = w * 0.055f
    drawCircle(face.copy(alpha = 0.22f), cheek, Offset(cx - rx * 0.62f, cy + ry * 0.20f))
    drawCircle(face.copy(alpha = 0.22f), cheek, Offset(cx + rx * 0.62f, cy + ry * 0.20f))

    val eyeY = cy - ry * 0.08f
    val eye = rx * 0.14f
    listOf(cx - rx * 0.38f, cx + rx * 0.38f).forEach { x ->
        val box = Size(eye * 2.6f, eye * 2.6f)
        when {
            mood == PipMood.SLEEPY -> drawArc(
                face, 20f, 140f, useCenter = false,
                topLeft = Offset(x - eye * 1.3f, eyeY - eye * 1.3f), size = box,
                style = Stroke(line, cap = StrokeCap.Round),
            )
            mood == PipMood.PROUD -> drawArc(
                face, 200f, 140f, useCenter = false,
                topLeft = Offset(x - eye * 1.3f, eyeY - eye * 0.6f), size = box,
                style = Stroke(line, cap = StrokeCap.Round),
            )
            blinking -> drawLine(face, Offset(x - eye, eyeY), Offset(x + eye, eyeY), strokeWidth = line, cap = StrokeCap.Round)
            else -> drawCircle(face, eye, Offset(x, eyeY))
        }
    }

    val mouthY = cy + ry * 0.22f
    val mouth = rx * 0.34f
    when (mood) {
        PipMood.HAPPY, PipMood.PROUD -> drawArc(
            face, 20f, 140f, useCenter = false,
            topLeft = Offset(cx - mouth / 2, mouthY - mouth / 2), size = Size(mouth, mouth * 0.8f),
            style = Stroke(line, cap = StrokeCap.Round),
        )
        PipMood.SLEEPY -> drawCircle(face, rx * 0.09f, Offset(cx, mouthY + mouth * 0.1f), style = Stroke(line * 0.8f))
        PipMood.WORRIED -> {
            val wave = Path().apply {
                moveTo(cx - mouth / 2, mouthY + mouth * 0.15f)
                cubicTo(cx - mouth / 4, mouthY - mouth * 0.05f, cx + mouth / 4, mouthY + mouth * 0.35f, cx + mouth / 2, mouthY + mouth * 0.15f)
            }
            drawPath(wave, face, style = Stroke(line, cap = StrokeCap.Round))
        }
    }

    when (mood) {
        PipMood.SLEEPY -> {
            val at = Offset(cx + rx * 0.85f, body.top - w * 0.02f)
            val z = w * 0.10f
            val path = Path().apply {
                moveTo(at.x, at.y)
                lineTo(at.x + z, at.y)
                lineTo(at.x, at.y + z)
                lineTo(at.x + z, at.y + z)
            }
            drawPath(path, colors.muted, style = Stroke(line * 0.8f, cap = StrokeCap.Round))
        }
        PipMood.WORRIED -> {
            val x = cx + rx * 0.88f
            val y = cy - ry * 0.55f
            val r = w * 0.045f
            val drop = Path().apply {
                moveTo(x, y - r * 2.2f)
                cubicTo(x + r * 0.4f, y - r, x + r, y - r * 0.4f, x + r, y)
                cubicTo(x + r, y + r * 1.3f, x - r, y + r * 1.3f, x - r, y)
                cubicTo(x - r, y - r * 0.4f, x - r * 0.4f, y - r, x, y - r * 2.2f)
                close()
            }
            drawPath(drop, colors.muted)
        }
        else -> Unit
    }
}

/** What Pip wears or holds. [bob] (0 to 1) moves the held thing a little, in time with Pip. */
private fun DrawScope.drawProp(colors: HabitaColors, body: PipBody, prop: PipProp, bob: Float) {
    val cx = body.cx
    val cy = body.cy
    val rx = body.rx
    val ry = body.ry
    val w = body.w
    val line = body.line
    val handX = w * 0.82f
    when (prop) {
        PipProp.NONE -> Unit

        PipProp.WAVE -> {
            val shoulder = Offset(cx + rx * 0.75f, cy - ry * 0.15f)
            rotate(-20f + 40f * bob, pivot = shoulder) {
                val hand = Offset(shoulder.x + rx * 0.35f, shoulder.y - ry * 0.75f)
                drawLine(colors.accent, shoulder, hand, strokeWidth = w * 0.07f, cap = StrokeCap.Round)
                drawCircle(colors.accent, w * 0.065f, hand)
            }
            // Little motion marks beside the hand.
            val mark = Offset(cx + rx * 1.35f, cy - ry * 1.0f)
            drawArc(
                colors.muted, -60f, 70f, useCenter = false,
                topLeft = Offset(mark.x - w * 0.08f, mark.y - w * 0.08f), size = Size(w * 0.16f, w * 0.16f),
                style = Stroke(line * 0.7f, cap = StrokeCap.Round),
            )
        }

        PipProp.DUMBBELL -> {
            // A headband across the forehead, its ends trailing to one side.
            val bandY = cy - ry * 0.52f
            drawLine(colors.onAccent, Offset(cx - rx * 0.78f, bandY), Offset(cx + rx * 0.78f, bandY), strokeWidth = line * 1.3f, cap = StrokeCap.Round)
            drawLine(colors.onAccent, Offset(cx - rx * 0.78f, bandY), Offset(cx - rx * 1.05f, bandY + ry * 0.22f), strokeWidth = line, cap = StrokeCap.Round)
            // A dumbbell, curled up and down.
            val y = cy + ry * 0.15f - bob * 5.dp.toPx()
            val half = w * 0.10f
            drawLine(colors.text, Offset(handX - half, y), Offset(handX + half, y), strokeWidth = line, cap = StrokeCap.Round)
            val plate = Size(w * 0.06f, w * 0.17f)
            listOf(handX - half, handX + half - plate.width).forEach { x ->
                drawRoundRect(colors.text, topLeft = Offset(x, y - plate.height / 2), size = plate, cornerRadius = CornerRadius(line))
            }
        }

        PipProp.BOTTLE -> {
            val bottle = Size(w * 0.13f, w * 0.26f)
            val left = handX - bottle.width / 2
            val top = cy - bottle.height * 0.55f - bob * 2.dp.toPx()
            drawRoundRect(colors.card, topLeft = Offset(left, top), size = bottle, cornerRadius = CornerRadius(line * 1.5f))
            // Water filling the lower part.
            val water = bottle.height * 0.55f
            drawRoundRect(colors.accent, topLeft = Offset(left, top + bottle.height - water), size = Size(bottle.width, water), cornerRadius = CornerRadius(line * 1.5f))
            drawRoundRect(colors.text, topLeft = Offset(left, top), size = bottle, cornerRadius = CornerRadius(line * 1.5f), style = Stroke(line * 0.7f))
            val cap = Size(bottle.width * 0.6f, w * 0.05f)
            drawRoundRect(colors.text, topLeft = Offset(handX - cap.width / 2, top - cap.height), size = cap, cornerRadius = CornerRadius(line * 0.5f))
        }

        PipProp.MEDAL -> {
            val r = w * 0.075f
            val center = Offset(cx, cy + ry * 0.70f)
            drawLine(colors.onAccent, Offset(center.x - r * 1.1f, center.y - r * 2.1f), Offset(center.x, center.y - r * 0.8f), strokeWidth = line, cap = StrokeCap.Round)
            drawLine(colors.onAccent, Offset(center.x + r * 1.1f, center.y - r * 2.1f), Offset(center.x, center.y - r * 0.8f), strokeWidth = line, cap = StrokeCap.Round)
            drawCircle(colors.onAccent, r * 1.25f, center)
            drawCircle(colors.highlight, r, center)
            drawCircle(colors.onHighlight, r * 0.45f, center, style = Stroke(line * 0.6f))
        }

        PipProp.COIN -> {
            val r = w * 0.11f
            val center = Offset(handX, cy - ry * 0.05f)
            // Spins by squeezing sideways in time with Pip's bob.
            scale(scaleX = 0.45f + 0.55f * bob, scaleY = 1f, pivot = center) {
                drawCircle(colors.background, r + line, center)
                drawCircle(colors.highlight, r, center)
                drawCircle(colors.onHighlight, r * 0.62f, center, style = Stroke(line * 0.6f))
            }
        }

        PipProp.CLIPBOARD -> {
            val board = Size(w * 0.20f, w * 0.27f)
            val left = handX - board.width / 2
            val top = cy - board.height * 0.5f
            drawRoundRect(colors.card, topLeft = Offset(left, top), size = board, cornerRadius = CornerRadius(line))
            drawRoundRect(colors.text, topLeft = Offset(left, top), size = board, cornerRadius = CornerRadius(line), style = Stroke(line * 0.7f))
            val clip = Size(board.width * 0.5f, w * 0.05f)
            drawRoundRect(colors.text, topLeft = Offset(handX - clip.width / 2, top - clip.height / 2), size = clip, cornerRadius = CornerRadius(line * 0.5f))
            // Two ticked lines.
            listOf(0.38f, 0.70f).forEach { at ->
                val y = top + board.height * at
                val tick = Path().apply {
                    moveTo(left + board.width * 0.15f, y)
                    lineTo(left + board.width * 0.28f, y + board.width * 0.12f)
                    lineTo(left + board.width * 0.45f, y - board.width * 0.10f)
                }
                drawPath(tick, colors.accent, style = Stroke(line * 0.7f, cap = StrokeCap.Round))
                drawLine(colors.muted, Offset(left + board.width * 0.55f, y), Offset(left + board.width * 0.85f, y), strokeWidth = line * 0.6f, cap = StrokeCap.Round)
            }
        }

        PipProp.CHEF_HAT -> {
            val top = body.top
            val band = Size(rx * 1.05f, w * 0.09f)
            val bandTopLeft = Offset(cx - band.width / 2, top - band.height * 0.6f)
            val puffs = listOf(
                Offset(cx - rx * 0.36f, top - w * 0.13f) to w * 0.10f,
                Offset(cx, top - w * 0.19f) to w * 0.12f,
                Offset(cx + rx * 0.36f, top - w * 0.13f) to w * 0.10f,
            )
            // Outline first, then fill, so only the outer edge of the hat shows a line.
            val edge = colors.text.copy(alpha = 0.55f)
            puffs.forEach { (center, r) -> drawCircle(edge, r + line * 0.8f, center) }
            drawRect(edge, topLeft = Offset(bandTopLeft.x - line * 0.8f, bandTopLeft.y), size = Size(band.width + line * 1.6f, band.height + line * 0.8f))
            puffs.forEach { (center, r) -> drawCircle(colors.card, r, center) }
            drawRect(colors.card, topLeft = bandTopLeft, size = band)
        }
    }
}