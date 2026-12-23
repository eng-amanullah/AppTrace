package com.apptrace.core.ui.extensions

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Conditionally applies a [Modifier] transformation when [condition] is true. */
inline fun Modifier.conditional(
    condition: Boolean,
    block: Modifier.() -> Modifier,
): Modifier = if (condition) block() else this

/** Applies [clickable] only when [enabled] is true. */
fun Modifier.clickableIf(
    enabled: Boolean,
    onClick: () -> Unit,
): Modifier = conditional(enabled) { clickable(onClick = onClick) }

/** Applies a consistent rounded card border. */
fun Modifier.appTraceCardBorder(
    color: Color,
    width: Dp = 1.dp,
    cornerRadius: Dp = 12.dp,
): Modifier = border(
    width = width,
    color = color,
    shape = RoundedCornerShape(size = cornerRadius),
)
