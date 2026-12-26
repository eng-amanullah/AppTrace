package com.apptrace.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.extensions.equalsIgnoreCase
import com.apptrace.core.ui.common.CommonWarningBottomSheet
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.MockRule

/**
 * Returns `true` if [other] is a different, currently enabled mock rule targeting the
 * same normalized endpoint path pattern (regardless of HTTP method — only one mock
 * may be active per endpoint at a time).
 */
fun MockRule.conflictsWith(other: MockRule): Boolean {
    if (id == other.id || !other.enabled) return false
    val thisPath = pathPattern.trim().trimEnd(chars = charArrayOf('/'))
    val otherPath = other.pathPattern.trim().trimEnd(chars = charArrayOf('/'))
    return thisPath.isNotEmpty() &&
        otherPath.isNotEmpty() &&
        thisPath.equalsIgnoreCase(other = otherPath)
}

/** Finds all currently active rules in [allRules] that conflict with enabling [target]. */
fun findConflictingActiveMocks(
    target: MockRule,
    allRules: List<MockRule>,
): List<MockRule> = allRules.filter { rule -> target.conflictsWith(other = rule) }

/**
 * Warning bottom sheet shown when a user tries to enable a mock rule for an endpoint
 * that already has another active mock rule (only one mocked response can be returned at a time).
 */
@Composable
fun MockConflictBottomSheet(
    targetRule: MockRule,
    conflictingRules: List<MockRule>,
    palette: AppTracePalette,
    onSwitchToTarget: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    CommonWarningBottomSheet(
        title = "Only one mock can be active",
        subtitle = "Only one mocked response can be sent per endpoint at a time.",
        message = "Enabling this mock will disable the currently active mock for the same endpoint:",
        palette = palette,
        primaryLabel = "Switch mock",
        onPrimaryClick = onSwitchToTarget,
        secondaryLabel = "Cancel",
        onDismissRequest = onDismissRequest,
        extraContent = {
            Column(
                verticalArrangement = Arrangement.spacedBy(space = 10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                conflictingRules.forEach { active ->
                    Surface(
                        shape = RoundedCornerShape(size = 8.dp),
                        color = palette.surfaceContainerLow,
                        border = BorderStroke(
                            width = 1.dp,
                            color = palette.warning.copy(alpha = 0.5f),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(space = 2.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = "CURRENTLY ACTIVE • HTTP ${active.statusCode}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.warning,
                            )
                            Text(
                                text = "${active.method} ${active.pathPattern}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = palette.onSurface,
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(size = 8.dp),
                    color = palette.primary.copy(alpha = 0.08f),
                    border = BorderStroke(
                        width = 1.dp,
                        color = palette.primary.copy(alpha = 0.4f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 2.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = "REPLACE WITH • HTTP ${targetRule.statusCode}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primary,
                        )
                        Text(
                            text = "${targetRule.method} ${targetRule.pathPattern}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = palette.onSurface,
                        )
                    }
                }
            }
        },
    )
}

@Preview(name = "MockConflictBottomSheet — Light", showBackground = true, widthDp = 390, heightDp = 420)
@Composable
private fun MockConflictBottomSheetLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        MockConflictBottomSheet(
            targetRule = MockRule(id = "2", method = "GET", pathPattern = "/api/v1/items", statusCode = 500),
            conflictingRules = listOf(
                MockRule(id = "1", method = "GET", pathPattern = "/api/v1/items", statusCode = 200, enabled = true),
            ),
            palette = LocalAppTracePalette.current,
            onSwitchToTarget = {},
            onDismissRequest = {},
        )
    }
}
