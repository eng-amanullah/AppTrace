package com.apptrace.core.ui.common

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import kotlinx.coroutines.delay

/**
 * Delays showing shimmer skeletons so fast loads render instantaneously with zero flicker.
 * Shimmer only appears if loading takes longer than [delayMillis].
 */
@Composable
fun rememberDelayedShimmerVisibility(delayMillis: Long = 150L): Boolean {
    var visible by remember { mutableStateOf(value = false) }
    LaunchedEffect(key1 = delayMillis) {
        delay(timeMillis = delayMillis)
        visible = true
    }
    return visible
}

/** Shared pulsing alpha used by all AppTrace loading shimmer skeletons. */
@Composable
fun rememberShimmerColor(
    palette: AppTracePalette,
    label: String = "apptrace_shimmer",
): Color {
    val transition = rememberInfiniteTransition(label = label)
    val alpha by transition.animateFloat(
        initialValue = 0.30f,
        targetValue = 0.78f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "${label}_alpha",
    )
    return palette.outlineVariant.copy(alpha = alpha)
}

/** Skeleton list matching Feed rows (status badge + URL/title + host + timestamp/size). */
@Composable
fun CommonFeedListShimmer(
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
    itemCount: Int = 7,
    delayMillis: Long = 150L,
) {
    if (!rememberDelayedShimmerVisibility(delayMillis = delayMillis)) return
    val barColor = rememberShimmerColor(palette = palette, label = "feed_shimmer")
    val titleFractions = listOf(0.78f, 0.62f, 0.85f, 0.56f, 0.74f, 0.68f, 0.82f)
    val subFractions = listOf(0.42f, 0.35f, 0.48f, 0.38f, 0.44f, 0.32f, 0.46f)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(color = palette.surface),
    ) {
        repeat(times = itemCount) { idx ->
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(width = 48.dp)
                        .height(height = 24.dp)
                        .clip(shape = RoundedCornerShape(size = 6.dp))
                        .background(color = barColor),
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier.weight(weight = 1f),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = titleFractions[idx % titleFractions.size])
                            .height(height = 14.dp)
                            .clip(shape = RoundedCornerShape(size = 4.dp))
                            .background(color = barColor),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = subFractions[idx % subFractions.size])
                            .height(height = 11.dp)
                            .clip(shape = RoundedCornerShape(size = 4.dp))
                            .background(color = barColor),
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(width = 64.dp)
                                .height(height = 10.dp)
                                .clip(shape = RoundedCornerShape(size = 4.dp))
                                .background(color = barColor),
                        )
                        Box(
                            modifier = Modifier
                                .width(width = 44.dp)
                                .height(height = 10.dp)
                                .clip(shape = RoundedCornerShape(size = 4.dp))
                                .background(color = barColor),
                        )
                        Box(
                            modifier = Modifier
                                .width(width = 40.dp)
                                .height(height = 10.dp)
                                .clip(shape = RoundedCornerShape(size = 4.dp))
                                .background(color = barColor),
                        )
                    }
                }
            }
            HorizontalDivider(
                thickness = 1.dp,
                color = palette.outlineVariant.copy(alpha = 0.45f),
            )
        }
    }
}

/** Skeleton card list matching Mocks and Database list screens. */
@Composable
fun CommonCardListShimmer(
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
    itemCount: Int = 5,
    delayMillis: Long = 150L,
) {
    if (!rememberDelayedShimmerVisibility(delayMillis = delayMillis)) return
    val barColor = rememberShimmerColor(palette = palette, label = "card_shimmer")
    val titleFractions = listOf(0.65f, 0.78f, 0.52f, 0.70f, 0.60f)

    Column(
        verticalArrangement = Arrangement.spacedBy(space = 10.dp),
        modifier = modifier
            .fillMaxSize()
            .background(color = palette.surface)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        repeat(times = itemCount) { idx ->
            Surface(
                shape = RoundedCornerShape(size = 12.dp),
                color = palette.surface,
                border = BorderStroke(
                    width = 1.dp,
                    color = palette.outlineVariant.copy(alpha = 0.55f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction = titleFractions[idx % titleFractions.size])
                                .height(height = 14.dp)
                                .clip(shape = RoundedCornerShape(size = 4.dp))
                                .background(color = barColor),
                        )
                        Box(
                            modifier = Modifier
                                .width(width = 48.dp)
                                .height(height = 18.dp)
                                .clip(shape = RoundedCornerShape(size = 6.dp))
                                .background(color = barColor),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = 0.40f)
                            .height(height = 11.dp)
                            .clip(shape = RoundedCornerShape(size = 4.dp))
                            .background(color = barColor),
                    )
                }
            }
        }
    }
}

@Preview(name = "CommonFeedListShimmer — Light", showBackground = true, widthDp = 390, heightDp = 360)
@Composable
private fun CommonFeedListShimmerLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CommonFeedListShimmer(
            palette = LocalAppTracePalette.current,
            itemCount = 4,
            delayMillis = 0L,
        )
    }
}
