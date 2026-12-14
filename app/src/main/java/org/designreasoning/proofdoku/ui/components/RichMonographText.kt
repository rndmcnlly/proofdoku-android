package org.designreasoning.proofdoku.ui.components

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import org.designreasoning.proofdoku.ui.theme.JetBrainsMonoFontFamily

/**
 * Pure inline Markdown parser supporting `` `code` ``, `**bold**`, and `*italic*`
 * spans inside Monograph prose, callouts, vignettes, and theorem sketches.
 *
 * - Backtick spans take highest precedence so symbols like `*` inside code stay literal.
 * - Single `*` requires a non-whitespace character immediately following the opening `*`,
 *   preserving mathematical expressions like `2 * 3` untouched.
 * - Unmatched delimiters fall back cleanly to literal characters.
 */
fun parseInlineMarkdown(
    text: String,
    codeColor: Color,
    codeBackground: Color
): AnnotatedString = buildAnnotatedString {
    val len = text.length
    var i = 0
    while (i < len) {
        val ch = text[i]
        // 1. Inline code: `...`
        if (ch == '`') {
            val close = text.indexOf('`', startIndex = i + 1)
            if (close > i + 1) {
                val startOffset = length
                append(text.substring(i + 1, close))
                addStyle(
                    style = SpanStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        color = codeColor,
                        background = codeBackground,
                        fontSize = 13.sp
                    ),
                    start = startOffset,
                    end = length
                )
                i = close + 1
                continue
            }
        }

        // 2. Bold: **...**
        if (ch == '*' && i + 1 < len && text[i + 1] == '*') {
            val close = text.indexOf("**", startIndex = i + 2)
            if (close > i + 2 && !text[i + 2].isWhitespace()) {
                val inner = parseInlineMarkdown(
                    text = text.substring(i + 2, close),
                    codeColor = codeColor,
                    codeBackground = codeBackground
                )
                val startOffset = length
                append(inner)
                addStyle(
                    style = SpanStyle(fontWeight = FontWeight.Bold),
                    start = startOffset,
                    end = length
                )
                i = close + 2
                continue
            }
        }

        // 3. Italic: *...*
        if (ch == '*' && i + 1 < len && text[i + 1] != '*' && !text[i + 1].isWhitespace()) {
            var close = i + 1
            var foundClose = -1
            while (close < len) {
                if (text[close] == '`') {
                    val tickEnd = text.indexOf('`', startIndex = close + 1)
                    if (tickEnd != -1) {
                        close = tickEnd + 1
                        continue
                    }
                }
                if (text[close] == '*') {
                    // Never treat either character of a `**` bold delimiter as a single `*` italic closer
                    if (close + 1 < len && text[close + 1] == '*') {
                        close += 2
                        continue
                    }
                    if (!text[close - 1].isWhitespace()) {
                        foundClose = close
                        break
                    }
                }
                close++
            }
            if (foundClose > i + 1) {
                val inner = parseInlineMarkdown(
                    text = text.substring(i + 1, foundClose),
                    codeColor = codeColor,
                    codeBackground = codeBackground
                )
                val startOffset = length
                append(inner)
                addStyle(
                    style = SpanStyle(fontStyle = FontStyle.Italic),
                    start = startOffset,
                    end = length
                )
                i = foundClose + 1
                continue
            }
        }

        append(ch)
        i++
    }
}

/**
 * Renders Monograph text with inline `*italic*`, `**bold**`, and `` `code` `` formatting.
 */
@Composable
fun RichMonographText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip
) {
    val codeColor = MaterialTheme.colorScheme.primary
    val codeBackground = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
    val annotated = remember(text, codeColor, codeBackground) {
        parseInlineMarkdown(
            text = text,
            codeColor = codeColor,
            codeBackground = codeBackground
        )
    }
    Text(
        text = annotated,
        modifier = modifier,
        style = style,
        color = color,
        fontStyle = fontStyle,
        fontWeight = fontWeight,
        maxLines = maxLines,
        overflow = overflow
    )
}
