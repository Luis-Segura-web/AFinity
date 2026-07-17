package com.streamls.helionplay.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow

@Composable
fun OutlinedBackdropTitle(
    text: String,
    style: TextStyle,
    textAlign: TextAlign,
    modifier: Modifier = Modifier,
    maxLines: Int = 3,
    strokeWidth: Float = 5f,
) {
    val foreground = style.color.takeUnless { it == Color.Unspecified }
        ?: MaterialTheme.colorScheme.onBackground
    val outline = if (foreground.luminance() > 0.5f) Color.Black else Color.White
    Box(modifier) {
        Text(
            text = text,
            style = style.copy(color = outline, drawStyle = Stroke(width = strokeWidth)),
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            textAlign = textAlign,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = text,
            style = style.copy(color = foreground),
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            textAlign = textAlign,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
