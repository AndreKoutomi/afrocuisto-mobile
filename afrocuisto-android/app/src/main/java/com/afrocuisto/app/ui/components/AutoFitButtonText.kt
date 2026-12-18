package com.afrocuisto.app.ui.components

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * Single-line button label that automatically scales down its font size
 * when the available width is tight or the system font scale is increased,
 * preventing awkward 2-line wrapping inside buttons and pills.
 */
@Composable
fun AutoFitButtonText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = TextOverflow.Ellipsis,
    softWrap: Boolean = false,
    maxLines: Int = 1,
    style: TextStyle = LocalTextStyle.current,
    minScaleFactor: Float = 0.72f
) {
    val baseStyle = style
    val resolvedFontSize = if (fontSize != TextUnit.Unspecified) fontSize else baseStyle.fontSize
    var scaleFactor by remember(text, resolvedFontSize) { mutableFloatStateOf(1f) }

    val scaledFontSize = if (resolvedFontSize != TextUnit.Unspecified) {
        (resolvedFontSize.value * scaleFactor).sp
    } else {
        TextUnit.Unspecified
    }

    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = scaledFontSize,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        letterSpacing = letterSpacing,
        textAlign = textAlign,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        style = baseStyle,
        onTextLayout = { result ->
            if (result.didOverflowWidth && scaleFactor > minScaleFactor) {
                scaleFactor = (scaleFactor * 0.92f).coerceAtLeast(minScaleFactor)
            }
        }
    )
}
