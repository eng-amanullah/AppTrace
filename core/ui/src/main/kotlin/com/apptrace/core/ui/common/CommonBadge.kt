package com.apptrace.core.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R

/**
 * Single reusable badge component powering all count, status, method, icon, and tag
 * badges across AppTrace.
 */
@Composable
fun CommonBadge(
    contentColor: Color,
    containerColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    text: String? = null,
    icon: ImageVector? = null,
    iconSize: Dp = 12.dp,
    contentDescription: String? = null,
    shape: Shape = RoundedCornerShape(size = 4.dp),
    fontSize: TextUnit = 11.sp,
    fontWeight: FontWeight = FontWeight.Bold,
    horizontalPadding: Dp = 6.dp,
    verticalPadding: Dp = 2.dp,
    minSize: Dp = 0.dp,
) {
    DisableSelection {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minWidth = minSize, minHeight = minSize)
            .clip(shape = shape)
            .background(color = containerColor)
            .border(border = BorderStroke(width = 1.dp, color = borderColor), shape = shape)
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = contentColor,
                    modifier = Modifier.size(size = iconSize),
                )
            }
            if (!text.isNullOrEmpty()) {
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
    }
    }
}

@Preview(name = "CommonBadge — Light", showBackground = true)
@Composable
private fun CommonBadgeLightPreview() {
    CommonBadge(
        text = "200",
        contentColor = Color(color = 0xFF047857),
        containerColor = Color(color = 0xFFECFDF5),
        borderColor = Color(color = 0xFF047857).copy(alpha = 0.35F),
    )
}

@Preview(name = "CommonBadge — Icon", showBackground = true)
@Composable
private fun CommonBadgeIconPreview() {
    CommonBadge(
        icon = Icons.Rounded.DoneAll,
        contentDescription = stringResource(id = R.string.apptrace_seen),
        contentColor = Color(color = 0xFF047857),
        containerColor = Color(color = 0xFFECFDF5),
        borderColor = Color(color = 0xFF047857).copy(alpha = 0.45F),
        horizontalPadding = 4.dp,
        verticalPadding = 4.dp,
    )
}

@Preview(name = "CommonBadge — Dark", showBackground = true)
@Composable
private fun CommonBadgeDarkPreview() {
    CommonBadge(
        text = "406",
        contentColor = Color(color = 0xFFFBBF24),
        containerColor = Color(color = 0xFF2D220D),
        borderColor = Color(color = 0xFFFBBF24).copy(alpha = 0.45F),
    )
}
