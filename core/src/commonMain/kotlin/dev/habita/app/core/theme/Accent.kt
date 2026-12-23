package dev.habita.app.core.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * The theme colour. Each one is a whole palette, not just a button colour: cards, borders and text
 * take a quiet tint of its hue, and so does the dark page. The light page stays plain white. The
 * tones are deep and muted on purpose; bright, flat colours look cheap. [id] is what gets saved
 * and synced, so never rename one.
 *
 * A style ([isStyle]) is a whole look with its own page colour, drawn by hand instead of built
 * from a hue. Where a style has no palette of its own for light or dark, that one is built from
 * its colour like any other.
 */
enum class Accent(
    val id: String,
    val label: String,
    /** The colour of main actions on a light page. */
    private val light: Color,
    /** The same hue, lifted to read on a dark page. */
    private val dark: Color,
    private val style: Style? = null,
) {
    FOREST("forest", "Forest", Color(0xFF2E5E4A), Color(0xFF8CC7A7)),
    OCEAN("ocean", "Navy", Color(0xFF23466E), Color(0xFF93B6E2)),
    TEAL("teal", "Deep teal", Color(0xFF1D5C60), Color(0xFF80C3C1)),
    PLUM("plum", "Aubergine", Color(0xFF5B3960), Color(0xFFCBA7D3)),
    TERRACOTTA("terracotta", "Clay", Color(0xFF94472F), Color(0xFFE2A68C)),
    GRAPHITE("graphite", "Graphite", Color(0xFF2A2C30), Color(0xFFD8D9DC)),

    /** Warm grey hardware with one signal-yellow key. */
    DIAL(
        "style-dial", "Dial", Color(0xFF1C1C1A), Color(0xFFF2B705),
        Style(
            light = look(
                isDark = false, background = 0xFFD6D5D0, card = 0xFFECEBE7, border = 0xFFC9C8C2,
                text = 0xFF1C1C1A, muted = 0xFF55544F, accent = 0xFF1C1C1A, onAccent = 0xFFFFFFFF,
                highlight = 0xFFF2B705, onHighlight = 0xFF1C1C1A,
            ),
            key = Key.HIGHLIGHT, name = "Signal yellow",
            variants = listOf(v("Orange", 0xFFE8590C, 0xFFFF8A4C), v("Sky", 0xFF2F80ED, 0xFF6FB1FF), v("Mint", 0xFF2FA37A, 0xFF5ED4A8)),
        ),
    ),

    /** Planner paper in blue-black ink, with a red pen for what's done. */
    PAPER(
        "style-paper", "Paper", Color(0xFF1F2A5C), Color(0xFFA9B6E8),
        Style(
            light = look(
                isDark = false, background = 0xFFFBFCFF, card = 0xFFEEF2FA, border = 0xFFD5DCEC,
                text = 0xFF1F2A5C, muted = 0xFF5C6688, accent = 0xFFC8102E, onAccent = 0xFFFFFFFF,
                highlight = 0xFF1F2A5C, onHighlight = 0xFFFFFFFF,
            ),
            key = Key.ACCENT, name = "Red pen",
            variants = listOf(v("Green pen", 0xFF1B7F4B, 0xFF6FD3A0), v("Blue pen", 0xFF1D5FBF, 0xFF8FB8F5), v("Orange pen", 0xFFC2410C, 0xFFF59E6B)),
        ),
    ),

    /** Plain white, near-black type and a block of forest green. */
    POSTER(
        "style-poster", "Poster", Color(0xFF2E5E4A), Color(0xFF8CC7A7),
        Style(
            light = look(
                isDark = false, background = 0xFFFFFFFF, card = 0xFFF1F4F2, border = 0xFFDCE3DF,
                text = 0xFF141A17, muted = 0xFF55605A, accent = 0xFF2E5E4A, onAccent = 0xFFFFFFFF,
                highlight = 0xFF141A17, onHighlight = 0xFFFFFFFF,
            ),
            key = Key.ACCENT, name = "Forest",
            variants = listOf(v("Blue", 0xFF1F5FBF, 0xFF8FB8F5), v("Red", 0xFFB3261E, 0xFFF2958F), v("Violet", 0xFF6B3FA0, 0xFFC9A8F0)),
        ),
    ),

    /** Slate and chalk, with plate yellow. Dark in both modes. */
    CHALK(
        "style-chalk", "Chalk", Color(0xFF2B3033), Color(0xFFD9B44A),
        Style.both(
            look(
                isDark = true, background = 0xFF2B3033, backgroundTop = 0xFF31373A, card = 0xFF353B3E,
                border = 0xFF4A5154, text = 0xFFEDEBE4, muted = 0xFFA9ADA9, accent = 0xFFD9B44A,
                onAccent = 0xFF2B3033, highlight = 0xFFEDEBE4, onHighlight = 0xFF2B3033,
            ),
            key = Key.ACCENT, name = "Plate yellow",
            variants = listOf(v("Mint", 0xFF7FCFB0, 0xFF7FCFB0), v("Sky", 0xFF8FB8F5, 0xFF8FB8F5), v("Coral", 0xFFF2907A, 0xFFF2907A)),
        ),
    ),

    /** Soft aubergine surfaces, one tone deeper for each level. */
    TONAL(
        "style-tonal", "Tonal", Color(0xFF5B3960), Color(0xFFCBA7D3),
        Style(
            light = look(
                isDark = false, background = 0xFFF8F2F8, card = 0xFFEBDDEE, border = 0xFFDDCBE1,
                text = 0xFF2A1A2D, muted = 0xFF65506A, accent = 0xFF5B3960, onAccent = 0xFFFFFFFF,
                highlight = 0xFF5B3960, onHighlight = 0xFFFFFFFF,
            ),
            key = Key.BOTH, name = "Aubergine",
            variants = listOf(v("Teal", 0xFF1D5C60, 0xFF80C3C1), v("Rose", 0xFFA3365A, 0xFFF0A0B8), v("Indigo", 0xFF3F4A9E, 0xFFABB3F0)),
        ),
    ),

    /** White slips on a cool grey counter, in receipt ink. */
    RECEIPT(
        "style-receipt", "Receipt", Color(0xFF3E5A6B), Color(0xFFA9C0CE),
        Style(
            light = look(
                isDark = false, background = 0xFFE4E8EB, card = 0xFFFFFFFF, border = 0xFFC5CCD1,
                text = 0xFF22262A, muted = 0xFF5D656C, accent = 0xFF3E5A6B, onAccent = 0xFFFFFFFF,
                highlight = 0xFF22262A, onHighlight = 0xFFFFFFFF,
            ),
            key = Key.ACCENT, name = "Slate blue",
            variants = listOf(v("Green", 0xFF2E6B4A, 0xFF9ACFB0), v("Red", 0xFFA33A3A, 0xFFEBA0A0), v("Ochre", 0xFF8A5A12, 0xFFE0B870)),
        ),
    ),

    /** Pale water and deep teal. */
    RIVER(
        "style-river", "River", Color(0xFF1D5C60), Color(0xFF80C3C1),
        Style(
            light = look(
                isDark = false, background = 0xFFF2F7F7, card = 0xFFE3EEEE, border = 0xFFC9DCDC,
                text = 0xFF102A2C, muted = 0xFF44605F, accent = 0xFF1D5C60, onAccent = 0xFFFFFFFF,
                highlight = 0xFF1D5C60, onHighlight = 0xFFFFFFFF,
            ),
            key = Key.BOTH, name = "Deep teal",
            variants = listOf(v("Forest", 0xFF2E5E4A, 0xFF8CC7A7), v("Navy", 0xFF23466E, 0xFF93B6E2), v("Clay", 0xFF94472F, 0xFFE2A68C)),
        ),
    ),

    /** A deep navy page with white actions. Navy in both modes. */
    FOCUS(
        "style-focus", "Focus", Color(0xFF23466E), Color(0xFFB5C9E4),
        Style.both(
            look(
                isDark = true, background = 0xFF1E3D60, backgroundTop = 0xFF23466E, card = 0xFF2A4D75,
                border = 0xFF3D6189, text = 0xFFFFFFFF, muted = 0xFFC3D3E8, accent = 0xFFB5C9E4,
                onAccent = 0xFF132A45, highlight = 0xFFFFFFFF, onHighlight = 0xFF132A45,
            ),
            key = Key.ACCENT, name = "Sky blue",
            variants = listOf(v("Mint", 0xFFA9DFC4, 0xFFA9DFC4), v("Sand", 0xFFE8D3A0, 0xFFE8D3A0), v("Rose", 0xFFF0B3C0, 0xFFF0B3C0)),
        ),
    ),

    /** Night sky indigo with a moonlit gold. Dark in both modes. */
    NIGHT(
        "style-night", "Night", Color(0xFF151A33), Color(0xFFE6C07B),
        Style.both(
            look(
                isDark = true, background = 0xFF151A33, backgroundTop = 0xFF24305A, card = 0xFF1D2546,
                border = 0xFF2E3966, text = 0xFFE9E6DC, muted = 0xFFA7AECB, accent = 0xFFE6C07B,
                onAccent = 0xFF151A33, highlight = 0xFFE9E6DC, onHighlight = 0xFF151A33,
            ),
            key = Key.ACCENT, name = "Moon gold",
            variants = listOf(v("Silver", 0xFFC9D3F0, 0xFFC9D3F0), v("Rose", 0xFFF0A8B8, 0xFFF0A8B8), v("Mint", 0xFF9FDDC0, 0xFF9FDDC0)),
        ),
    ),

    /** A sunny yellow card with stamp-red ink. */
    STAMPS(
        "style-stamps", "Stamps", Color(0xFFB2263A), Color(0xFFF2DE4B),
        Style(
            light = look(
                isDark = false, background = 0xFFF6E58A, card = 0xFFFFFDF2, border = 0xFFDAD3B2,
                text = 0xFF1E1C14, muted = 0xFF5A5434, accent = 0xFFB2263A, onAccent = 0xFFFFFFFF,
                highlight = 0xFFB2263A, onHighlight = 0xFFFFFFFF,
            ),
            key = Key.BOTH, name = "Stamp red",
            variants = listOf(v("Navy", 0xFF23466E, 0xFF93B6E2), v("Green", 0xFF1F6B45, 0xFF8CC7A7), v("Violet", 0xFF5B2F8F, 0xFFCBA7D3)),
        ),
    ),
    ;

    /** True for a whole look with its own page colour; false for a plain theme colour. */
    val isStyle: Boolean get() = style != null

    /** Whether this style is dark by nature, so light and dark mode look the same. */
    val alwaysDark: Boolean get() = style?.light?.isDark == true

    /** The fonts: a style's own pair, else the plain Unbounded and Manrope. */
    val fonts: FontSet
        get() = when (this) {
            DIAL -> FontSet.ARCHIVO
            PAPER -> FontSet.ZEN_KAKU
            POSTER -> FontSet.INTER_TIGHT
            CHALK -> FontSet.BARLOW
            TONAL -> FontSet.FIGTREE
            RECEIPT -> FontSet.PLEX_MONO
            RIVER -> FontSet.MANROPE
            FOCUS -> FontSet.BRICOLAGE
            NIGHT -> FontSet.SORA
            STAMPS -> FontSet.GABARITO
            else -> FontSet.HABITA
        }

    /** Corners, card edges and the page behind: a style's own, else the plain look's. */
    val shapes: HabitaShapes
        get() = when (this) {
            DIAL -> DialShapes
            PAPER -> PaperShapes
            POSTER -> PosterShapes
            CHALK -> ChalkShapes
            TONAL -> TonalShapes
            RECEIPT -> ReceiptShapes
            RIVER -> RiverShapes
            FOCUS -> FocusShapes
            NIGHT -> NightShapes
            STAMPS -> StampShapes
            else -> PlainShapes
        }

    /** The swatch shown in the picker. */
    fun swatch(dark: Boolean): Color = if (dark) this.dark else light

    /**
     * The names of the colours a style comes in, the original first. Empty for a plain colour. A
     * colour is saved as its place in this list, so new ones go on the end and none move.
     */
    val colourNames: List<String>
        get() = style?.let { listOf(it.name) + it.variants.map { variant -> variant.label } }.orEmpty()

    /** The dot shown for colour [choice] of a style: the colour it puts on buttons and marks. */
    fun colourSwatch(dark: Boolean, choice: Int): Color {
        val palette = palette(dark, choice)
        val handMade = (if (dark) style?.dark else style?.light) != null
        return if (handMade && style?.key == Key.HIGHLIGHT) palette.highlight else palette.accent
    }

    /**
     * The whole palette for a light or dark page: a style's own, else built from this colour's hue.
     * [choice] is which of the style's [colourNames] to use; 0, or one that doesn't exist, is the
     * original.
     */
    fun palette(dark: Boolean, choice: Int = 0): HabitaColors {
        val base = basePalette(dark)
        val own = style ?: return base
        val variant = own.variants.getOrNull(choice - 1) ?: return base
        val handMade = (if (dark) own.dark else own.light) != null
        val colour = if (base.isDark) variant.dark else variant.light
        return base.recoloured(colour, if (handMade) own.key else Key.BOTH)
    }

    private fun basePalette(dark: Boolean): HabitaColors {
        (if (dark) style?.dark else style?.light)?.let { return it }
        val (hue, saturation) = hueAndSaturation(light)
        // How much of the hue goes into the neutrals: enough to feel tinted, never coloured.
        fun tone(chroma: Float, lightness: Float) = Color.hsl(hue, (saturation * chroma).coerceIn(0f, 1f), lightness)
        return if (!dark) {
            val accent = light
            val tint = tone(0.45f, 0.91f)
            HabitaColors(
                isDark = false,
                // The page stays plain white in every colour; the colour lives in everything on it.
                background = Color.White,
                backgroundTop = Color.White,
                card = tone(0.26f, 0.935f),
                cardTop = tone(0.26f, 0.935f),
                border = tone(0.20f, 0.865f),
                text = tone(0.40f, 0.12f),
                muted = tone(0.14f, 0.42f),
                accent = accent,
                accentTint = tint,
                onAccent = Color.White,
                highlight = accent,
                onHighlight = Color.White,
                inverseCard = tone(0.40f, 0.15f),
                onInverseCard = Color.White,
                error = Color(0xFFB42318),
                effortEasy = lerp(tint, accent, 0.3f),
                effortMedium = lerp(tint, accent, 0.65f),
                effortHard = accent,
            )
        } else {
            val accent = this.dark
            val background = tone(0.30f, 0.065f)
            val tint = tone(0.35f, 0.17f)
            HabitaColors(
                isDark = true,
                background = background,
                backgroundTop = tone(0.32f, 0.095f),
                card = tone(0.26f, 0.11f),
                cardTop = tone(0.26f, 0.135f),
                border = tone(0.20f, 0.19f),
                text = tone(0.16f, 0.92f),
                muted = tone(0.10f, 0.62f),
                accent = accent,
                accentTint = tint,
                onAccent = background,
                highlight = accent,
                onHighlight = background,
                inverseCard = tone(0.16f, 0.92f),
                onInverseCard = background,
                error = Color(0xFFF97066),
                effortEasy = lerp(tint, accent, 0.3f),
                effortMedium = lerp(tint, accent, 0.65f),
                effortHard = accent,
            )
        }
    }

    companion object {
        val Default = FOREST

        /** The accent saved as [id], or the default for an unknown or missing one. */
        fun fromId(id: String?): Accent = entries.firstOrNull { it.id == id } ?: Default
    }
}

private val PlainShapes = HabitaShapes()
private val DialShapes = HabitaShapes(cardRadius = 28.dp, controlRadius = 20.dp, edge = CardEdge.LEDGE)
private val PaperShapes = HabitaShapes(cardRadius = 4.dp, controlRadius = 4.dp, edge = CardEdge.LINE, page = PageDecor.GRID)
private val PosterShapes = HabitaShapes(cardRadius = 0.dp, edge = CardEdge.FLAT)
private val ChalkShapes = HabitaShapes(cardRadius = 16.dp, controlRadius = 14.dp, edge = CardEdge.LINE)
private val TonalShapes = HabitaShapes(cardRadius = 28.dp, edge = CardEdge.FLAT)
private val ReceiptShapes = HabitaShapes(cardRadius = 0.dp, controlRadius = 0.dp, edge = CardEdge.LIFTED)
private val RiverShapes = HabitaShapes(cardRadius = 18.dp, edge = CardEdge.FLAT)
private val FocusShapes = HabitaShapes(cardRadius = 30.dp, edge = CardEdge.FLAT)
private val NightShapes = HabitaShapes(cardRadius = 24.dp, edge = CardEdge.LINE, page = PageDecor.GLOW)
private val StampShapes = HabitaShapes(cardRadius = 22.dp, edge = CardEdge.INK)

/** What a style's colour changes: the main action colour, the highlight, or both. */
private enum class Key { ACCENT, HIGHLIGHT, BOTH }

/** Another colour for a style, for a light page and for a dark one. */
private class Variant(val label: String, val light: Color, val dark: Color)

private fun v(label: String, light: Long, dark: Long) = Variant(label, Color(light), Color(dark))

/**
 * A style's own palettes; a missing one is built from the style's colour. [name] is the original
 * colour, and [variants] are the others a style offers, which recolour [key] and nothing else.
 */
private class Style(
    val light: HabitaColors? = null,
    val dark: HabitaColors? = null,
    val key: Key = Key.BOTH,
    val name: String = "",
    val variants: List<Variant> = emptyList(),
) {
    companion object {
        /** The same palette in light and dark mode, for a style that is dark by nature. */
        fun both(palette: HabitaColors, key: Key = Key.BOTH, name: String = "", variants: List<Variant> = emptyList()) =
            Style(palette, palette, key, name, variants)
    }
}

/** This palette with [colour] as its main colour; the page, text and cards stay as they are. */
private fun HabitaColors.recoloured(colour: Color, key: Key): HabitaColors {
    val on = if (contrast(Color.White, colour) >= contrast(Color(0xFF141414), colour)) Color.White else Color(0xFF141414)
    val tint = lerp(card, colour, 0.18f)
    val action = key != Key.HIGHLIGHT
    return copy(
        accent = if (action) colour else accent,
        onAccent = if (action) on else onAccent,
        accentTint = if (action) tint else accentTint,
        highlight = if (key != Key.ACCENT) colour else highlight,
        onHighlight = if (key != Key.ACCENT) on else onHighlight,
        effortEasy = if (action) lerp(tint, colour, 0.3f) else effortEasy,
        effortMedium = if (action) lerp(tint, colour, 0.65f) else effortMedium,
        effortHard = if (action) colour else effortHard,
    )
}

private fun contrast(a: Color, b: Color): Float {
    val la = a.luminance() + 0.05f
    val lb = b.luminance() + 0.05f
    return max(la, lb) / min(la, lb)
}

/** A hand-made palette. The tint and effort ramp come from [card] and [accent]. */
private fun look(
    isDark: Boolean,
    background: Long,
    card: Long,
    border: Long,
    text: Long,
    muted: Long,
    accent: Long,
    onAccent: Long,
    highlight: Long,
    onHighlight: Long,
    backgroundTop: Long = background,
): HabitaColors {
    val accentColor = Color(accent)
    val tint = lerp(Color(card), accentColor, 0.18f)
    return HabitaColors(
        isDark = isDark,
        background = Color(background),
        backgroundTop = Color(backgroundTop),
        card = Color(card),
        cardTop = Color(card),
        border = Color(border),
        text = Color(text),
        muted = Color(muted),
        accent = accentColor,
        accentTint = tint,
        onAccent = Color(onAccent),
        highlight = Color(highlight),
        onHighlight = Color(onHighlight),
        inverseCard = Color(text),
        onInverseCard = Color(background),
        error = if (isDark) Color(0xFFF97066) else Color(0xFFB42318),
        effortEasy = lerp(tint, accentColor, 0.3f),
        effortMedium = lerp(tint, accentColor, 0.65f),
        effortHard = accentColor,
    )
}

/** The hue (0 to 360) and HSL saturation (0 to 1) of [color]. */
private fun hueAndSaturation(color: Color): Pair<Float, Float> {
    val r = color.red
    val g = color.green
    val b = color.blue
    val high = max(r, max(g, b))
    val low = min(r, min(g, b))
    val delta = high - low
    if (delta == 0f) return 0f to 0f
    val lightness = (high + low) / 2
    val saturation = delta / (1 - abs(2 * lightness - 1))
    val hue = when (high) {
        r -> 60 * (((g - b) / delta) % 6)
        g -> 60 * ((b - r) / delta + 2)
        else -> 60 * ((r - g) / delta + 4)
    }
    return (if (hue < 0) hue + 360 else hue) to saturation.coerceIn(0f, 1f)
}