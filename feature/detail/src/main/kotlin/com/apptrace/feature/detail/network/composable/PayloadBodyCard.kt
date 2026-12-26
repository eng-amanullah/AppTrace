package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.common.extensions.countMatchesIgnoreCase
import com.apptrace.core.ui.common.CommonCard
import com.apptrace.core.ui.components.CommonJsonShimmer
import com.apptrace.core.ui.components.rememberAsyncJsonState
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonElement

@Composable
fun PayloadBodyCard(
    title: String,
    rawBody: String?,
    searchQuery: String,
    palette: AppTracePalette,
    onCopy: (text: String) -> Unit,
) {
    val jsonState = rememberAsyncJsonState(raw = rawBody)
    val parsedJson = jsonState.parsed
    val prettyJson = jsonState.pretty
    val displayText = when {
        rawBody.isNullOrBlank() -> "[No body]"
        prettyJson != null -> prettyJson
        else -> rawBody
    }
    val matchCount by produceState(
        initialValue = 0,
        key1 = displayText,
        key2 = searchQuery,
    ) {
        if (searchQuery.isBlank()) {
            value = 0
            return@produceState
        }
        delay(timeMillis = 180L)
        value = withContext(context = Dispatchers.Default) {
            displayText.countMatchesIgnoreCase(query = searchQuery)
        }
    }
    val collapsedNodes = remember(key1 = rawBody) {
        mutableStateMapOf<String, Boolean>()
    }
    val allContainerPaths by produceState(
        initialValue = emptyList<String>(),
        key1 = parsedJson,
    ) {
        val root = parsedJson
        if (root == null) {
            value = emptyList()
            return@produceState
        }
        value = withContext(context = Dispatchers.Default) {
            val list = mutableListOf<String>()
            collectContainerPaths(element = root, path = "$", out = list)
            list
        }
    }
    val anyCollapsed = collapsedNodes.values.any { it }

    CommonCard(
        title = if (searchQuery.isNotBlank()) "$title · $matchCount match(es)" else title,
        palette = palette,
        trailing = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space = 2.dp),
            ) {
                if (parsedJson != null && allContainerPaths.size > 1) {
                    IconButton(
                        onClick = {
                            if (anyCollapsed) {
                                collapsedNodes.clear()
                            } else {
                                allContainerPaths.forEach { path ->
                                    if (path != "$") collapsedNodes[path] = true
                                }
                            }
                        },
                        modifier = Modifier.size(size = 28.dp),
                    ) {
                        Icon(
                            imageVector = if (anyCollapsed) Icons.Rounded.UnfoldMore else Icons.Rounded.UnfoldLess,
                            contentDescription = if (anyCollapsed) "Expand all" else "Collapse all",
                            tint = palette.onSurfaceVariant,
                            modifier = Modifier.size(size = 16.dp),
                        )
                    }
                }
                if (!rawBody.isNullOrBlank()) {
                    IconButton(
                        onClick = { onCopy(displayText) },
                        modifier = Modifier.size(size = 28.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(id = R.string.apptrace_action_copy_body),
                            tint = palette.primary,
                            modifier = Modifier.size(size = 16.dp),
                        )
                    }
                }
            }
        },
    ) {
        Surface(
            shape = RoundedCornerShape(size = 8.dp),
            color = palette.surfaceContainerLow,
            border = BorderStroke(
                width = 1.dp,
                color = palette.outlineVariant.copy(alpha = 0.6f),
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (jsonState.isLoading) {
                CommonJsonShimmer(
                    palette = palette,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            } else if (parsedJson != null) {
                Column(modifier = Modifier.padding(all = 10.dp)) {
                    JsonTreeNode(
                        keyName = null,
                        element = parsedJson,
                        path = "$",
                        depth = 0,
                        isLast = true,
                        collapsedNodes = collapsedNodes,
                        searchQuery = searchQuery,
                        palette = palette,
                    )
                }
            } else {
                val annotated = remember(
                    key1 = displayText,
                    key2 = searchQuery,
                    key3 = palette,
                ) {
                    highlightSearch(displayText, searchQuery, palette)
                }
                SelectionContainer {
                    Text(
                        text = annotated,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = palette.onSurface,
                        modifier = Modifier.padding(all = 12.dp),
                    )
                }
            }
        }
    }
}

@Preview(name = "PayloadBodyCard — Light", showBackground = true, widthDp = 390)
@Composable
private fun PayloadBodyCardLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        PayloadBodyCard(
            title = "Response Body",
            rawBody = "{\"status\":\"ok\",\"items\":[{\"id\":1,\"name\":\"Sample\"}]}",
            searchQuery = "",
            palette = LocalAppTracePalette.current,
            onCopy = {},
        )
    }
}

@Preview(name = "PayloadBodyCard — Dark", showBackground = true, widthDp = 390)
@Composable
private fun PayloadBodyCardDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        PayloadBodyCard(
            title = "Response Body",
            rawBody = "{\"error\":\"Unauthorized\",\"code\":401}",
            searchQuery = "Unauthorized",
            palette = LocalAppTracePalette.current,
            onCopy = {},
        )
    }
}
