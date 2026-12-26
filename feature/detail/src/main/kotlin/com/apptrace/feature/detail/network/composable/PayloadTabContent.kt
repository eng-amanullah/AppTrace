package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.inspector.mvi.InspectorIntent

/**
 * Minimal Request / Response tab content for embedding inside a parent [LazyColumn].
 */
fun LazyListScope.payloadTabContent(
    label: String,
    headers: Map<String, String>,
    body: String?,
    error: String?,
    searchQuery: String,
    palette: AppTracePalette,
    onIntent: (intent: InspectorIntent) -> Unit,
    onNavigateToTab: ((tabIndex: Int) -> Unit)? = null,
    rawVisibleCharCount: Int = 6_000,
    onRawPaginationChange: ((shown: Int, total: Int) -> Unit)? = null,
    activeMatchIndex: Int = 0,
    matchNavNonce: Int = 0,
    modifier: Modifier = Modifier,
) {
    if (!error.isNullOrBlank()) {
        item(key = "${label}_error") {
            PayloadErrorBanner(
                error = error,
                palette = palette,
                modifier = modifier,
            )
        }
    }

    item(key = "${label}_headers") {
        MinimalHeadersSection(
            label = label,
            headers = headers,
            searchQuery = searchQuery,
            collapsible = true,
            defaultExpanded = body.isNullOrBlank(),
            palette = palette,
            onCopySingle = { k, v ->
                onIntent(InspectorIntent.CopyText(label = k, text = v))
            },
        )
    }

    item(key = "${label}_body") {
        MinimalBodySection(
            label = label,
            rawBody = body,
            searchQuery = searchQuery,
            palette = palette,
            onCopy = { text ->
                onIntent(InspectorIntent.CopyText(label = "$label Body", text = text))
            },
            onNavigateToTab = onNavigateToTab,
            rawVisibleCharCount = rawVisibleCharCount,
            onRawPaginationChange = onRawPaginationChange,
            activeMatchIndex = activeMatchIndex,
            matchNavNonce = matchNavNonce,
        )
    }
}

@Preview(name = "Request — Headers & Body (Light)", showBackground = true, widthDp = 390, heightDp = 520)
@Composable
private fun RequestHeadersAndBodyLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val palette = LocalAppTracePalette.current
        LazyColumn(
            contentPadding = PaddingValues(all = 16.dp),
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
        ) {
            payloadTabContent(
                label = "Request",
                headers = mapOf(
                    "Authorization" to "Bearer eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9.very-long-sample-token-value-1234567890",
                    "X-Transaction-ID" to "46628681830876872",
                    "X-App-Version" to "5.0.23-stage",
                ),
                body = """{"appVersion":"5.0.23-stage","channel":{"id":"376a7dab"}}""",
                error = null,
                searchQuery = "",
                palette = palette,
                onIntent = {},
                onNavigateToTab = {},
            )
        }
    }
}

@Preview(name = "Response — Headers & Body (Dark)", showBackground = true, widthDp = 390, heightDp = 520)
@Composable
private fun ResponseHeadersAndBodyDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        val palette = LocalAppTracePalette.current
        LazyColumn(
            contentPadding = PaddingValues(all = 16.dp),
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
        ) {
            payloadTabContent(
                label = "Response",
                headers = mapOf(
                    "Content-Type" to "application/json;charset=UTF-8",
                    "Cache-Control" to "no-cache, no-store",
                ),
                body = """{"status":true,"totalCount":2,"items":[{"id":"POQ-1","price":499},{"id":"POQ-2","price":149}]}""",
                error = null,
                searchQuery = "",
                palette = palette,
                onIntent = {},
                onNavigateToTab = {},
            )
        }
    }
}

@Preview(name = "Response — Error State (Light)", showBackground = true, widthDp = 390, heightDp = 460)
@Composable
private fun ResponseErrorLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val palette = LocalAppTracePalette.current
        LazyColumn(
            contentPadding = PaddingValues(all = 16.dp),
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
        ) {
            payloadTabContent(
                label = "Response",
                headers = emptyMap(),
                body = null,
                error = "java.net.SocketTimeoutException: timeout",
                searchQuery = "",
                palette = palette,
                onIntent = {},
                onNavigateToTab = {},
            )
        }
    }
}
