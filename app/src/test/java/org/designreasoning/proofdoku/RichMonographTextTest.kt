package org.designreasoning.proofdoku

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import org.designreasoning.proofdoku.ui.components.parseInlineMarkdown
import org.designreasoning.proofdoku.ui.theme.JetBrainsMonoFontFamily
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RichMonographTextTest {

    @Test
    fun parsesBoldItalicAndInlineCodeSpans() {
        val result = parseInlineMarkdown(
            text = "Use **Disjunctive ASP** for *every* `alt_fill(I,J,D)` rule.",
            codeColor = Color.Blue,
            codeBackground = Color.LightGray
        )
        assertEquals("Use Disjunctive ASP for every alt_fill(I,J,D) rule.", result.text)
        assertTrue(result.spanStyles.any { it.item.fontWeight == FontWeight.Bold && result.text.substring(it.start, it.end) == "Disjunctive ASP" })
        assertTrue(result.spanStyles.any { it.item.fontStyle == FontStyle.Italic && result.text.substring(it.start, it.end) == "every" })
        assertTrue(result.spanStyles.any { it.item.fontFamily == JetBrainsMonoFontFamily && result.text.substring(it.start, it.end) == "alt_fill(I,J,D)" })
    }

    @Test
    fun preservesArithmeticAsterisksAndSymbolsInsideBackticks() {
        val result = parseInlineMarkdown(
            text = "Multiply 2 * 3 and run `a * b` safely.",
            codeColor = Color.Blue,
            codeBackground = Color.LightGray
        )
        assertEquals("Multiply 2 * 3 and run a * b safely.", result.text)
        assertEquals(1, result.spanStyles.size)
        val span = result.spanStyles.first()
        assertEquals("a * b", result.text.substring(span.start, span.end))
    }

    @Test
    fun leavesUnmatchedDelimitersLiteral() {
        val result = parseInlineMarkdown(
            text = "Unmatched *italic or **bold or `tick",
            codeColor = Color.Blue,
            codeBackground = Color.LightGray
        )
        assertEquals("Unmatched *italic or **bold or `tick", result.text)
        assertTrue(result.spanStyles.isEmpty())
    }
}
