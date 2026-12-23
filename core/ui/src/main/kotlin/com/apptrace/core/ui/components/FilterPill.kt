package com.apptrace.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette

/** Shared rounded filter/selection pill used across Feed and Settings tabs. */
@Composable
fun FilterPill(
    label: String,
    active: Boolean,
    activeColor: Color,
    activeTextColor: Color,
    palette: AppTracePalette,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = if (active) activeColor else palette.surface,
        border = if (active) null else BorderStroke(width = 1.dp, color = palette.outlineVariant),
        modifier = Modifier
            .clip(shape = CircleShape)
            .clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            color = if (active) activeTextColor else palette.onSurfaceVariant,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

/*
@Preview
@Composable
private fun Preview() {
    FilterPill(
        label = "label",
        active = true,
        activeColor = palette.primary,
        activeTextColor = palette.onPrimary,
        palette = palette,
        onClick = {}
    )
}*/
