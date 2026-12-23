package dev.habita.app.core.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AccentStyleTest {
    @Test
    fun everyIdIsUniqueAndLoadsBack() {
        assertEquals(Accent.entries.size, Accent.entries.map { it.id }.toSet().size)
        Accent.entries.forEach { assertEquals(it, Accent.fromId(it.id)) }
    }

    @Test
    fun theOriginalColoursStayPlainColours() {
        val plain = listOf(Accent.FOREST, Accent.OCEAN, Accent.TEAL, Accent.PLUM, Accent.TERRACOTTA, Accent.GRAPHITE)
        assertEquals(plain, Accent.entries.filterNot { it.isStyle })
        assertEquals(10, Accent.entries.count { it.isStyle })
    }

    @Test
    fun everyStyleIsReadable() {
        Accent.entries.filter { it.isStyle }.forEach { accent ->
            listOf(false, true).forEach { dark ->
                val c = accent.palette(dark)
                val where = "${accent.id}, dark=$dark"
                assertReadable(c.text, c.background, "text on page, $where")
                assertReadable(c.text, c.card, "text on card, $where")
                assertReadable(c.muted, c.background, "muted on page, $where")
                assertReadable(c.muted, c.card, "muted on card, $where")
                assertReadable(c.onHighlight, c.highlight, "button text, $where")
                assertReadable(c.onAccent, c.accent, "text on accent, $where")
                assertTrue(contrast(c.accent, c.background) >= 3.0, "accent on page, $where")
            }
        }
    }

    @Test
    fun everyStyleComesInSeveralReadableColours() {
        Accent.entries.filter { it.isStyle }.forEach { accent ->
            assertTrue(accent.colourNames.size in 4..5, "${accent.id} has ${accent.colourNames.size} colours")
            accent.colourNames.indices.forEach { choice ->
                listOf(false, true).forEach { dark ->
                    val c = accent.palette(dark, choice)
                    val where = "${accent.id}, colour $choice, dark=$dark"
                    assertReadable(c.onAccent, c.accent, "text on accent, $where")
                    assertReadable(c.onHighlight, c.highlight, "button text, $where")
                    assertReadable(c.text, c.card, "text on card, $where")
                    assertTrue(contrast(c.accent, c.background) >= 3.0, "accent on page, $where")
                }
            }
        }
    }

    @Test
    fun whatIsOffNeverLooksOn() {
        Accent.entries.forEach { accent ->
            listOf(false, true).forEach { dark ->
                val c = accent.palette(dark)
                val where = "${accent.id}, dark=$dark"
                assertTrue(contrast(c.accent, c.border) >= 1.9, "progress on its track, $where: ${contrast(c.accent, c.border)}")
                assertTrue(contrast(c.muted, c.border) >= 2.4, "disabled button text, $where: ${contrast(c.muted, c.border)}")
                // The empty part stays closer to the card than the filled part does.
                assertTrue(contrast(c.border, c.card) < contrast(c.accent, c.card), "track louder than progress, $where")
            }
        }
    }

    @Test
    fun theOriginalColourAndUnknownChoicesChangeNothing() {
        Accent.entries.forEach { accent ->
            listOf(false, true).forEach { dark ->
                assertEquals(accent.palette(dark), accent.palette(dark, 0))
                assertEquals(accent.palette(dark), accent.palette(dark, 99))
                assertEquals(accent.palette(dark), accent.palette(dark, -1))
            }
        }
    }

    private fun assertReadable(fg: Color, bg: Color, what: String) {
        val ratio = contrast(fg, bg)
        assertTrue(ratio >= 4.5, "$what is $ratio:1, needs 4.5:1")
    }

    private fun contrast(a: Color, b: Color): Double {
        val la = a.luminance() + 0.05
        val lb = b.luminance() + 0.05
        return (maxOf(la, lb) / minOf(la, lb)).toDouble()
    }
}