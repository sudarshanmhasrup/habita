package dev.habita.app.core.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** How a card sits on the page. */
enum class CardEdge {
    /** A hairline on dark, a faint shadow when the card matches the page. The plain look. */
    SOFT,

    /** A darker strip along the bottom, like a hardware key. */
    LEDGE,

    /** A thin line all round in the border colour, no shadow. */
    LINE,

    /** A thick ink outline and a hard shadow offset down and right, like a printed card. */
    INK,

    /** Nothing: the card's colour alone sets it apart. */
    FLAT,

    /** A soft drop shadow, like paper lying on a counter. */
    LIFTED,
}

/** What the page shows behind everything. */
enum class PageDecor {
    /** The page colour, fading from its top colour. */
    PLAIN,

    /** Faint graph-paper lines. */
    GRID,

    /** A soft round glow from the top, like light in the night sky. */
    GLOW,
}

/**
 * The shape of a look: how round cards and buttons are, how a card meets the page, and what the
 * page shows behind them. [control] null means pill-round buttons.
 */
@Immutable
data class HabitaShapes(
    val cardRadius: Dp = 24.dp,
    val controlRadius: Dp? = null,
    val edge: CardEdge = CardEdge.SOFT,
    val page: PageDecor = PageDecor.PLAIN,
) {
    val card: Shape = RoundedCornerShape(cardRadius)
    val control: Shape = controlRadius?.let { RoundedCornerShape(it) } ?: RoundedCornerShape(percent = 50)

    /** The corner of a text field: a little rounder than a card would make it, never a pill. */
    val field: Shape = RoundedCornerShape(minOf(cardRadius, 16.dp))
}