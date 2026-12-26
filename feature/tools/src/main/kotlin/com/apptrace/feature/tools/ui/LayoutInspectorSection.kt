package com.apptrace.feature.tools.ui

import android.app.Activity
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.tools.devtools.LayoutInspectorHelper
import com.apptrace.feature.inspector.mvi.InspectorIntent

/**
 * Device Tools section for capturing and copying the active window's view hierarchy tree.
 */
@Composable
internal fun LayoutInspectorSection(
    palette: AppTracePalette,
    onIntent: (intent: InspectorIntent) -> Unit,
) {
    val context = LocalContext.current
    var treeText by remember { mutableStateOf<String?>(value = null) }

    ToolsSectionCard(title = "LAYOUT HIERARCHY SNAPSHOT", palette = palette) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            CommonButton(
                text = "Capture Tree",
                palette = palette,
                containerColor = palette.surfaceContainer,
                contentColor = palette.onSurface,
                onClick = {
                    val activity = generateSequence(context) { (it as? ContextWrapper)?.baseContext }
                        .filterIsInstance<Activity>()
                        .firstOrNull()
                    val root = activity?.window?.decorView
                    val nodes = LayoutInspectorHelper.captureTree(root)
                    treeText = if (nodes.isEmpty()) "No active window" else LayoutInspectorHelper.formatTree(nodes)
                },
                modifier = Modifier.weight(1f),
            )
            if (treeText != null) {
                TextButton(
                    onClick = {
                        onIntent(InspectorIntent.CopyText(label = "Layout Tree", text = treeText.orEmpty()))
                    },
                ) {
                    Text(text = "Copy", fontSize = 12.sp, color = palette.primary)
                }
            }
        }
        if (treeText != null) {
            SelectionContainer {
                Text(
                    text = treeText.orEmpty(),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = palette.onSurface,
                )
            }
        }
    }
}

@Preview(name = "LayoutInspectorSection — Light", showBackground = true)
@Composable
private fun LayoutInspectorSectionLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        LayoutInspectorSection(
            palette = LocalAppTracePalette.current,
            onIntent = {},
        )
    }
}
