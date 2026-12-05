package dev.habita.app.core.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.habita.app.core.resources.Res
import dev.habita.app.core.resources.archivo_400
import dev.habita.app.core.resources.archivo_600
import dev.habita.app.core.resources.archivo_800
import dev.habita.app.core.resources.barlow_400
import dev.habita.app.core.resources.barlow_500
import dev.habita.app.core.resources.barlow_600
import dev.habita.app.core.resources.barlowcondensed_600
import dev.habita.app.core.resources.barlowcondensed_800
import dev.habita.app.core.resources.bricolage_400
import dev.habita.app.core.resources.bricolage_600
import dev.habita.app.core.resources.bricolage_800
import dev.habita.app.core.resources.caveat_700
import dev.habita.app.core.resources.figtree_400
import dev.habita.app.core.resources.figtree_600
import dev.habita.app.core.resources.figtree_800
import dev.habita.app.core.resources.gabarito_400
import dev.habita.app.core.resources.gabarito_600
import dev.habita.app.core.resources.gabarito_800
import dev.habita.app.core.resources.intertight_400
import dev.habita.app.core.resources.intertight_500
import dev.habita.app.core.resources.intertight_800
import dev.habita.app.core.resources.intertight_900
import dev.habita.app.core.resources.manrope_800
import dev.habita.app.core.resources.manrope_bold
import dev.habita.app.core.resources.manrope_medium
import dev.habita.app.core.resources.manrope_regular
import dev.habita.app.core.resources.manrope_semibold
import dev.habita.app.core.resources.plexmono_400
import dev.habita.app.core.resources.plexmono_600
import dev.habita.app.core.resources.plexmono_700
import dev.habita.app.core.resources.sora_300
import dev.habita.app.core.resources.sora_400
import dev.habita.app.core.resources.sora_600
import dev.habita.app.core.resources.unbounded_semibold
import dev.habita.app.core.resources.zenkaku_400
import dev.habita.app.core.resources.zenkaku_500
import dev.habita.app.core.resources.zenkaku_700
import org.jetbrains.compose.resources.Font

/**
 * The type of a look. In the plain look, Unbounded 600 for headings and big numbers, which gives
 * the app its character, and Manrope for everything you read. Each style brings its own pair.
 * Numbers use tabular figures so they don't jump as they change. [hand] is handwriting, for a
 * note in the margin; looks without one use their strong body type.
 */
@Immutable
data class HabitaTypography(
    val display: TextStyle,
    val headline: TextStyle,
    val timer: TextStyle,
    val title: TextStyle,
    val body: TextStyle,
    val bodyStrong: TextStyle,
    val label: TextStyle,
    val caption: TextStyle,
    val button: TextStyle,
    val number: TextStyle,
    val overline: TextStyle,
    val stat: TextStyle,
    val wordmark: TextStyle,
    val hand: TextStyle,
)

/** The font pair of a look. */
enum class FontSet { HABITA, ARCHIVO, ZEN_KAKU, INTER_TIGHT, BARLOW, FIGTREE, PLEX_MONO, MANROPE, BRICOLAGE, SORA, GABARITO }

/** A look's fonts: [display] for headings and numbers at [displayWeight], [text] for reading. */
private class Fonts(
    val display: FontFamily,
    val displayWeight: FontWeight,
    val text: FontFamily,
    val hand: FontFamily? = null,
    /** Extra letter spacing for headings, for faces that want tighter or looser setting. */
    val tracking: TextUnit = 0.em,
)

/** The plain look's type, set by hand. */
@Composable
private fun plainTypography(): HabitaTypography {
    val unbounded = FontFamily(Font(Res.font.unbounded_semibold, FontWeight.SemiBold))
    val manrope = manrope()
    val bodyStrong = TextStyle(fontFamily = manrope, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp)
    return HabitaTypography(
        display = TextStyle(fontFamily = unbounded, fontWeight = FontWeight.SemiBold, fontSize = 30.sp, lineHeight = 38.sp, letterSpacing = (-0.6).sp),
        headline = TextStyle(fontFamily = unbounded, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 31.sp, letterSpacing = (-0.4).sp),
        timer = TextStyle(fontFamily = unbounded, fontWeight = FontWeight.SemiBold, fontSize = 60.sp, lineHeight = 70.sp, letterSpacing = (-1.5).sp, fontFeatureSettings = "tnum"),
        title = TextStyle(fontFamily = manrope, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp),
        body = TextStyle(fontFamily = manrope, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
        bodyStrong = bodyStrong,
        label = TextStyle(fontFamily = manrope, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
        caption = TextStyle(fontFamily = manrope, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp),
        button = TextStyle(fontFamily = manrope, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
        number = TextStyle(fontFamily = unbounded, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.4).sp, fontFeatureSettings = "tnum"),
        overline = TextStyle(fontFamily = manrope, fontWeight = FontWeight.Bold, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 1.2.sp),
        stat = TextStyle(fontFamily = unbounded, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp, letterSpacing = (-0.3).sp, fontFeatureSettings = "tnum"),
        wordmark = TextStyle(fontFamily = unbounded, fontWeight = FontWeight.SemiBold, fontSize = 40.sp, lineHeight = 48.sp),
        hand = bodyStrong,
    )
}

@Composable
private fun fonts(set: FontSet): Fonts = when (set) {
    FontSet.HABITA -> error("The plain look is set by plainTypography")
    FontSet.ARCHIVO -> archivo().let { Fonts(it, FontWeight.ExtraBold, it, tracking = (-0.01).em) }
    FontSet.ZEN_KAKU -> FontFamily(
        Font(Res.font.zenkaku_400, FontWeight.Normal),
        Font(Res.font.zenkaku_500, FontWeight.Medium),
        Font(Res.font.zenkaku_700, FontWeight.Bold),
    ).let { Fonts(it, FontWeight.Bold, it, hand = FontFamily(Font(Res.font.caveat_700, FontWeight.Bold))) }
    FontSet.INTER_TIGHT -> FontFamily(
        Font(Res.font.intertight_400, FontWeight.Normal),
        Font(Res.font.intertight_500, FontWeight.Medium),
        Font(Res.font.intertight_800, FontWeight.ExtraBold),
        Font(Res.font.intertight_900, FontWeight.Black),
    ).let { Fonts(it, FontWeight.Black, it, tracking = (-0.04).em) }
    FontSet.BARLOW -> Fonts(
        FontFamily(Font(Res.font.barlowcondensed_600, FontWeight.SemiBold), Font(Res.font.barlowcondensed_800, FontWeight.ExtraBold)),
        FontWeight.ExtraBold,
        FontFamily(Font(Res.font.barlow_400, FontWeight.Normal), Font(Res.font.barlow_500, FontWeight.Medium), Font(Res.font.barlow_600, FontWeight.SemiBold)),
    )
    FontSet.FIGTREE -> FontFamily(
        Font(Res.font.figtree_400, FontWeight.Normal),
        Font(Res.font.figtree_600, FontWeight.SemiBold),
        Font(Res.font.figtree_800, FontWeight.ExtraBold),
    ).let { Fonts(it, FontWeight.ExtraBold, it, tracking = (-0.02).em) }
    FontSet.PLEX_MONO -> FontFamily(
        Font(Res.font.plexmono_400, FontWeight.Normal),
        Font(Res.font.plexmono_600, FontWeight.SemiBold),
        Font(Res.font.plexmono_700, FontWeight.Bold),
    ).let { Fonts(it, FontWeight.Bold, it, tracking = (-0.02).em) }
    FontSet.MANROPE -> manrope().let { Fonts(it, FontWeight.ExtraBold, it, tracking = (-0.01).em) }
    FontSet.BRICOLAGE -> FontFamily(
        Font(Res.font.bricolage_400, FontWeight.Normal),
        Font(Res.font.bricolage_600, FontWeight.SemiBold),
        Font(Res.font.bricolage_800, FontWeight.ExtraBold),
    ).let { Fonts(it, FontWeight.ExtraBold, it, tracking = (-0.03).em) }
    FontSet.SORA -> FontFamily(
        Font(Res.font.sora_300, FontWeight.Light),
        Font(Res.font.sora_400, FontWeight.Normal),
        Font(Res.font.sora_600, FontWeight.SemiBold),
    ).let { Fonts(it, FontWeight.Light, it) }
    FontSet.GABARITO -> FontFamily(
        Font(Res.font.gabarito_400, FontWeight.Normal),
        Font(Res.font.gabarito_600, FontWeight.SemiBold),
        Font(Res.font.gabarito_800, FontWeight.ExtraBold),
    ).let { Fonts(it, FontWeight.ExtraBold, it) }
}

@Composable
private fun manrope() = FontFamily(
    Font(Res.font.manrope_regular, FontWeight.Normal),
    Font(Res.font.manrope_medium, FontWeight.Medium),
    Font(Res.font.manrope_semibold, FontWeight.SemiBold),
    Font(Res.font.manrope_bold, FontWeight.Bold),
    Font(Res.font.manrope_800, FontWeight.ExtraBold),
)

@Composable
private fun archivo() = FontFamily(
    Font(Res.font.archivo_400, FontWeight.Normal),
    Font(Res.font.archivo_600, FontWeight.SemiBold),
    Font(Res.font.archivo_800, FontWeight.ExtraBold),
)

@Composable
internal fun habitaTypography(set: FontSet = FontSet.HABITA): HabitaTypography {
    if (set == FontSet.HABITA) return plainTypography()
    val f = fonts(set)
    val big = f.display
    val heavy = f.displayWeight
    // Numbers stay sturdy even where headings are light.
    val numberWeight = if (heavy == FontWeight.Light) FontWeight.Normal else heavy
    val text = f.text
    fun heading(size: Int, line: Int, weight: FontWeight = heavy, features: String? = null) = TextStyle(
        fontFamily = big, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp,
        letterSpacing = f.tracking, fontFeatureSettings = features,
    )
    val bodyStrong = TextStyle(fontFamily = text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp)
    return HabitaTypography(
        display = heading(30, 38),
        headline = heading(24, 31),
        timer = heading(60, 70, numberWeight, "tnum"),
        title = TextStyle(fontFamily = text, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp),
        body = TextStyle(fontFamily = text, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
        bodyStrong = bodyStrong,
        label = TextStyle(fontFamily = text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
        caption = TextStyle(fontFamily = text, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp),
        button = TextStyle(fontFamily = text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
        number = heading(26, 32, numberWeight, "tnum"),
        overline = TextStyle(fontFamily = text, fontWeight = FontWeight.Bold, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 1.2.sp),
        stat = heading(20, 26, numberWeight, "tnum"),
        wordmark = heading(40, 48),
        hand = f.hand?.let { TextStyle(fontFamily = it, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 28.sp) } ?: bodyStrong,
    )
}