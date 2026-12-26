package com.apptrace.feature.db.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.extensions.animateScrollToCenter
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.DbStoreType
import com.apptrace.domain.model.DbTable
import kotlinx.coroutines.launch

@Composable
fun DatabaseTableChipRow(
    tables: List<DbTable>,
    selectedIndex: Int,
    listState: LazyListState,
    palette: AppTracePalette,
    onSelectIndex: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()

    LazyRow(
        state = listState,
        horizontalArrangement = Arrangement.spacedBy(space = 10.dp),
        modifier = modifier,
    ) {
        itemsIndexed(items = tables) { idx, table ->
            val active = selectedIndex == idx
            Surface(
                shape = CircleShape,
                color = if (active) palette.primary else palette.surface,
                border = if (active) null else BorderStroke(width = 1.dp, color = palette.outlineVariant),
                modifier = Modifier
                    .clip(shape = CircleShape)
                    .clickable {
                        onSelectIndex(idx)
                        scope.launch {
                            listState.animateScrollToCenter(index = idx)
                        }
                    },
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    if (table.sensitive) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (active) palette.onPrimary else palette.warning,
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .size(size = 14.dp),
                        )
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
}

private val previewTables = listOf(
    DbTable(
        name = "users",
        type = DbStoreType.ROOM,
        columns = listOf("id", "name"),
        rows = listOf(mapOf("id" to "1", "name" to "Amina")),
        updatedAtMillis = 0L,
    ),
    DbTable(
        name = "auth_prefs",
        type = DbStoreType.SECURE_STORAGE,
        columns = listOf("key", "value"),
        rows = listOf(mapOf("key" to "token", "value" to "secret")),
        sensitive = true,
        updatedAtMillis = 0L,
    ),
)

@Preview(name = "DatabaseTableChipRow — Light", showBackground = true, widthDp = 390)
@Composable
private fun DatabaseTableChipRowLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        DatabaseTableChipRow(
            tables = previewTables,
            selectedIndex = 0,
            listState = rememberLazyListState(),
            palette = LocalAppTracePalette.current,
            onSelectIndex = {},
        )
    }
}

@Preview(name = "DatabaseTableChipRow — Dark", showBackground = true, widthDp = 390)
@Composable
private fun DatabaseTableChipRowDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        DatabaseTableChipRow(
            tables = previewTables,
            selectedIndex = 1,
            listState = rememberLazyListState(),
            palette = LocalAppTracePalette.current,
            onSelectIndex = {},
        )
    }
}
