package com.apptrace.feature.db.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.common.extensions.containsIgnoreCase
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.common.CommonScrollJumpBox
import com.apptrace.core.ui.common.CommonSearchField
import com.apptrace.core.ui.components.CommonJsonShimmer
import com.apptrace.core.ui.components.CommonJsonTreeView
import com.apptrace.core.ui.components.rememberAsyncJsonState
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.DbStoreType
import com.apptrace.domain.model.DbTable
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.navigation.PreferenceValueDetailRoute
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import java.util.Locale

private val rowPrettyJson = Json { prettyPrint = true }

private fun rowToJson(row: Map<String, String?>): String = runCatching {
    val obj = buildJsonObject {
        row.forEach { (k, v) -> put(key = k, element = JsonPrimitive(value = v)) }
    }
    rowPrettyJson.encodeToString(serializer = kotlinx.serialization.json.JsonObject.serializer(), value = obj)
}.getOrDefault(defaultValue = row.toString())

private fun inferValueType(raw: String?): String = when {
    raw == null -> "Null"
    raw.equals(other = "true", ignoreCase = true) || raw.equals(other = "false", ignoreCase = true) -> "Boolean"
    raw.toLongOrNull() != null -> "Long"
    raw.toDoubleOrNull() != null -> "Double"
    else -> "String"
}

/**
 * Full-screen expanded detail view for a local DB table or SharedPreferences/DataStore entry,
 * matching HTML 21 (`Local DB Table Expanded View`) and HTML 22 (`Preferences Expanded View`).
 */
@Composable
fun DbTableDetailScreen(
    table: DbTable,
    isPreference: Boolean,
    palette: AppTracePalette,
    onBack: () -> Unit,
    onIntent: (InspectorIntent) -> Unit,
) {
    var searchVisible by remember { mutableStateOf(value = false) }
    var searchQuery by remember { mutableStateOf(value = "") }
    LaunchedEffect(key1 = searchVisible) {
        if (!searchVisible && searchQuery.isNotEmpty()) {
            searchQuery = ""
        }
    }
    var expandedIndex by remember(key1 = table.name) { mutableIntStateOf(value = 0) }
    var visibleCount by remember(key1 = table.name) {
        mutableIntStateOf(value = AppTraceConstants.DEFAULT_PAGE_SIZE)
    }

    val filteredRows = remember(key1 = table.rows, key2 = searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) table.rows
        else table.rows.filter { row ->
            row.any { (k, v) ->
                k.containsIgnoreCase(other = q) || (v?.containsIgnoreCase(other = q) == true)
            }
        }
    }
    val columns = remember(key1 = table) { table.effectiveColumns }
    val dividerColor = palette.outlineVariant.copy(alpha = 0.6f)
    val subtitle = if (isPreference) {
        "${table.type.name} • ${table.rows.size} keys"
    } else {
        "${table.type.name} • ${table.rows.size} rows"
    }

    val headerIconTint = if (palette.isDark) palette.onSurface else palette.onPrimary
    CommonScaffold(
        title = table.name,
        subtitle = subtitle,
        palette = palette,
        onBackClick = onBack,
        actions = {
            IconButton(
                onClick = {
                    val next = !searchVisible
                    searchVisible = next
                    if (!next) {
                        searchQuery = ""
                    }
                },
            ) {
                Icon(
                    imageVector = if (searchVisible) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = if (searchVisible) "Close search" else "Search",
                    tint = headerIconTint,
                    modifier = Modifier.size(size = 20.dp),
                )
            }
            if (!isPreference) {
                IconButton(
                    onClick = {
                        onIntent(
                            InspectorIntent.CopyText(
                                label = table.name,
                                text = table.toPrettyJson(),
                            ),
                        )
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copy JSON",
                        tint = headerIconTint,
                        modifier = Modifier.size(size = 20.dp),
                    )
                }
            }
        },
        headerBottomContent = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (searchVisible) {
                    CommonSearchField(
                        value = searchQuery,
                        onValueChange = { query -> searchQuery = query },
                        placeholder = if (isPreference) "Search keys or values..." else "Filter rows...",
                        palette = palette,
                        autoFocus = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(color = palette.surfaceContainerLow)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = if (isPreference) {
                            stringResource(id = R.string.apptrace_db_tap_key_hint)
                        } else {
                            stringResource(id = R.string.apptrace_db_tap_row_hint)
                        },
                        fontFamily = FontFamily.Default,
                        fontSize = 12.sp,
                        color = palette.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(weight = 1f)
                            .padding(end = 8.dp),
                    )
                    Text(
                        text = if (isPreference) {
                            if (table.type == DbStoreType.DATA_STORE) "DS" else "XML"
                        } else {
                            "${columns.size} cols"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                    )
                }
                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
            }
        },
    ) { innerPadding ->
        val listState = rememberLazyListState()
        val pageRows = remember(key1 = filteredRows, key2 = visibleCount) {
            filteredRows.take(n = visibleCount)
        }
        val shouldLoadMore by remember(key1 = listState, key2 = pageRows.size, key3 = filteredRows.size) {
            derivedStateOf {
                val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                pageRows.size < filteredRows.size && lastVisible >= pageRows.size - 3
            }
        }
        LaunchedEffect(key1 = shouldLoadMore) {
            if (shouldLoadMore) {
                visibleCount += AppTraceConstants.DEFAULT_PAGE_SIZE
            }
        }

        if (filteredRows.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(color = palette.surface)
                    .padding(paddingValues = innerPadding)
                    .padding(all = 24.dp),
            ) {
                CommonEmptyState(
                    icon = Icons.Rounded.Storage,
                    title = if (searchQuery.isNotBlank()) {
                        if (isPreference) "No matching keys" else "No matching rows"
                    } else {
                        if (isPreference) "No keys stored" else "No rows in table"
                    },
                    subtitle = if (searchQuery.isNotBlank()) {
                        "Try clearing your search filter."
                    } else {
                        "This ${if (isPreference) "preference store" else "table"} is currently empty."
                    },
                    palette = palette,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
        CommonScrollJumpBox(
            listState = listState,
            palette = palette,
            modifier = Modifier
                .background(color = palette.surface)
                .padding(paddingValues = innerPadding),
        ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(all = 0.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            if (isPreference) {
                itemsIndexed(
                    items = pageRows,
                    key = { index, row -> "pref_${index}_${row["key"] ?: index}" },
                ) { index, row ->
                    val prefKey = row["key"] ?: columns.firstOrNull()?.let { row[it] } ?: "key_$index"
                    val prefValue = row["value"] ?: columns.getOrNull(index = 1)?.let { row[it] }.orEmpty()
                    val valueType = inferValueType(raw = prefValue)
                    val isExpanded = index == expandedIndex

                    PreferenceDetailRow(
                        prefKey = prefKey,
                        prefValue = prefValue,
                        valueType = valueType,
                        expanded = isExpanded,
                        palette = palette,
                        onToggleExpand = {
                            expandedIndex = if (isExpanded) -1 else index
                        },
                        onCopy = {
                            onIntent(
                                InspectorIntent.CopyText(
                                    label = prefKey,
                                    text = prefValue,
                                ),
                            )
                        },
                        onOpenDetails = {
                            onIntent(
                                InspectorIntent.PushRoute(
                                    route = PreferenceValueDetailRoute(
                                        storeName = table.name,
                                        prefKey = prefKey,
                                        prefValue = prefValue,
                                        valueType = valueType,
                                    ),
                                ),
                            )
                        },
                    )
                    HorizontalDivider(thickness = 1.dp, color = dividerColor)
                }
            } else {
                itemsIndexed(
                    items = pageRows,
                    key = { index, _ -> "row_$index" },
                ) { index, row ->
                    val isExpanded = index == expandedIndex
                    DbRowAccordionItem(
                        rowIndex = index,
                        columns = columns,
                        row = row,
                        expanded = isExpanded,
                        palette = palette,
                        onToggleExpand = {
                            expandedIndex = if (isExpanded) -1 else index
                        },
                        onCopyJson = {
                            onIntent(
                                InspectorIntent.CopyText(
                                    label = "${table.name} #${index + 1}",
                                    text = rowToJson(row = row),
                                ),
                            )
                        },
                    )
                    HorizontalDivider(thickness = 1.dp, color = dividerColor)
                }
            }
        }
        }
        }
    }
}

@Composable
private fun DbRowAccordionItem(
    rowIndex: Int,
    columns: List<String>,
    row: Map<String, String?>,
    expanded: Boolean,
    palette: AppTracePalette,
    onToggleExpand: () -> Unit,
    onCopyJson: () -> Unit,
) {
    val primaryCol = columns.firstOrNull()
    val primaryValue = primaryCol?.let { row[it] }.orEmpty().ifEmpty { "—" }

    if (expanded) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(color = palette.surfaceContainerLow.copy(alpha = 0.6f))
                .clickable { onToggleExpand() }
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier.weight(weight = 1f),
                ) {
                    Text(
                        text = "#${rowIndex + 1}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = palette.primary,
                    )
                    Text(
                        text = primaryValue,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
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

            Column(verticalArrangement = Arrangement.spacedBy(space = 4.dp)) {
                columns.forEach { col ->
                    val rawVal = row[col]
                    val valueColor = when {
                        rawVal == null -> palette.onSurfaceVariant
                        rawVal.equals(other = "true", ignoreCase = true) || rawVal == "1" -> palette.success
                        rawVal.toLongOrNull() != null -> palette.warning
                        else -> palette.primary
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = col,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = palette.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .width(width = 112.dp)
                                .padding(end = 12.dp),
                        )
                        Box(
                            modifier = Modifier
                                .weight(weight = 1f)
                                .heightIn(max = 180.dp)
                                .verticalScroll(state = rememberScrollState()),
                        ) {
                            SelectionContainer {
                                Text(
                                    text = rawVal ?: "null",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    color = valueColor,
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = palette.outlineVariant.copy(alpha = 0.6f),
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                TextButton(
                    onClick = onCopyJson,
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
                        text = "Copy JSON",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                    )
                }
                Text(
                    text = "Collapse",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onSurfaceVariant,
                )
            }
        }
    } else {
        val summary = columns
            .drop(n = 1)
            .take(n = 3)
            .joinToString(separator = " • ") { col -> "$col ${row[col] ?: "null"}" }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggleExpand() }
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(space = 2.dp),
                modifier = Modifier
                    .weight(weight = 1f)
                    .padding(end = 12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                ) {
                    Text(
                        text = "#${rowIndex + 1}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = palette.onSurfaceVariant,
                    )
                    Text(
                        text = primaryValue,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (summary.isNotEmpty()) {
                    Text(
                        text = summary,
                        fontSize = 12.sp,
                        color = palette.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text(
                text = "Expand",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.primary,
            )
        }
    }
}

@Composable
private fun PreferenceDetailRow(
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
        var showTree by remember(key1 = prefKey, key2 = prefValue) {
            mutableStateOf(value = true)
        }
        val collapsedNodes = remember(key1 = prefKey, key2 = prefValue) {
            mutableStateMapOf<String, Boolean>()
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(space = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(color = palette.surfaceContainerLow.copy(alpha = 0.6f))
                .clickable { onToggleExpand() }
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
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
                    .heightIn(max = 260.dp),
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
                    checked = prefValue.equals(other = "true", ignoreCase = true),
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

private val previewLocalTable = DbTable(
    name = "user_sessions",
    type = DbStoreType.ROOM,
    columns = listOf("id", "userId", "tokenExpiry", "partnerType", "isMigrated"),
    rows = listOf(
        mapOf("id" to "1", "userId" to "BD20008376", "tokenExpiry" to "1798017600", "partnerType" to "RET", "isMigrated" to "1"),
        mapOf("id" to "2", "userId" to "BD20004190", "tokenExpiry" to "1797992400", "partnerType" to "RET", "isMigrated" to "1"),
        mapOf("id" to "3", "userId" to "BD10009211", "tokenExpiry" to "1797951000", "partnerType" to "DIST", "isMigrated" to "0"),
    ),
    updatedAtMillis = 0L,
)

private val previewPrefsTable = DbTable(
    name = "cockpit_prefs.xml",
    type = DbStoreType.SHARED_PREFS,
    columns = listOf("key", "value"),
    rows = listOf(
        mapOf("key" to "cached_auth_jwt", "value" to "eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJCRDIwMDA4Mzc2In0.k9vX2mP8qL4wN7rT1yZ6"),
        mapOf("key" to "user_id", "value" to "BD20008376"),
        mapOf("key" to "is_migrated", "value" to "true"),
        mapOf("key" to "last_sync_epoch", "value" to "1798014105"),
    ),
    updatedAtMillis = 0L,
)

@Preview(name = "DbTableDetail — Local DB Light", showBackground = true, widthDp = 390, heightDp = 760)
@Composable
private fun DbTableDetailLocalLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        DbTableDetailScreen(
            table = previewLocalTable,
            isPreference = false,
            palette = LocalAppTracePalette.current,
            onBack = {},
            onIntent = {},
        )
    }
}

@Preview(name = "DbTableDetail — Prefs Dark", showBackground = true, widthDp = 390, heightDp = 760)
@Composable
private fun DbTableDetailPrefsDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        DbTableDetailScreen(
            table = previewPrefsTable,
            isPreference = true,
            palette = LocalAppTracePalette.current,
            onBack = {},
            onIntent = {},
        )
    }
}
