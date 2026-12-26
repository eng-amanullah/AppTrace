package com.apptrace.core.ui.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicLong

/** Immutable message displayed by [AppTraceMessageHost]. */
data class AppTraceToastMessage(
    val id: Long,
    val text: String,
    val durationMillis: Long,
)

/**
 * In-app message bus replacing Android's system `Toast` (which Android 12+ forcibly
 * truncates to 2 lines with ellipsis). Messages render with unlimited lines.
 */
object AppTraceMessageBus {
    private val nextId = AtomicLong(1L)
    private val _message = MutableStateFlow<AppTraceToastMessage?>(value = null)
    val message: StateFlow<AppTraceToastMessage?> = _message.asStateFlow()

    fun show(text: String, isLong: Boolean = false) {
        if (text.isBlank()) return
        _message.value = AppTraceToastMessage(
            id = nextId.getAndIncrement(),
            text = text,
            durationMillis = if (isLong) 3_500L else 2_000L,
        )
    }

    fun dismiss() {
        _message.value = null
    }
}

/**
 * Overlay host displaying multi-line toast/snackbar messages from [AppTraceMessageBus]
 * without the 2-line OS truncation limit.
 */
@Composable
fun AppTraceMessageHost(
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
) {
    val current by AppTraceMessageBus.message.collectAsState()

    LaunchedEffect(key1 = current?.id) {
        val msg = current ?: return@LaunchedEffect
        delay(timeMillis = msg.durationMillis)
        if (AppTraceMessageBus.message.value?.id == msg.id) {
            AppTraceMessageBus.dismiss()
        }
    }

    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 24.dp),
    ) {
        AnimatedVisibility(
            visible = current != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
        ) {
            val text = current?.text.orEmpty()

            Surface(
                shape = RoundedCornerShape(size = 12.dp),
                color = if (palette.isDark) palette.surfaceContainer else palette.onSurface,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth(fraction = 0.96f)
                    .clickable { AppTraceMessageBus.dismiss() },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_apptrace_logo),
                        contentDescription = null,
                        modifier = Modifier
                            .size(size = 40.dp)
                            .clip(shape = RoundedCornerShape(size = 8.dp))
                            .background(color = Color.White)
                            .padding(all = 2.dp),
                    )

                    Text(
                        text = text,
                        color = if (palette.isDark) palette.onSurface else palette.surface,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        maxLines = Int.MAX_VALUE,
                        modifier = Modifier.padding(start = 16.dp),
                    )
                }
            }
        }
    }
}

@Preview(name = "AppTraceMessageHost — Light", showBackground = true, widthDp = 390, heightDp = 160)
@Composable
private fun AppTraceMessageHostLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        AppTraceMessageHost(palette = LocalAppTracePalette.current)
    }
}
