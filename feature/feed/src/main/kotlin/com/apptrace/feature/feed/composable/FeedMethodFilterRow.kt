package com.apptrace.feature.feed.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.extensions.animateScrollToCenter
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.inspector.mvi.InspectorState
import kotlinx.coroutines.launch

@Composable
fun FeedMethodFilterRow(
    methods: List<String>,
    activeMethod: String,
    listState: LazyListState,
    palette: AppTracePalette,
    methodCount: (String) -> Int,
    onSelectMethod: (method: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()

    DisableSelection {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(color = palette.surface)
        ) {
            LazyRow(
                state = listState,
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                modifier = modifier,
            ) {
                itemsIndexed(items = methods) { idx, method ->
                    val count = methodCount(method)
                    val active = activeMethod == method
                    val color = palette.methodColor(method = method)
                    val label = if (method == "ALL") {
                        "${stringResource(id = R.string.apptrace_filter_all)} ($count)"
                    } else {
                        "$method ($count)"
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (active) color.copy(alpha = if (palette.isDark) 0.24f else 0.14f) else palette.surface,
                        border = BorderStroke(
                            width = if (active) 1.3.dp else 1.dp,
                            color = if (active) color else palette.outlineVariant,
                        ),
                        modifier = Modifier
                            .clip(shape = CircleShape)
                            .clickable {
                                onSelectMethod(method)
                                scope.launch {
                                    listState.animateScrollToCenter(index = idx)
                                }
                            },
                    ) {
                        Text(
                            text = label,
                            color = if (active) color else palette.onSurfaceVariant,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier
                    .padding(top = 8.dp),
                color = palette.outlineVariant.copy(alpha = 0.5f)
            )
        }
    }
}

@Preview(name = "FeedMethodFilterRow — Light", showBackground = true, widthDp = 390)
@Composable
private fun FeedMethodFilterRowLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        FeedMethodFilterRow(
            methods = InspectorState.HTTP_METHODS,
            activeMethod = "GET",
            listState = rememberLazyListState(),
            palette = LocalAppTracePalette.current,
            methodCount = { if (it == "ALL") 12 else 4 },
            onSelectMethod = {},
        )
    }
}

@Preview(name = "FeedMethodFilterRow — Dark", showBackground = true, widthDp = 390)
@Composable
private fun FeedMethodFilterRowDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        FeedMethodFilterRow(
            methods = InspectorState.HTTP_METHODS,
            activeMethod = "POST",
            listState = rememberLazyListState(),
            palette = LocalAppTracePalette.current,
            methodCount = { if (it == "ALL") 12 else 4 },
            onSelectMethod = {},
        )
    }
}
