package com.apptrace.feature.settings.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import java.util.Locale

@Composable
internal fun SettingsSection(
    title: String,
    palette: AppTracePalette,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
    ) {
        Text(
            text = title.uppercase(locale = Locale.US),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            color = palette.primary,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 6.dp),
        )
        content()
    }
}

@Composable
internal fun SettingsActionRow(
    title: String,
    subtitle: String,
    palette: AppTracePalette,
    trailing: @Composable () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Column(modifier = Modifier.weight(weight = 1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.onSurface,
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = palette.onSurfaceVariant,
            )
        }
        trailing()
    }
}

@Composable
internal fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    palette: AppTracePalette,
    onCheckedChange: (Boolean) -> Unit,
    statusLabel: String? = null,
    statusIsPositive: Boolean = true,
    actionLinkLabel: String? = null,
    onActionLinkClick: (() -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 2.dp),
            modifier = Modifier.weight(weight = 1f),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
            ) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onSurface,
                )
                if (statusLabel != null) {
                    Text(
                        text = statusLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (statusIsPositive) palette.success else palette.warning,
                    )
                }
            }
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = palette.onSurfaceVariant,
            )
            if (actionLinkLabel != null && onActionLinkClick != null) {
                DisableSelection {
                    TextButton(
                        onClick = onActionLinkClick,
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = actionLinkLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primary,
                        )
                    }
                }
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
internal fun <T> SegmentedSelector(
    options: List<Pair<T, String>>,
    selected: T,
    palette: AppTracePalette,
    onSelect: (T) -> Unit,
) {
    val shape = RoundedCornerShape(size = 8.dp)
    DisableSelection {
        Surface(
            shape = shape,
            color = palette.surface,
            border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
        ) {
            Row(modifier = Modifier.clip(shape = shape)) {
                options.forEach { (value, label) ->
                    val active = value == selected
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .background(color = if (active) palette.primary else palette.surface)
                            .clickable { onSelect(value) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (active) palette.onPrimary else palette.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ChoiceChipButton(
    label: String,
    active: Boolean,
    palette: AppTracePalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    useMonospace: Boolean = false,
) {
    val shape = RoundedCornerShape(size = 8.dp)
    DisableSelection {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .clip(shape = shape)
                .background(color = if (active) palette.primary else palette.surface)
                .border(
                    width = 1.dp,
                    color = if (active) palette.primary else palette.outlineVariant,
                    shape = shape,
                )
                .clickable { onClick() }
                .padding(vertical = 6.dp, horizontal = 4.dp),
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontFamily = if (useMonospace) FontFamily.Monospace else FontFamily.Default,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                color = if (active) palette.onPrimary else palette.onSurfaceVariant,
            )
        }
    }
}

@Preview(name = "SettingsWidgets — Light", showBackground = true, widthDp = 390)
@Composable
private fun SettingsWidgetsLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val palette = LocalAppTracePalette.current
        Column(modifier = Modifier.background(color = palette.surface)) {
            SettingsSection(title = "Appearance", palette = palette) {
                SettingsActionRow(
                    title = "Theme",
                    subtitle = "Switch light or dark inspector UI",
                    palette = palette,
                    trailing = {
                        SegmentedSelector(
                            options = listOf("L" to "Light", "D" to "Dark"),
                            selected = "L",
                            palette = palette,
                            onSelect = {},
                        )
                    },
                )
                SettingsSwitchRow(
                    title = "Floating Bubble",
                    subtitle = "Display over other apps",
                    statusLabel = "ALLOWED",
                    statusIsPositive = true,
                    checked = true,
                    palette = palette,
                    onCheckedChange = {},
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    ChoiceChipButton(
                        label = "30s",
                        active = true,
                        palette = palette,
                        useMonospace = true,
                        onClick = {},
                        modifier = Modifier.weight(weight = 1f),
                    )
                    ChoiceChipButton(
                        label = "2m",
                        active = false,
                        palette = palette,
                        useMonospace = true,
                        onClick = {},
                        modifier = Modifier.weight(weight = 1f),
                    )
                }
            }
        }
    }
}
