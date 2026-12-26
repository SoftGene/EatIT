package cz.ap7mt.eatit.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Test

/** WCAG 2.1 AA: text needs a contrast of at least 4.5 : 1 with what is behind it. */
class ThemeContrastTest {

    private fun contrast(a: Color, b: Color): Float {
        val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
        return (light + 0.05f) / (dark + 0.05f)
    }

    /** Names of the pairs that are hard to read, with their contrast. */
    private fun tooWeak(pairs: Map<String, Pair<Color, Color>>): Map<String, Float> =
        pairs.mapValues { (_, pair) -> contrast(pair.first, pair.second) }.filterValues { it < 4.5f }

    private fun StatusColors.pairs() = mapOf(
        "today" to (today to onToday),
        "soon" to (soon to onSoon),
    )

    private fun ColorScheme.pairs() = mapOf(
        "primary" to (primary to onPrimary),
        "primary on surface" to (surface to primary),
        "primaryContainer" to (primaryContainer to onPrimaryContainer),
        "secondary" to (secondary to onSecondary),
        "secondaryContainer" to (secondaryContainer to onSecondaryContainer),
        "tertiary" to (tertiary to onTertiary),
        "tertiaryContainer" to (tertiaryContainer to onTertiaryContainer),
        "error on surface" to (surface to error),
        "errorContainer" to (errorContainer to onErrorContainer),
        "surface" to (surface to onSurface),
        "surface, secondary text" to (surface to onSurfaceVariant),
        "tile, secondary text" to (surfaceContainerHighest to onSurfaceVariant),
        "snackbar" to (inverseSurface to inverseOnSurface),
        "snackbar action" to (inverseSurface to inversePrimary),
    )

    @Test
    fun statusLabelsAreReadableInBothThemes() {
        assertEquals(emptyMap<String, Float>(), tooWeak(LightStatusColors.pairs()))
        assertEquals(emptyMap<String, Float>(), tooWeak(DarkStatusColors.pairs()))
    }

    @Test
    fun ownSchemesAreReadable() {
        assertEquals(emptyMap<String, Float>(), tooWeak(LightColorScheme.pairs()))
        assertEquals(emptyMap<String, Float>(), tooWeak(DarkColorScheme.pairs()))
    }

    @Test
    fun contrastIsCountedAsInWcag() {
        assertEquals(21f, contrast(Color.White, Color.Black), 0.01f)
        assertEquals(4.54f, contrast(Color(0xFF767676), Color.White), 0.01f)
    }
}
