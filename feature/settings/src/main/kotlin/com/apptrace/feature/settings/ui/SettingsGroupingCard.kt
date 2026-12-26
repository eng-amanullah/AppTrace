package com.apptrace.feature.settings.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonExpandableGroupCard
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceSettings
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.settings.composable.SettingsSwitchRow

/**
 * Collapsible Settings card (collapsed by default) containing individual grouping
 * toggles for HTTP endpoints, Events, Crashes, ANRs, Lifecycle screens, and Compose recompositions.
 */
@Composable
internal fun SettingsGroupingCard(
    settings: AppTraceSettings,
    isExpanded: Boolean,
    palette: AppTracePalette,
    onToggleExpanded: () -> Unit,
    onIntent: (intent: InspectorIntent) -> Unit,
) {
    val enabledCount = listOf(
        settings.groupHttpItemsEnabled,
        settings.groupEventItemsEnabled,
        settings.groupCrashItemsEnabled,
        settings.groupAnrItemsEnabled,
        settings.groupMockItemsEnabled,
        settings.groupLifecycleItemsEnabled,
        settings.groupRecompositionItemsEnabled,
        settings.groupLeaksItemsEnabled,
        settings.groupLogcatItemsEnabled,
    ).count { it }

    CommonExpandableGroupCard(
        title = stringResource(id = R.string.apptrace_settings_grouping_section),
        subtitle = stringResource(id = R.string.apptrace_settings_grouping_card_subtitle),
        countLabel = stringResource(id = R.string.apptrace_settings_grouping_count, enabledCount, 9),
        isExpanded = isExpanded,
        highlighted = enabledCount > 0,
        palette = palette,
        onToggleExpanded = onToggleExpanded,
    ) {
        SettingsSwitchRow(
            title = stringResource(id = R.string.apptrace_settings_group_http),
            subtitle = stringResource(id = R.string.apptrace_settings_group_http_subtitle),
            checked = settings.groupHttpItemsEnabled,
            palette = palette,
            onCheckedChange = { enabled ->
                onIntent(
                    InspectorIntent.UpdateSettings(
                        transform = { cur -> cur.copy(groupHttpItemsEnabled = enabled) },
                    ),
                )
            },
        )
        SettingsSwitchRow(
            title = stringResource(id = R.string.apptrace_settings_group_event),
            subtitle = stringResource(id = R.string.apptrace_settings_group_event_subtitle),
            checked = settings.groupEventItemsEnabled,
            palette = palette,
            onCheckedChange = { enabled ->
                onIntent(
                    InspectorIntent.UpdateSettings(
                        transform = { cur -> cur.copy(groupEventItemsEnabled = enabled) },
                    ),
                )
            },
        )
        SettingsSwitchRow(
            title = stringResource(id = R.string.apptrace_settings_group_crash),
            subtitle = stringResource(id = R.string.apptrace_settings_group_crash_subtitle),
            checked = settings.groupCrashItemsEnabled,
            palette = palette,
            onCheckedChange = { enabled ->
                onIntent(
                    InspectorIntent.UpdateSettings(
                        transform = { cur -> cur.copy(groupCrashItemsEnabled = enabled) },
                    ),
                )
            },
        )
        SettingsSwitchRow(
            title = stringResource(id = R.string.apptrace_settings_group_anr),
            subtitle = stringResource(id = R.string.apptrace_settings_group_anr_subtitle),
            checked = settings.groupAnrItemsEnabled,
            palette = palette,
            onCheckedChange = { enabled ->
                onIntent(
                    InspectorIntent.UpdateSettings(
                        transform = { cur -> cur.copy(groupAnrItemsEnabled = enabled) },
                    ),
                )
            },
        )
        SettingsSwitchRow(
            title = stringResource(id = R.string.apptrace_settings_group_mock),
            subtitle = stringResource(id = R.string.apptrace_settings_group_mock_subtitle),
            checked = settings.groupMockItemsEnabled,
            palette = palette,
            onCheckedChange = { enabled ->
                onIntent(
                    InspectorIntent.UpdateSettings(
                        transform = { cur -> cur.copy(groupMockItemsEnabled = enabled) },
                    ),
                )
            },
        )
        SettingsSwitchRow(
            title = stringResource(id = R.string.apptrace_settings_group_lifecycle),
            subtitle = stringResource(id = R.string.apptrace_settings_group_lifecycle_subtitle),
            checked = settings.groupLifecycleItemsEnabled,
            palette = palette,
            onCheckedChange = { enabled ->
                onIntent(
                    InspectorIntent.UpdateSettings(
                        transform = { cur -> cur.copy(groupLifecycleItemsEnabled = enabled) },
                    ),
                )
            },
        )
        SettingsSwitchRow(
            title = stringResource(id = R.string.apptrace_settings_group_recomposition),
            subtitle = stringResource(id = R.string.apptrace_settings_group_recomposition_subtitle),
            checked = settings.groupRecompositionItemsEnabled,
            palette = palette,
            onCheckedChange = { enabled ->
                onIntent(
                    InspectorIntent.UpdateSettings(
                        transform = { cur -> cur.copy(groupRecompositionItemsEnabled = enabled) },
                    ),
                )
            },
        )
        SettingsSwitchRow(
            title = stringResource(id = R.string.apptrace_settings_group_leaks),
            subtitle = stringResource(id = R.string.apptrace_settings_group_leaks_subtitle),
            checked = settings.groupLeaksItemsEnabled,
            palette = palette,
            onCheckedChange = { enabled ->
                onIntent(
                    InspectorIntent.UpdateSettings(
                        transform = { cur -> cur.copy(groupLeaksItemsEnabled = enabled) },
                    ),
                )
            },
        )
        SettingsSwitchRow(
            title = stringResource(id = R.string.apptrace_settings_group_logcat),
            subtitle = stringResource(id = R.string.apptrace_settings_group_logcat_subtitle),
            checked = settings.groupLogcatItemsEnabled,
            palette = palette,
            onCheckedChange = { enabled ->
                onIntent(
                    InspectorIntent.UpdateSettings(
                        transform = { cur -> cur.copy(groupLogcatItemsEnabled = enabled) },
                    ),
                )
            },
        )
    }
}

@Preview(name = "SettingsGroupingCard — Collapsed Light", showBackground = true, widthDp = 390)
@Composable
private fun SettingsGroupingCardCollapsedPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        SettingsGroupingCard(
            settings = AppTraceSettings(),
            isExpanded = false,
            palette = LocalAppTracePalette.current,
            onToggleExpanded = {},
            onIntent = {},
        )
    }
}

@Preview(name = "SettingsGroupingCard — Expanded Dark", showBackground = true, widthDp = 390)
@Composable
private fun SettingsGroupingCardExpandedPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        SettingsGroupingCard(
            settings = AppTraceSettings(
                groupHttpItemsEnabled = true,
                groupCrashItemsEnabled = true,
            ),
            isExpanded = true,
            palette = LocalAppTracePalette.current,
            onToggleExpanded = {},
            onIntent = {},
        )
    }
}
