package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.inspector.mvi.InspectorIntent

fun LazyListScope.payloadTabContent(
    label: String,
    headers: Map<String, String>,
    body: String?,
    error: String?,
    searchQuery: String,
    palette: AppTracePalette,
    onIntent: (InspectorIntent) -> Unit,
    classicMode: Boolean = false,
) {
    if (classicMode) {
        val bodyText = body?.ifBlank { null } ?: "[No body]"
        val parsedJsonBody = parseJsonIfValid(raw = body)

        item {
            Surface(
                shape = RoundedCornerShape(size = 2.dp),
                color = palette.surface,
                border = BorderStroke(
                    width = 1.dp,
                    color = palette.outlineVariant.copy(alpha = 0.45f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                androidx.compose.foundation.layout.Column(
                    verticalArrangement = Arrangement.spacedBy(space = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(all = 12.dp),
                ) {
                    SelectionContainer {
                        Text(
                            text = classicHeadersAnnotated(headers = headers, palette = palette),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 14.sp,
                            lineHeight = 22.sp,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    if (!error.isNullOrBlank()) {
                        Text(
                            text = error,
                            color = palette.warning,
                            fontSize = 14.sp,
                            fontFamily = FontFamily.Monospace,
                        )
                    }

                    if (parsedJsonBody != null) {
                        val collapsedNodes = remember(key1 = body) {
                            mutableStateMapOf<String, Boolean>()
                        }
                        JsonTreeNode(
                            keyName = null,
                            element = parsedJsonBody,
                            path = "$",
                            depth = 0,
                            isLast = true,
                            collapsedNodes = collapsedNodes,
                            searchQuery = "",
                            palette = palette,
                        )
                    } else {
                        SelectionContainer {
                            Text(
                                text = bodyText,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 14.sp,
                                lineHeight = 22.sp,
                                color = palette.onSurface,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
        return
    }

    if (!error.isNullOrBlank()) {
        item {
            Surface(
                shape = RoundedCornerShape(size = 12.dp),
                color = palette.errorSoft,
                border = BorderStroke(
                    width = 1.dp,
                    color = palette.error.copy(alpha = 0.45f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(all = 12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = palette.error,
                        modifier = Modifier.size(size = 18.dp),
                    )
                    Text(
                        text = error,
                        color = palette.error,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }
        }
    }

    item {
        CollapsibleHeadersCard(
            title = "$label Headers (${headers.size})",
            headers = headers,
            searchQuery = searchQuery,
            palette = palette,
            onCopyAll = {
                val text = headers.entries.joinToString("\n") { "${it.key}: ${it.value}" }
                onIntent(InspectorIntent.CopyText("$label Headers", text))
            },
            onCopySingle = { k, v -> onIntent(InspectorIntent.CopyText(k, v)) },
        )
    }

    item {
        PayloadBodyCard(
            title = "$label Body",
            rawBody = body,
            searchQuery = searchQuery,
            palette = palette,
            onCopy = { text -> onIntent(InspectorIntent.CopyText("$label Body", text)) },
        )
    }
}

private fun classicHeadersAnnotated(
    headers: Map<String, String>,
    palette: AppTracePalette,
) = buildAnnotatedString {
    if (headers.isEmpty()) {
        withStyle(
            style = SpanStyle(
                color = palette.onSurfaceVariant,
                fontWeight = FontWeight.Normal,
            ),
        ) {
            append("No headers")
        }
        return@buildAnnotatedString
    }
    headers.entries.forEachIndexed { index, entry ->
        withStyle(
            style = SpanStyle(
                color = palette.onSurface,
                fontWeight = FontWeight.Bold,
            ),
        ) {
            append(entry.key)
        }
        withStyle(
            style = SpanStyle(
                color = palette.onSurface,
                fontWeight = FontWeight.Normal,
            ),
        ) {
            append(": ")
            append(entry.value)
        }
        if (index < headers.size - 1) {
            append("\n")
        }
    }
}

@Preview(name = "PayloadTabContent — Light", showBackground = true, widthDp = 390, heightDp = 500)
@Composable
private fun PayloadTabContentLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val palette = LocalAppTracePalette.current
        LazyColumn(
            contentPadding = PaddingValues(all = 12.dp),
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
        ) {
            payloadTabContent(
                label = "Response",
                headers = mapOf("content-type" to "application/json", "x-request-id" to "abc-123"),
                body = "{\"status\":\"ok\",\"id\":42}",
                error = null,
                searchQuery = "",
                palette = palette,
                onIntent = {},
            )
        }
    }
}

@Preview(name = "PayloadTabContent — Dark", showBackground = true, widthDp = 390, heightDp = 500)
@Composable
private fun PayloadTabContentDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        val palette = LocalAppTracePalette.current
        LazyColumn(
            contentPadding = PaddingValues(all = 12.dp),
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
        ) {
            payloadTabContent(
                label = "Response",
                headers = mapOf("content-type" to "application/json"),
                body = null,
                error = "No internet connection",
                searchQuery = "",
                palette = palette,
                onIntent = {},
            )
        }
    }
}
