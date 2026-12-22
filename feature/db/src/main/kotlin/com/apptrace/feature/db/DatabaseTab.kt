package com.apptrace.feature.db

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.domain.model.DbStoreType
import com.apptrace.domain.model.DbTable
import com.apptrace.core.ui.R
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.mvi.InspectorState
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTone
import com.apptrace.core.ui.components.AppTraceToneBadge
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.common.CommonSearchField
import kotlinx.coroutines.launch

/**
 * Standalone Local DB Inspector tab module (`:feature-db`).
 * Supports per-table swipe navigation, search, sensitive masking, copy JSON, and clear.
 */
@Composable
fun DatabaseTab(
    state: InspectorState,
    palette: AppTracePalette,
    onIntent: (InspectorIntent) -> Unit,
) {
    val tables = state.dbTables
    if (tables.isEmpty()) {
        CommonEmptyState(
            icon = Icons.Rounded.Storage,
            title = stringResource(R.string.apptrace_no_db_tables),
            subtitle = "Call AppTrace.registerDbTable(...) with snapshots from Room, SQLite, DataStore, SharedPreferences, or custom stores.",
            palette = palette,
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background),
        )
        return
    }

    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { tables.size })

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                itemsIndexed(tables) { idx, table ->
                    val active = pagerState.currentPage == idx
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (active) palette.primary else palette.surface,
                        border = if (active) null else BorderStroke(1.dp, palette.outlineVariant),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { scope.launch { pagerState.animateScrollToPage(idx) } },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            if (table.sensitive) {
                                Icon(
                                    Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = if (active) palette.onPrimary else palette.warning,
                                    modifier = Modifier.size(13.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                            }
                            Text(
                                text = "${table.name} (${table.rowCount})",
                                color = if (active) palette.onPrimary else palette.onSurfaceVariant,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            CommonSearchField(
                value = state.dbSearch,
                onValueChange = { onIntent(InspectorIntent.UpdateDbSearch(it)) },
                placeholder = stringResource(R.string.apptrace_search_db_hint),
                palette = palette,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) { pageIndex ->
            val table = tables[pageIndex]
            val revealed = table.name in state.revealedTables
            val isMasked = table.sensitive && !revealed
            val q = state.dbSearch.trim().lowercase()
            val rows = if (q.isEmpty()) table.rows else table.rows.filter { row ->
                row.any { (k, v) -> k.contains(q, true) || (v?.contains(q, true) == true) }
            }
            DbTableCard(
                table = table,
                rows = rows,
                isMasked = isMasked,
                palette = palette,
                onToggleReveal = { onIntent(InspectorIntent.ToggleDbReveal(table.name)) },
                onCopyJson = { onIntent(InspectorIntent.CopyText(table.name, table.toPrettyJson())) },
                onClear = { onIntent(InspectorIntent.ClearDbTable(table.name)) },
            )
        }
    }
}

@Composable
private fun DbTableCard(
    table: DbTable,
    rows: List<Map<String, String?>>,
    isMasked: Boolean,
    palette: AppTracePalette,
    onToggleReveal: () -> Unit,
    onCopyJson: () -> Unit,
    onClear: () -> Unit,
) {
    val tone = when (table.type) {
        DbStoreType.SECURE_STORAGE, DbStoreType.KEYCHAIN -> AppTraceTone.ERROR
        DbStoreType.SHARED_PREFS, DbStoreType.DATA_STORE, DbStoreType.USER_DEFAULTS,
        DbStoreType.LOCAL_STORAGE, DbStoreType.SESSION_STORAGE -> AppTraceTone.SUCCESS
        DbStoreType.HIVE, DbStoreType.ISAR, DbStoreType.OBJECT_BOX,
        DbStoreType.COOKIES, DbStoreType.CACHE_STORAGE -> AppTraceTone.WARNING
        else -> AppTraceTone.INFO
    }
    val columns = table.effectiveColumns

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp),
                    ) {
                        AppTraceToneBadge(table.type.label, tone, palette)
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(table.name, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold, color = palette.onSurface)
                            Text(
                                "${rows.size} row${if (rows.size == 1) "" else "s"} · ${AppTraceFormat.time(table.updatedAtMillis)}",
                                fontSize = 11.sp,
                                color = palette.onSurfaceVariant,
                            )
                        }
                    }
                    HorizontalDivider(color = palette.outlineVariant)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        if (table.sensitive) {
                            TextButton(onClick = onToggleReveal) {
                                Icon(
                                    if (isMasked) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                    contentDescription = null,
                                    tint = palette.warning,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    if (isMasked) stringResource(R.string.apptrace_reveal) else stringResource(R.string.apptrace_hide),
                                    color = palette.warning,
                                    fontSize = 12.sp,
                                )
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = onCopyJson) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = palette.primary, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.apptrace_copy_json), color = palette.primary, fontSize = 12.sp)
                        }
                        TextButton(onClick = onClear) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = palette.error, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.apptrace_clear), color = palette.error, fontSize = 12.sp)
                        }
                    }

                    if (rows.isEmpty() || columns.isEmpty()) {
                        Text(
                            "Table is empty.",
                            fontSize = 12.sp,
                            color = palette.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(12.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .background(palette.surfaceContainerLow)
                                    .padding(vertical = 8.dp),
                            ) {
                                columns.forEach { col ->
                                    Text(
                                        text = col,
                                        color = palette.primary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        modifier = Modifier
                                            .width(120.dp)
                                            .padding(horizontal = 8.dp),
                                    )
                                }
                            }
                            rows.forEach { row ->
                                HorizontalDivider(color = palette.outlineVariant.copy(alpha = 0.5f))
                                Row(modifier = Modifier.padding(vertical = 8.dp)) {
                                    columns.forEach { col ->
                                        Text(
                                            text = if (isMasked) "••••••" else (row[col] ?: "null"),
                                            color = if (isMasked) palette.warning else palette.onSurface,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            modifier = Modifier
                                                .width(120.dp)
                                                .padding(horizontal = 8.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "Database Tab — Light", showBackground = true, widthDp = 412, heightDp = 700)
@Composable
private fun DatabaseTabLightPreview() {
    val state = com.apptrace.feature.inspector.ui.PreviewSampleData.state(com.apptrace.domain.model.AppTraceThemeMode.LIGHT, activeHubTab = 2)
    com.apptrace.core.ui.theme.AppTraceTheme(themeMode = com.apptrace.domain.model.AppTraceThemeMode.LIGHT) {
        DatabaseTab(state = state, palette = com.apptrace.core.ui.theme.LocalAppTracePalette.current, onIntent = {})
    }
}

@Preview(name = "Database Tab — Dark", showBackground = true, widthDp = 412, heightDp = 700)
@Composable
private fun DatabaseTabDarkPreview() {
    val state = com.apptrace.feature.inspector.ui.PreviewSampleData.state(com.apptrace.domain.model.AppTraceThemeMode.DARK, activeHubTab = 2)
    com.apptrace.core.ui.theme.AppTraceTheme(themeMode = com.apptrace.domain.model.AppTraceThemeMode.DARK) {
        DatabaseTab(state = state, palette = com.apptrace.core.ui.theme.LocalAppTracePalette.current, onIntent = {})
    }
}
