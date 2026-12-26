package com.apptrace.core.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.core.ui.theme.SyncSystemBarIcons
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Reusable top-level Scaffold matching the AppTrace Minimal (Chucker-style) shell:
 * - Light mode: solid primary (`#004CCD`) header with white text/icons.
 * - Dark mode: surface (`#191B24`) header with `#E1E1EE` text and hairline divider.
 * - Optional [headerBottomContent] slot for seamless underline tab bars or inline drawers.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommonScaffold(
    title: String,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    titleLeading: (@Composable () -> Unit)? = null,
    titleBadge: (@Composable () -> Unit)? = null,
    subtitleLeading: (@Composable () -> Unit)? = null,
    onBackClick: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    headerBottomContent: (@Composable () -> Unit)? = null,
    bottomBar: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val headerBg = if (palette.isDark) palette.surface else palette.primary
    val headerFg = if (palette.isDark) palette.onSurface else palette.onPrimary
    val headerSubFg = if (palette.isDark) palette.onSurfaceVariant else palette.onPrimary.copy(alpha = 0.85f)

    SyncSystemBarIcons(
        statusBarBackground = headerBg,
        navigationBarBackground = palette.surface,
    )

    Scaffold(
        modifier = modifier,
        containerColor = palette.surface,
        topBar = {
            DisableSelection {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(color = headerBg),
                ) {
                TopAppBar(
                    windowInsets = WindowInsets.statusBars,
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = headerBg,
                        titleContentColor = headerFg,
                        navigationIconContentColor = headerFg,
                        actionIconContentColor = headerFg,
                    ),
                    navigationIcon = {
                        if (onBackClick != null) {
                            IconButton(onClick = onBackClick) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(id = R.string.apptrace_action_back),
                                    tint = headerFg,
                                )
                            }
                        }
                    },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
                        ) {
                            if (titleLeading != null) {
                                titleLeading()
                            }
                            Column(modifier = Modifier.weight(weight = 1f, fill = false)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                ) {
                                    Text(
                                        text = title,
                                        fontWeight = if (onBackClick != null) FontWeight.SemiBold else FontWeight.Bold,
                                        fontSize = if (onBackClick != null) 14.sp else 20.sp,
                                        lineHeight = if (onBackClick != null) 18.sp else 24.sp,
                                        color = headerFg,
                                        maxLines = if (onBackClick != null) 2 else 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(weight = 1f, fill = false),
                                    )
                                    if (titleBadge != null) {
                                        titleBadge()
                                    }
                                }
                                if (!subtitle.isNullOrBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                                    ) {
                                        if (subtitleLeading != null) {
                                            subtitleLeading()
                                        }
                                        Text(
                                            text = subtitle,
                                            fontSize = 12.sp,
                                            color = headerSubFg,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    },
                    actions = actions,
                )
                if (headerBottomContent != null) {
                    headerBottomContent()
                }
                if (palette.isDark) {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = palette.outlineVariant,
                    )
                }
                }
            }
        },
        bottomBar = { DisableSelection { bottomBar() } },
        content = content,
    )
}

@Preview(name = "CommonScaffold — Light", showBackground = true, widthDp = 390, heightDp = 240)
@Composable
private fun CommonScaffoldLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CommonScaffold(
            title = "AppTrace",
            subtitle = "Inspector",
            palette = LocalAppTracePalette.current,
            onBackClick = {},
        ) { }
    }
}
