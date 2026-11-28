package id.skolla.demo

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min

class VisualPaletteTest {
    private fun contrast(a: Color, b: Color): Float =
        (max(a.luminance(), b.luminance()) + .05f) / (min(a.luminance(), b.luminance()) + .05f)

    @Test fun primaryButtonTextRemainsReadable() {
        assertTrue("White primary-button text must meet 4.5:1 contrast", contrast(White, Cyan) >= 4.5f)
    }

    @Test fun secondaryTextIsReadableOnPageAndCards() {
        assertTrue("Muted text on page background must meet 4.5:1", contrast(Slate, Base) >= 4.5f)
        assertTrue("Muted text on cards must meet 4.5:1", contrast(Slate, White) >= 4.5f)
    }

    @Test fun tintedSurfacesKeepReadableTitles() {
        assertTrue("Titles on pale panels must meet 4.5:1", contrast(Navy, Pale) >= 4.5f)
    }
}
