package com.apptrace.profiler.ui

import android.os.Debug
import android.view.Choreographer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.profiler.composable.ProfilerMetricCard
import kotlinx.coroutines.delay

@Composable
fun ProfilerScreen(palette: AppTracePalette) {
    var fps by remember { mutableIntStateOf(value = 60) }
    var droppedFrames by remember { mutableIntStateOf(value = 0) }
    var jvmUsedMb by remember { mutableLongStateOf(value = 0L) }
    var jvmMaxMb by remember { mutableLongStateOf(value = 0L) }
    var nativeHeapMb by remember { mutableLongStateOf(value = 0L) }
    var threadCount by remember { mutableIntStateOf(value = 0) }

    DisposableEffect(key1 = Unit) {
        val choreographer = Choreographer.getInstance()
        var lastFrameNanos = 0L
        var frameCount = 0
        var windowStartNanos = 0L
        val callback = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (lastFrameNanos != 0L) {
                    val deltaMs = (frameTimeNanos - lastFrameNanos) / 1_000_000L
                    if (deltaMs > 20L) {
                        droppedFrames += 1
                    }
                }
                lastFrameNanos = frameTimeNanos
                if (windowStartNanos == 0L) windowStartNanos = frameTimeNanos
                frameCount += 1
                val elapsedNs = frameTimeNanos - windowStartNanos
                if (elapsedNs >= 1_000_000_000L) {
                    fps = frameCount
                    frameCount = 0
                    windowStartNanos = frameTimeNanos
                }
                choreographer.postFrameCallback(this)
            }
        }
        choreographer.postFrameCallback(callback)
        onDispose { choreographer.removeFrameCallback(callback) }
    }

    LaunchedEffect(key1 = Unit) {
        while (true) {
            val rt = Runtime.getRuntime()
            jvmUsedMb = (rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L)
            jvmMaxMb = rt.maxMemory() / (1024L * 1024L)
            nativeHeapMb = Debug.getNativeHeapAllocatedSize() / (1024L * 1024L)
            threadCount = Thread.activeCount()
            delay(timeMillis = 1_000L)
        }
    }

    ProfilerContent(
        fps = fps,
        droppedFrames = droppedFrames,
        jvmUsedMb = jvmUsedMb,
        jvmMaxMb = jvmMaxMb,
        nativeHeapMb = nativeHeapMb,
        threadCount = threadCount,
        palette = palette,
        onResetJank = { droppedFrames = 0 },
    )
}

@Composable
fun ProfilerContent(
    fps: Int,
    droppedFrames: Int,
    jvmUsedMb: Long,
    jvmMaxMb: Long,
    nativeHeapMb: Long,
    threadCount: Int,
    palette: AppTracePalette,
    onResetJank: () -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(all = 16.dp),
        verticalArrangement = Arrangement.spacedBy(space = 12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "profiler_metrics") {
            Column(verticalArrangement = Arrangement.spacedBy(space = 12.dp)) {
                ProfilerMetricCard(
                    label = "Frame Rate",
                    value = "$fps FPS",
                    subtitle = "$droppedFrames slow frames (>20 ms) this session",
                    valueColor = when {
                        fps >= 50 -> palette.success
                        fps >= 30 -> palette.warning
                        else -> palette.error
                    },
                    palette = palette,
                )
                ProfilerMetricCard(
                    label = "JVM Heap Memory",
                    value = "$jvmUsedMb MB / $jvmMaxMb MB",
                    subtitle = "Managed Kotlin/Java allocations",
                    valueColor = palette.primary,
                    palette = palette,
                )
                ProfilerMetricCard(
                    label = "Native Heap Memory",
                    value = "$nativeHeapMb MB",
                    subtitle = "Bitmaps, graphics, and NDK allocations",
                    valueColor = palette.onSurface,
                    palette = palette,
                )
                ProfilerMetricCard(
                    label = "Active Threads",
                    value = "$threadCount threads",
                    subtitle = "Live threads inside this app process",
                    valueColor = palette.onSurface,
                    palette = palette,
                )
                HorizontalDivider(
                    thickness = 1.dp,
                    color = palette.outlineVariant.copy(alpha = 0.6f),
                )
                TextButton(
                    onClick = onResetJank,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "Reset Jank Counter",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                    )
                }
            }
        }
    }
}

@Preview(name = "ProfilerContent — Light", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun ProfilerContentLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        ProfilerContent(
            fps = 60,
            droppedFrames = 2,
            jvmUsedMb = 114L,
            jvmMaxMb = 512L,
            nativeHeapMb = 68L,
            threadCount = 24,
            palette = LocalAppTracePalette.current,
            onResetJank = {},
        )
    }
}

@Preview(name = "ProfilerContent — Dark", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun ProfilerContentDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        ProfilerContent(
            fps = 42,
            droppedFrames = 14,
            jvmUsedMb = 248L,
            jvmMaxMb = 512L,
            nativeHeapMb = 120L,
            threadCount = 31,
            palette = LocalAppTracePalette.current,
            onResetJank = {},
        )
    }
}
