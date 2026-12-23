package com.apptrace.feature.inspector

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.inspector.utils.InspectorActivityHolder
import com.apptrace.feature.inspector.ui.InspectorHubScreen

/**
 * Host activity launched from the persistent notification or `AppTrace.openInspector(context)`.
 */
class AppTraceInspectorActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val fromBubble = intent?.getBooleanExtra("apptrace_from_bubble", false) == true
        // Skip enableEdgeToEdge inside embedded OS Bubble windows to avoid blank rendering.
        if (!fromBubble) {
            enableEdgeToEdge()
        }
        renderInspector(fromBubble = fromBubble)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val fromBubble = intent.getBooleanExtra("apptrace_from_bubble", false)
        renderInspector(fromBubble = fromBubble)
    }

    private fun renderInspector(fromBubble: Boolean) {
        val store = InspectorActivityHolder.storeProvider?.invoke()
        if (store == null) {
            Log.e(
                "AppTrace",
                "InspectorActivityHolder.storeProvider is null. Call AppTrace.init(context) in Application.onCreate().",
            )
        }
        setContent {
            if (store != null) {
                val state by store.state.collectAsState()
                AppTraceTheme(themeMode = state.settings.themeMode) {
                    val palette = LocalAppTracePalette.current
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(color = palette.background),
                    ) {
                        InspectorHubScreen(
                            store = store,
                            showSettingsTab = !fromBubble,
                        )
                    }
                }
            } else {
                AppTraceTheme(themeMode = AppTraceThemeMode.SYSTEM) {
                    val palette = LocalAppTracePalette.current
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(color = palette.background)
                            .padding(all = 24.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.apptrace_not_initialized),
                            color = palette.onSurface,
                        )
                    }
                }
            }
        }
    }
}
