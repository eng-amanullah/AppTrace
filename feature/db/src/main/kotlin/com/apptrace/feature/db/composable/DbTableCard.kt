package com.apptrace.feature.db.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonScrollJumpBox
import com.apptrace.core.ui.components.AppTraceToneBadge
import com.apptrace.core.ui.extensions.labelResId
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.AppTraceTone
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.DbStoreType
import com.apptrace.domain.model.DbTable

@Composable
fun DbTableCard(
    table: DbTable,
    rows: List<Map<String, String?>>,
    isMasked: Boolean,
    palette: AppTracePalette,
    onToggleReveal: () -> Unit,
    onCopyJson: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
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
    var visibleRowsCount by remember(key1 = table.name, key2 = rows.size) {
        mutableIntStateOf(value = AppTraceConstants.DEFAULT_PAGE_SIZE)
    }
    val pagedRows = remember(key1 = rows, key2 = visibleRowsCount) {
        rows.take(n = visibleRowsCount)
    }
    val remainingRows = (rows.size - pagedRows.size).coerceAtLeast(minimumValue = 0)

    val listState = rememberLazyListState()
    CommonScrollJumpBox(
        listState = listState,
        palette = palette,
        modifier = modifier,
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(size = 12.dp),
                    color = palette.surface,
                    border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(all = 12.dp),
                        ) {
                            AppTraceToneBadge(
                                label = stringResource(id = table.type.labelResId()),
                                tone = tone,
                                palette = palette,
                                modifier = Modifier.padding(end = 8.dp),
                            )
                            Column(modifier = Modifier.weight(weight = 1f)) {
                                Text(
                                    text = table.name,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.onSurface,
                                )
                                Text(
                                    text = stringResource(
                                        id = R.string.apptrace_db_row_count_with_updated,
                                        pluralStringResource(
                                            id = R.plurals.apptrace_db_row_count,
                                            count = rows.size,
                                            rows.size,
                                        ),
                                        AppTraceFormat.time(epochMillis = table.updatedAtMillis),
                                    ),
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
                                        imageVector = if (isMasked) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                        contentDescription = null,
                                        tint = palette.warning,
                                        modifier = Modifier
                                            .padding(end = 4.dp)
                                            .size(size = 16.dp),
                                    )
                                    Text(
                                        text = if (isMasked) {
                                            stringResource(id = R.string.apptrace_reveal)
                                        } else {
                                            stringResource(id = R.string.apptrace_hide)
                                        },
                                        color = palette.warning,
                                        fontSize = 12.sp,
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.End,
                                modifier = Modifier.weight(weight = 1f),
                            ) {
                                TextButton(onClick = onCopyJson) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = null,
                                        tint = palette.primary,
                                        modifier = Modifier
                                            .padding(end = 4.dp)
                                            .size(size = 16.dp),
                                    )
                                    Text(
                                        text = stringResource(id = R.string.apptrace_copy_json),
                                        color = palette.primary,
                                        fontSize = 12.sp,
                                    )
                                }
                                TextButton(onClick = onClear) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        tint = palette.error,
                                        modifier = Modifier
                                            .padding(end = 4.dp)
                                            .size(size = 16.dp),
                                    )
                                    Text(
                                        text = stringResource(id = R.string.apptrace_clear),
                                        color = palette.error,
                                        fontSize = 12.sp,
                                    )
                                }
                            }
                        }

                        if (rows.isEmpty() || columns.isEmpty()) {
                            Text(
                                text = stringResource(id = R.string.apptrace_db_table_empty),
                                fontSize = 12.sp,
                                color = palette.onSurfaceVariant,
                                modifier = Modifier.padding(all = 16.dp),
                            )
                        } else {
                            val scrollHorizontally = columns.size > 3
                            val tableContainerModifier = if (scrollHorizontally) {
                                Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(state = rememberScrollState())
                                    .padding(vertical = 12.dp)
                            } else {
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp)
                            }
                            Column(modifier = tableContainerModifier) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(color = palette.surfaceContainerLow)
                                        .padding(vertical = 8.dp),
                                ) {
                                    columns.forEach { col ->
                                        val cellModifier = if (scrollHorizontally) {
                                            Modifier
                                                .width(width = 120.dp)
                                                .padding(horizontal = 8.dp)
                                        } else {
                                            Modifier
                                                .weight(weight = 1f)
                                                .padding(horizontal = 8.dp)
                                        }
                                        Text(
                                            text = col,
                                            color = palette.primary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            modifier = cellModifier,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                                pagedRows.forEach { row ->
                                    HorizontalDivider(color = palette.outlineVariant.copy(alpha = 0.5f))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp),
                                    ) {
                                        columns.forEach { col ->
                                            val cellModifier = if (scrollHorizontally) {
                                                Modifier
                                                    .width(width = 120.dp)
                                                    .padding(horizontal = 8.dp)
                                            } else {
                                                Modifier
                                                    .weight(weight = 1f)
                                                    .padding(horizontal = 8.dp)
                                            }
                                            Text(
                                                text = if (isMasked) AppTraceConstants.REDACTED_PLACEHOLDER else (row[col]
                                                    ?: "null"),
                                                color = if (isMasked) palette.warning else palette.onSurface,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 11.sp,
                                                modifier = cellModifier,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }

                            if (remainingRows > 0) {
                                HorizontalDivider(color = palette.outlineVariant.copy(alpha = 0.5f))
                                TextButton(
                                    onClick = {
                                        visibleRowsCount =
                                            (visibleRowsCount + AppTraceConstants.DEFAULT_PAGE_SIZE).coerceAtMost(
                                                rows.size
                                            )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = pluralStringResource(
                                            id = R.plurals.apptrace_load_more_remaining,
                                            count = remainingRows,
                                            remainingRows,
                                        ),
                                        color = palette.primary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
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

private val previewDbTable = DbTable(
    name = "app.users",
    type = DbStoreType.ROOM,
    columns = listOf("id", "name", "role"),
    rows = listOf(
        mapOf("id" to "1", "name" to "Aman", "role" to "admin"),
        mapOf("id" to "2", "name" to "QA", "role" to "tester"),
    ),
    updatedAtMillis = 1_700_000_000_000L,
)

@Preview(name = "DbTableCard — Light", showBackground = true, widthDp = 390, heightDp = 280)
@Composable
private fun DbTableCardLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        DbTableCard(
            table = previewDbTable,
            rows = previewDbTable.rows,
            isMasked = false,
            palette = LocalAppTracePalette.current,
            onToggleReveal = {},
            onCopyJson = {},
            onClear = {},
        )
    }
}

@Preview(name = "DbTableCard — Dark", showBackground = true, widthDp = 390, heightDp = 280)
@Composable
private fun DbTableCardDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        DbTableCard(
            table = previewDbTable.copy(sensitive = true),
            rows = previewDbTable.rows,
            isMasked = true,
            palette = LocalAppTracePalette.current,
            onToggleReveal = {},
            onCopyJson = {},
            onClear = {},
        )
    }
}
