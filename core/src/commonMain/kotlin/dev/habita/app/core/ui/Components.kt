package dev.habita.app.core.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.runtime.ReadOnlyComposable
import dev.habita.app.core.theme.CardEdge
import dev.habita.app.core.theme.PageDecor
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.habita.app.core.theme.HabitaTheme
import dev.habita.app.core.theme.Space
import kotlinx.coroutines.delay

/** The corner of a card in the current look. */
val CardShape: Shape
    @Composable @ReadOnlyComposable get() = HabitaTheme.shapes.card

/** The corner of a button or chip in the current look: a pill in most. */
val ControlShape: Shape
    @Composable @ReadOnlyComposable get() = HabitaTheme.shapes.control
private val TagShape = RoundedCornerShape(percent = 50)

/** Plain text in the theme's colors. */
@Composable
fun HText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = HabitaTheme.colors.text,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style.copy(color = color, textAlign = textAlign ?: TextAlign.Unspecified),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
fun HIcon(icon: ImageVector, contentDescription: String?, modifier: Modifier = Modifier, tint: Color = HabitaTheme.colors.text) {
    Image(icon, contentDescription, modifier.size(24.dp), colorFilter = ColorFilter.tint(tint))
}

/**
 * A full screen: the background, a soft graphite fade at the top, and padding that keeps content
 * clear of the system bars and the keyboard. On wide screens the content is centred and kept to
 * [MaxContentWidth].
 */
@Composable
fun HabitaScreen(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = HabitaTheme.colors
    val page = HabitaTheme.shapes.page
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .background(colors.background)
            .drawBehind {
                when (page) {
                    PageDecor.GLOW -> drawRect(
                        Brush.radialGradient(
                            0f to colors.backgroundTop,
                            1f to colors.background,
                            center = Offset(size.width / 2, 0f),
                            radius = maxOf(size.width, size.height * 0.6f),
                        ),
                    )
                    else -> drawRect(
                        Brush.verticalGradient(
                            0f to colors.backgroundTop,
                            1f to colors.background,
                            endY = size.height * 0.45f,
                        ),
                    )
                }
                if (page == PageDecor.GRID) {
                    // Graph paper: faint lines every 18 dp.
                    val step = 18.dp.toPx()
                    val line = colors.border.copy(alpha = 0.45f)
                    var x = 0f
                    while (x < size.width) { drawLine(line, Offset(x, 0f), Offset(x, size.height), 1f); x += step }
                    var y = 0f
                    while (y < size.height) { drawLine(line, Offset(0f, y), Offset(size.width, y), 1f); y += step }
                }
            }
            .windowInsetsPadding(WindowInsets.safeDrawing.union(LocalTitleBarInsets.current))
            .imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val wide = maxWidth >= WideLayoutMinWidth
        CompositionLocalProvider(LocalWideLayout provides wide) {
            Box(
                Modifier.widthIn(max = if (wide) MaxWideContentWidth else MaxContentWidth).fillMaxSize(),
                content = content,
            )
        }
    }
}

/**
 * Room for a window title bar the app draws under, such as the macOS traffic lights on desktop.
 * The background still fills it; only the content is pushed clear. Zero on phones.
 */
val LocalTitleBarInsets = staticCompositionLocalOf { WindowInsets(0) }

/** Screens at least this wide, such as tablets and desktop windows, lay out in two panes. */
val WideLayoutMinWidth = 760.dp

/** The widest a single-column screen gets, so lines and cards stay readable. */
val MaxContentWidth = 600.dp

/** The widest a two-pane screen gets. */
val MaxWideContentWidth = 1240.dp

/** Whether the current screen is wide enough for two panes. Set by [HabitaScreen]. */
val LocalWideLayout = staticCompositionLocalOf { false }

/**
 * Two blocks of a screen: side by side, each scrolling on its own, on wide screens; one after the
 * other in a single scroll on phones. [header] sits above both and scrolls with the first pane.
 * On phones the single scroll is [firstScroll]. A screen that should come back where it was left,
 * after opening something from it, passes in scroll states remembered outside its screen switch.
 */
@Composable
fun TwoPane(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = Space.screen, vertical = Space.inside),
    firstScroll: ScrollState = rememberScrollState(),
    secondScroll: ScrollState = rememberScrollState(),
    first: @Composable ColumnScope.() -> Unit,
    second: @Composable ColumnScope.() -> Unit,
) {
    if (LocalWideLayout.current) {
        Row(modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(PaneGap)) {
            Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(firstScroll).padding(contentPadding), content = first)
            Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(secondScroll).padding(contentPadding), content = second)
        }
    } else {
        Column(modifier.fillMaxSize().verticalScroll(firstScroll).padding(contentPadding)) {
            first()
            Spacer(Modifier.height(Space.section))
            second()
        }
    }
}

/** The gap between the two panes of a wide screen. */
val PaneGap = 16.dp

/**
 * A card: a tinted surface on the page. On dark it fades a little lighter at the top with a
 * hairline edge; a card the same colour as the page gets a soft shadow instead, so it still
 * stands out. Clickable when [onClick] is set, and then it sinks slightly while pressed.
 */
@Composable
fun HabitaCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = HabitaTheme.colors.card,
    borderColor: Color = Color.Transparent,
    contentPadding: PaddingValues = PaddingValues(Space.card),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = HabitaTheme.colors
    val shapes = HabitaTheme.shapes
    val shape = shapes.card
    val interaction = remember { MutableInteractionSource() }
    val plainCard = color == colors.card
    // On dark a full-strength outline and shadow would outshine what is on the card.
    val ink = if (colors.isDark) colors.controlEdge else colors.text
    Column(
        modifier
            .then(if (onClick != null) Modifier.pressScale(interaction, 0.985f) else Modifier)
            .then(
                when (shapes.edge) {
                    CardEdge.SOFT -> if (plainCard && !colors.isDark && color == colors.background) {
                        Modifier.shadow(10.dp, shape, ambientColor = CardShadow, spotColor = CardShadow)
                    } else {
                        Modifier
                    }
                    CardEdge.LIFTED -> Modifier.shadow(14.dp, shape, ambientColor = CardShadow, spotColor = CardShadow)
                    // A hard, printed shadow down and to the right.
                    CardEdge.INK -> Modifier.drawBehind {
                        val offset = 5.dp.toPx()
                        val outline = shape.createOutline(size, layoutDirection, this)
                        translate(offset, offset) { drawOutline(outline, ink) }
                    }
                    else -> Modifier
                },
            )
            .clip(shape)
            .background(
                if (color == colors.card && shapes.edge == CardEdge.SOFT) {
                    Brush.verticalGradient(listOf(colors.cardTop, color))
                } else {
                    SolidColor(color)
                },
            )
            .then(
                when {
                    borderColor != Color.Transparent -> Modifier.border(1.dp, borderColor, shape)
                    shapes.edge == CardEdge.INK -> Modifier.border(2.dp, ink, shape)
                    shapes.edge == CardEdge.LINE -> Modifier.border(1.5.dp, colors.border, shape)
                    shapes.edge == CardEdge.LEDGE -> Modifier.drawWithContent {
                        drawContent()
                        val ledge = 3.dp.toPx()
                        drawRect(colors.border, Offset(0f, size.height - ledge), Size(size.width, ledge))
                    }
                    plainCard && colors.isDark && shapes.edge == CardEdge.SOFT -> Modifier.border(1.dp, colors.border, shape)
                    else -> Modifier
                },
            )
            .then(if (onClick != null) Modifier.clickable(interaction, LocalIndication.current, role = Role.Button, onClick = onClick) else Modifier)
            .padding(contentPadding),
        content = content,
    )
}

/** A warm, faint shadow under light cards. */
private val CardShadow = Color(0xFF5A4A2A).copy(alpha = 0.10f)

/** A dashed, unclickable card for something not built yet. */
@Composable
fun DashedCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val border = HabitaTheme.colors.border
    val radius = HabitaTheme.shapes.cardRadius
    Column(
        modifier
            .drawBehind {
                drawRoundRect(
                    color = border,
                    cornerRadius = CornerRadius(radius.toPx()),
                    style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))),
                )
            }
            .padding(Space.card),
        content = content,
    )
}

/** The main action of a screen: a pill in the highlight colour, deep green. */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = HabitaTheme.colors
    ButtonBox(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.background(animateColorAsState(if (enabled) colors.highlight else colors.border, label = "primary").value, ControlShape),
    ) {
        HText(text, HabitaTheme.typography.button, color = if (enabled) colors.onHighlight else colors.muted)
    }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = HabitaTheme.colors.text,
) {
    val colors = HabitaTheme.colors
    ButtonBox(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.background(colors.card, ControlShape).border(1.dp, colors.controlEdge, ControlShape),
    ) {
        HText(text, HabitaTheme.typography.button, color = if (enabled) color else colors.muted.copy(alpha = 0.6f))
    }
}

@Composable
private fun ButtonBox(
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier
            .pressScale(interaction)
            .heightIn(min = 56.dp)
            .clip(ControlShape)
            .clickable(interaction, LocalIndication.current, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/** A small text action, such as "Finish" in a top bar. */
@Composable
fun TextAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = HabitaTheme.colors.accent) {
    Box(
        modifier
            .clip(ControlShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        HText(text, HabitaTheme.typography.label, color = color)
    }
}

/** "‹ Home" at the top left of a screen. */
@Composable
fun BackLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(ControlShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(top = 10.dp, bottom = 10.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HIcon(HabitaIcons.ChevronLeft, contentDescription = null, modifier = Modifier.size(20.dp), tint = HabitaTheme.colors.muted)
        Spacer(Modifier.width(4.dp))
        HText(text, HabitaTheme.typography.bodyStrong, color = HabitaTheme.colors.muted)
    }
}

/** A round icon button, such as the theme toggle. */
@Composable
fun IconCircleButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = HabitaTheme.colors
    Box(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(colors.card)
            .border(1.dp, colors.border, CircleShape)
            .clickable(role = Role.Button, onClickLabel = contentDescription, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        HIcon(icon, contentDescription, modifier = Modifier.size(22.dp))
    }
}


/** An icon in a small graphite circle, at the start of a list row. */
@Composable
fun IconBadge(icon: ImageVector, modifier: Modifier = Modifier, tint: Color = HabitaTheme.colors.text) {
    val colors = HabitaTheme.colors
    Box(
        modifier.size(44.dp).background(if (colors.isDark) colors.border else colors.background, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        HIcon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = tint)
    }
}

/** A small outlined tag, such as "Best" next to an exercise. */
@Composable
fun Pill(text: String, modifier: Modifier = Modifier, color: Color = HabitaTheme.colors.text) {
    Box(modifier.border(1.dp, HabitaTheme.colors.border, TagShape).padding(horizontal = 8.dp, vertical = 3.dp)) {
        HText(text, HabitaTheme.typography.caption, color = color)
    }
}

/** A 48 dp choice pill. [selected] chips are filled with the highlight colour. */
@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = HabitaTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val fill by animateColorAsState(if (selected) colors.highlight else colors.card, tween(Motion.SHORT), label = "chipFill")
    val edge by animateColorAsState(if (selected) colors.highlight else colors.controlEdge, tween(Motion.SHORT), label = "chipEdge")
    val ink by animateColorAsState(if (selected) colors.onHighlight else colors.text, tween(Motion.SHORT), label = "chipInk")
    Box(
        modifier
            .pressScale(interaction, 0.95f)
            .height(48.dp)
            .clip(ControlShape)
            .background(fill)
            .border(1.dp, edge, ControlShape)
            .clickable(interaction, LocalIndication.current, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        HText(text, HabitaTheme.typography.button, color = ink)
    }
}

/**
 * A labelled text field. The outline turns to the accent while it has focus. [fieldModifier]
 * applies to the field itself, for example to focus it.
 */
@Composable
fun LabeledField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    enabled: Boolean = true,
    fieldModifier: Modifier = Modifier,
) {
    val colors = HabitaTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Column(modifier) {
        HText(label, HabitaTheme.typography.label)
        Spacer(Modifier.height(8.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            textStyle = HabitaTheme.typography.body.copy(color = colors.text),
            cursorBrush = SolidColor(colors.accent),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            interactionSource = interaction,
            modifier = fieldModifier
                .fillMaxWidth()
                .height(56.dp)
                .background(colors.card, HabitaTheme.shapes.field)
                .border(if (focused) 1.5.dp else 1.dp, if (focused) colors.accent else colors.controlEdge, HabitaTheme.shapes.field),
            decorationBox = { inner ->
                Box(Modifier.padding(horizontal = 18.dp), contentAlignment = Alignment.CenterStart) { inner() }
            },
        )
    }
}

/**
 * A number with − and + buttons either side. The number can also be typed: only digits, plus one
 * decimal point when the keyboard is [KeyboardType.Decimal]. [unit] is shown after the number,
 * such as "kg". The keyboard's done key closes it.
 */
@Composable
fun Stepper(
    value: String,
    onValueChange: (String) -> Unit,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier,
    unit: String? = null,
    placeholder: String = "",
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    contentDescription: String,
) {
    val colors = HabitaTheme.colors
    val focusManager = LocalFocusManager.current
    val decimal = keyboardOptions.keyboardType == KeyboardType.Decimal
    // Selects the whole number when the field gains focus, so typing replaces it.
    var field by remember { mutableStateOf(TextFieldValue(value)) }
    val shown = if (field.text == value) field else TextFieldValue(value, TextRange(value.length)).also { field = it }
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    LaunchedEffect(focused) {
        if (focused) {
            delay(80)
            field = field.copy(selection = TextRange(0, field.text.length))
        }
    }
    Row(
        modifier
            .fillMaxWidth()
            .height(64.dp)
            .background(colors.card, ControlShape)
            .border(1.dp, colors.border, ControlShape)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepperButton(HabitaIcons.Minus, "Less $contentDescription") {
            focusManager.clearFocus()
            onMinus()
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Box(contentAlignment = Alignment.Center) {
                if (value.isEmpty()) {
                    HText(placeholder, HabitaTheme.typography.number, color = colors.muted.copy(alpha = 0.6f))
                }
                BasicTextField(
                    value = shown,
                    onValueChange = { typed ->
                        val clean = cleanNumber(typed.text, decimal) ?: return@BasicTextField
                        field = if (clean == typed.text) typed else TextFieldValue(clean, TextRange(clean.length))
                        if (clean != value) onValueChange(clean)
                    },
                    interactionSource = interaction,
                    singleLine = true,
                    textStyle = HabitaTheme.typography.number.copy(color = colors.text, textAlign = TextAlign.Center),
                    cursorBrush = SolidColor(colors.accent),
                    keyboardOptions = keyboardOptions.copy(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    modifier = Modifier.width(110.dp),
                )
            }
            if (unit != null) {
                HText(unit, HabitaTheme.typography.bodyStrong, color = colors.muted)
            }
        }
        StepperButton(HabitaIcons.Plus, "More $contentDescription") {
            focusManager.clearFocus()
            onPlus()
        }
    }
}

/**
 * [typed] with anything but digits (and one decimal point, as "." or ",") taken out, or `null` to
 * reject it when it is too long to be a real weight or count.
 */
private fun cleanNumber(typed: String, decimal: Boolean): String? {
    var seenPoint = false
    val clean = buildString {
        typed.forEach { char ->
            when {
                char.isDigit() -> append(char)
                decimal && (char == '.' || char == ',') && !seenPoint -> {
                    seenPoint = true
                    append('.')
                }
            }
        }
    }
    return clean.takeIf { it.length <= 6 }
}

@Composable
private fun StepperButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(HabitaTheme.colors.border.copy(alpha = 0.6f))
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        HIcon(icon, label)
    }
}

/** A thin progress bar; [progress] runs from 0 to 1 and glides to each new value. */
@Composable
fun ProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 4.dp,
    color: Color = HabitaTheme.colors.accent,
    track: Color = HabitaTheme.colors.border,
) {
    val shown = remember { Animatable(0f) }
    LaunchedEffect(progress) { shown.animateTo(progress.coerceIn(0f, 1f), tween(Motion.LONG, easing = Motion.Ease)) }
    Canvas(modifier.fillMaxWidth().height(height)) {
        val y = size.height / 2
        // The round ends stick out by half the height, so the line starts and stops that much inside.
        val start = size.height / 2
        val length = size.width - size.height
        drawLine(track, Offset(start, y), Offset(start + length, y), size.height, StrokeCap.Round)
        if (shown.value > 0f) drawLine(color, Offset(start, y), Offset(start + length * shown.value, y), size.height, StrokeCap.Round)
    }
}

/** A muted label on the left and its value on the right. */
@Composable
fun InfoRow(label: String, value: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
        HText(label, HabitaTheme.typography.body, color = HabitaTheme.colors.muted)
        Spacer(Modifier.width(16.dp))
        HText(value, HabitaTheme.typography.bodyStrong, textAlign = TextAlign.End)
    }
}

/** Spacing between stacked items. */
@Composable
fun RowScope.Gap(width: Dp) = Spacer(Modifier.width(width))

@Composable
fun ColumnScope.Gap(height: Dp) = Spacer(Modifier.height(height))

/** The row at the top of a screen: a back link and optional actions on the right. */
@Composable
fun TopBar(
    backText: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (backText != null) BackLink(backText, onBack)
        Spacer(Modifier.weight(1f))
        trailing()
    }
}

/** A small label above a section or a big value, in spaced capitals. */
@Composable
fun Overline(text: String, modifier: Modifier = Modifier, color: Color = HabitaTheme.colors.muted) {
    HText(text.uppercase(), HabitaTheme.typography.overline, modifier = modifier, color = color)
}

/** A compact number with its label in a small card, for rows of stats. */
@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier, detail: String? = null) {
    val colors = HabitaTheme.colors
    HabitaCard(modifier, contentPadding = PaddingValues(16.dp)) {
        HText(value, HabitaTheme.typography.stat, maxLines = 1)
        Spacer(Modifier.height(Space.tiny))
        HText(label, HabitaTheme.typography.caption, color = colors.muted, maxLines = 1)
        if (detail != null) {
            Spacer(Modifier.height(Space.tiny))
            HText(detail, HabitaTheme.typography.caption, color = colors.accent, maxLines = 1)
        }
    }
}

/** A thin divider in the border color. */
@Composable
fun Divider(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(HabitaTheme.colors.border))
}

/** A square checkbox, filled with a tick once done. */
@Composable
fun CheckBox(done: Boolean) {
    val colors = HabitaTheme.colors
    val shape = RoundedCornerShape(6.dp)
    Box(
        Modifier
            .size(24.dp)
            .clip(shape)
            .then(if (done) Modifier.background(colors.accent) else Modifier.border(1.5.dp, colors.muted, shape)),
        contentAlignment = Alignment.Center,
    ) {
        if (done) HIcon(HabitaIcons.Check, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.onAccent)
    }
}