package com.apptrace.feature.db.composable

import com.apptrace.core.common.extensions.equalsIgnoreCase

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.components.CommonJsonShimmer
import com.apptrace.core.ui.components.CommonJsonTreeView
import com.apptrace.core.ui.components.rememberAsyncJsonState
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Expandable preference entry row supporting typed badges, inline JSON tree preview,
 * full-screen details navigation, and copy action.
 */
@Composable
internal fun PreferenceDetailRow(
    prefKey: String,
    prefValue: String,
    valueType: String,
    expanded: Boolean,
    palette: AppTracePalette,
    onToggleExpand: () -> Unit,
    onCopy: () -> Unit,
    onOpenDetails: () -> Unit,
) {
    if (expanded) {
        val jsonState = rememberAsyncJsonState(raw = prefValue)
        val parsedJson = jsonState.parsed
        val collapsedNodes = remember(key1 = prefKey, key2 = prefValue) {
            mutableStateMapOf<String, Boolean>()
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(space = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(color = palette.surfaceContainerLow.copy(alpha = 0.6f)),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Column(modifier = Modifier.weight(weight = 1f)) {
                    Text(
                        text = prefKey,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (parsedJson != null) {
                            stringResource(id = R.string.apptrace_db_pref_json_meta, valueType, prefValue.length)
                        } else {
                            stringResource(id = R.string.apptrace_db_pref_meta, valueType, prefValue.length)
                        },
                        fontSize = 12.sp,
                        color = palette.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = stringResource(id = R.string.apptrace_studio_collapse),
                    tint = palette.primary,
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .size(size = 20.dp),
                )
            }

            Surface(
                shape = RoundedCornerShape(size = 8.dp),
                color = palette.surface,
                border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .padding(horizontal = 16.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(state = rememberScrollState())
                        .padding(all = 8.dp),
                ) {
                    if (jsonState.isLoading) {
                        CommonJsonShimmer(palette = palette, lineCount = 5)
                    } else if (parsedJson != null) {
                        SelectionContainer {
                            CommonJsonTreeView(
                                element = parsedJson,
                                collapsedNodes = collapsedNodes,
                                palette = palette,
                            )
                        }
                    } else {
                        SelectionContainer {
                            Text(
                                text = prefValue.ifEmpty { stringResource(id = R.string.apptrace_db_empty_value) },
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = palette.onSurface,
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space = 8.dp, alignment = Alignment.End),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (parsedJson != null || prefValue.length > 200) {
                    TextButton(
                        onClick = onOpenDetails,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInFull,
                            contentDescription = null,
                            tint = palette.primary,
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .size(size = 16.dp),
                        )
                        Text(
                            text = stringResource(id = R.string.apptrace_db_details),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primary,
                        )
                    }
                }
                TextButton(
                    modifier = Modifier.padding(end = 16.dp),
                    onClick = onCopy,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .size(size = 16.dp),
                    )
                    Text(
                        text = "Copy",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                    )
                }
            }
        }
    } else {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggleExpand() }
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(weight = 1f)
                    .padding(end = 12.dp),
            ) {
                Text(
                    text = prefKey,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = valueType,
                    fontSize = 12.sp,
                    color = palette.onSurfaceVariant,
                )
            }
            if (valueType == "Boolean") {
                Switch(
                    checked = prefValue.equalsIgnoreCase("true"),
                    onCheckedChange = null,
                )
            } else {
                Text(
                    text = if (valueType == "String") "\"$prefValue\"" else prefValue,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = if (valueType == "String") palette.primary else palette.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 160.dp),
                )
            }
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = stringResource(id = R.string.apptrace_studio_expand),
                tint = palette.onSurfaceVariant,
                modifier = Modifier
                    .padding(start = 6.dp)
                    .size(size = 18.dp),
            )
        }
    }
}

@Preview(name = "PreferenceDetailRow — Collapsed", showBackground = true)
@Composable
private fun PreferenceDetailRowCollapsedPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        PreferenceDetailRow(
            prefKey = "onboarding_completed",
            prefValue = "true",
            valueType = "Boolean",
            expanded = false,
            palette = LocalAppTracePalette.current,
            onToggleExpand = {},
            onCopy = {},
            onOpenDetails = {},
        )
    }
}

@Preview(name = "PreferenceDetailRow — Expanded Dark", showBackground = true)
@Composable
private fun PreferenceDetailRowExpandedDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        PreferenceDetailRow(
            prefKey = "session_config",
            prefValue = """{"env":"demo","retries":3}""",
            valueType = "String",
            expanded = true,
            palette = LocalAppTracePalette.current,
            onToggleExpand = {},
            onCopy = {},
            onOpenDetails = {},
        )
    }
}
