package dev.habita.app.compose

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.habita.app.core.theme.Accent
import dev.habita.app.core.theme.HabitaTheme
import dev.habita.app.core.theme.Space
import dev.habita.app.core.ui.Chip
import dev.habita.app.core.ui.Gap
import dev.habita.app.core.ui.HIcon
import dev.habita.app.core.ui.HText
import dev.habita.app.core.ui.HabitaCard
import dev.habita.app.core.ui.HabitaIcons
import dev.habita.app.core.ui.Motion
import dev.habita.app.core.ui.Overline
import dev.habita.app.core.ui.PrimaryButton
import dev.habita.app.core.ui.Scrim

/**
 * The theme: light or dark, an accent colour or a whole style, and Pip the mascot on or off. Each
 * tap applies at once, so the screen behind shows the result; the choice is saved and synced to
 * every device.
 */
@Composable
internal fun BoxScope.ThemeSheet(
    visible: Boolean,
    darkTheme: Boolean,
    accent: Accent,
    styleColour: Int,
    mascot: Boolean,
    onDarkTheme: (Boolean) -> Unit,
    onAccent: (Accent) -> Unit,
    onStyleColour: (Int) -> Unit,
    onMascot: (Boolean) -> Unit,
    onClose: () -> Unit,
) {
    val colors = HabitaTheme.colors
    val type = HabitaTheme.typography
    Scrim(visible, onDismiss = onClose)
    AnimatedVisibility(
        visible,
        modifier = Modifier.align(Alignment.BottomCenter),
        enter = slideInVertically(tween(Motion.MEDIUM, easing = Motion.Ease)) { it } + fadeIn(),
        exit = slideOutVertically(tween(Motion.SHORT)) { it } + fadeOut(),
    ) {
        // Low enough to leave the top of home in view, where each choice shows, with Done always in reach.
        HabitaCard(Modifier.fillMaxWidth().fillMaxHeight(0.7f).padding(Space.item)) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            HText("Theme", type.title)
            Gap(2.dp)
            HText("Saved to your account, so every device matches.", type.caption, color = colors.muted)
            Gap(Space.card)
            Overline("Mode")
            Gap(Space.inside)
            Row(horizontalArrangement = Arrangement.spacedBy(Space.inside)) {
                Chip("Light", selected = !darkTheme, onClick = { onDarkTheme(false) }, modifier = Modifier.weight(1f))
                Chip("Dark", selected = darkTheme, onClick = { onDarkTheme(true) }, modifier = Modifier.weight(1f))
            }
            if (accent.alwaysDark) {
                Gap(Space.inside)
                HText("${accent.label} is dark in both modes.", type.caption, color = colors.muted)
            }
            Gap(Space.card)
            Overline("Colour")
            Gap(Space.item)
            SwatchRows(Accent.entries.filterNot { it.isStyle }, perRow = 3, accent, darkTheme, onAccent)
            Gap(Space.card)
            Overline("Style")
            Gap(2.dp)
            HText("A whole look, page colour included.", type.caption, color = colors.muted)
            Gap(Space.item)
            SwatchRows(Accent.entries.filter { it.isStyle }, perRow = 5, accent, darkTheme, onAccent)
            if (accent.isStyle) {
                Gap(Space.card)
                Overline("Style colour")
                Gap(Space.item)
                StyleColours(accent, styleColour, darkTheme, onStyleColour)
            }
            Gap(Space.card)
            Overline("Mascot")
            Gap(2.dp)
            HText("Pip, a little buddy who turns up around the app, dressed for each part.", type.caption, color = colors.muted)
            Gap(Space.inside)
            Row(horizontalArrangement = Arrangement.spacedBy(Space.inside)) {
                Chip("Off", selected = !mascot, onClick = { onMascot(false) }, modifier = Modifier.weight(1f))
                Chip("On", selected = mascot, onClick = { onMascot(true) }, modifier = Modifier.weight(1f))
            }
            }
            Gap(Space.item)
            PrimaryButton("Done", onClose, Modifier.fillMaxWidth())
        }
    }
}

/** The colours the chosen style comes in, the original first. */
@Composable
private fun StyleColours(accent: Accent, chosen: Int, darkTheme: Boolean, onChoose: (Int) -> Unit) {
    val colors = HabitaTheme.colors
    val type = HabitaTheme.typography
    Row(Modifier.fillMaxWidth()) {
        accent.colourNames.forEachIndexed { index, name ->
            val selected = index == chosen
            val dot = accent.colourSwatch(darkTheme, index)
            Column(
                Modifier
                    .weight(1f)
                    .clickable(role = Role.RadioButton) { onChoose(index) }
                    .semantics {
                        contentDescription = name
                        this.selected = selected
                    }
                    .padding(vertical = Space.tiny),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .size(44.dp)
                        .border(2.dp, if (selected) colors.text else Color.Transparent, CircleShape)
                        .padding(5.dp)
                        .background(dot, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) HIcon(HabitaIcons.Check, contentDescription = null, modifier = Modifier.size(18.dp), tint = accent.palette(darkTheme, index).let { if (dot == it.highlight && accent.colourSwatch(darkTheme, index) == it.highlight) it.onHighlight else it.onAccent })
                }
                Gap(6.dp)
                HText(name, type.caption, color = if (selected) colors.text else colors.muted, textAlign = TextAlign.Center)
            }
        }
    }
}

/** [options] laid out [perRow] to a row. */
@Composable
private fun ColumnScope.SwatchRows(options: List<Accent>, perRow: Int, accent: Accent, darkTheme: Boolean, onAccent: (Accent) -> Unit) {
    options.chunked(perRow).forEachIndexed { row, accents ->
        if (row > 0) Gap(Space.item)
        Row(Modifier.fillMaxWidth()) {
            accents.forEach { option ->
                Swatch(option, selected = option == accent, darkTheme = darkTheme, modifier = Modifier.weight(1f)) { onAccent(option) }
            }
        }
    }
}

/**
 * A colour dot with its name; the chosen one is ringed and checked. A style's dot is its page
 * colour with its main button colour in the middle.
 */
@Composable
private fun Swatch(accent: Accent, selected: Boolean, darkTheme: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = HabitaTheme.colors
    val type = HabitaTheme.typography
    val scale by animateFloatAsState(if (selected) 1f else 0.86f, tween(Motion.SHORT), label = "swatch")
    val look = accent.palette(darkTheme)
    val color = if (accent.isStyle) look.background else accent.swatch(darkTheme)
    val ring = if (accent.isStyle) colors.text else color
    Column(
        modifier
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics {
                contentDescription = accent.label
                this.selected = selected
            }
            .padding(vertical = Space.tiny),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(52.dp)
                .border(2.dp, if (selected) ring else Color.Transparent, CircleShape)
                .padding(5.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .background(color, CircleShape)
                    .border(1.dp, if (accent.isStyle) look.border else colors.muted.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    accent.isStyle && selected -> HIcon(HabitaIcons.Check, contentDescription = null, modifier = Modifier.size(20.dp), tint = look.text)
                    accent.isStyle -> Box(Modifier.size(14.dp).background(look.highlight, CircleShape))
                    selected -> HIcon(
                        HabitaIcons.Check,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = if (darkTheme) colors.background else Color.White,
                    )
                }
            }
        }
        Gap(6.dp)
        HText(accent.label, type.caption, color = if (selected) colors.text else colors.muted, textAlign = TextAlign.Center)
    }
}