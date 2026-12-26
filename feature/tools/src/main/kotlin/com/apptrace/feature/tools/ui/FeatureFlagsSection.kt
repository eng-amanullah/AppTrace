package com.apptrace.feature.tools.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.tools.devtools.FeatureFlagRegistry

/**
 * Device Tools section for viewing and overriding runtime feature flags.
 */
@Composable
internal fun FeatureFlagsSection(palette: AppTracePalette) {
    val flags by FeatureFlagRegistry.flags.collectAsState()
    var newKey by remember { mutableStateOf(value = "") }
    var newVal by remember { mutableStateOf(value = "") }

    ToolsSectionCard(title = "FEATURE FLAGS / CONFIG OVERRIDES", palette = palette) {
        if (flags.isEmpty()) {
            Text(
                text = "Register flags via FeatureFlagRegistry or add an override below.",
                fontSize = 12.sp,
                color = palette.onSurfaceVariant,
            )
        } else {
            flags.forEach { flag ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = flag.key,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.onSurface,
                        )
                        Text(
                            text = if (flag.isOverridden) "Override: ${flag.effectiveValue}" else "Default: ${flag.defaultValue}",
                            fontSize = 11.sp,
                            color = if (flag.isOverridden) palette.primary else palette.onSurfaceVariant,
                        )
                    }
                    if (flag.isBoolean) {
                        val current = flag.effectiveValue.toBooleanStrictOrNull() ?: false
                        Switch(
                            checked = current,
                            onCheckedChange = { FeatureFlagRegistry.setOverride(flag.key, it.toString()) },
                        )
                    } else if (flag.isOverridden) {
                        TextButton(onClick = { FeatureFlagRegistry.clearOverride(flag.key) }) {
                            Text(text = "Reset", fontSize = 11.sp, color = palette.error)
                        }
                    }
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            OutlinedTextField(
                value = newKey,
                onValueChange = { newKey = it },
                singleLine = true,
                placeholder = { Text(text = "flag_key", fontSize = 12.sp) },
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = newVal,
                onValueChange = { newVal = it },
                singleLine = true,
                placeholder = { Text(text = "true / value", fontSize = 12.sp) },
                modifier = Modifier.weight(1f),
            )
        }
        Button(
            onClick = {
                val key = newKey.trim()
                if (key.isNotEmpty()) {
                    FeatureFlagRegistry.setOverride(key, newVal.trim().ifEmpty { "true" })
                    newKey = ""
                    newVal = ""
                }
            },
            enabled = newKey.isNotBlank(),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.primary,
                contentColor = palette.onPrimary,
                disabledContainerColor = palette.disabledContainerColor,
                disabledContentColor = palette.disabledContentColor,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = "Apply Override", fontSize = 12.sp)
        }
    }
}

@Preview(name = "FeatureFlagsSection — Light", showBackground = true)
@Composable
private fun FeatureFlagsSectionLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        FeatureFlagsSection(palette = LocalAppTracePalette.current)
    }
}
