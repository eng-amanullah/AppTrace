package com.apptrace.core.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Single reusable badge component powering all count, status, method, and tag
 * badges across AppTrace.
 */
@Composable
fun CommonBadge(
    text: String,
    contentColor: Color,
    containerColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(6.dp),
    fontSize: TextUnit = 11.sp,
    fontWeight: FontWeight = FontWeight.Bold,
    horizontalPadding: Dp = 6.dp,
    verticalPadding: Dp = 2.dp,
    minSize: Dp = 0.dp,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minWidth = minSize, minHeight = minSize)
            .clip(shape)
            .background(containerColor)
            .border(BorderStroke(1.dp, borderColor), shape)
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
    ) {
        Text(
            text = text,
            color = contentColor,
            fontSize = fontSize,
            fontWeight = fontWeight,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
        )
    }
}

@Preview(name = "CommonBadge — Light", showBackground = true)
@Composable
private fun CommonBadgeLightPreview() {
    CommonBadge(
        text = "200",
        contentColor = Color(0xFF047857),
        containerColor = Color(0xFFECFDF5),
        borderColor = Color(0xFF047857).copy(alpha = 0.35f),
    )
}

@Preview(name = "CommonBadge — Dark", showBackground = true)
@Composable
private fun CommonBadgeDarkPreview() {
    CommonBadge(
        text = "406",
        contentColor = Color(0xFFFBBF24),
        containerColor = Color(0xFF2D220D),
        borderColor = Color(0xFFFBBF24).copy(alpha = 0.45f),
    )
}
