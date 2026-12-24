package com.apptrace.feature.inspector

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.apptrace.core.ui.R
import com.apptrace.core.ui.permissions.AppTracePermissionUtils
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.core.ui.theme.SyncSystemBarIcons
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.inspector.security.InspectorBiometricSession
import com.apptrace.feature.inspector.utils.InspectorActivityHolder
import com.apptrace.feature.inspector.ui.InspectorHubScreen

/**
 * Host activity launched from the persistent notification or `AppTrace.openInspector(context)`.
 */
class AppTraceInspectorActivity : FragmentActivity() {
    private var isFromBubble by mutableStateOf(value = false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isFromBubble = intent?.getBooleanExtra("apptrace_from_bubble", false) == true
        // Skip enableEdgeToEdge inside embedded OS Bubble windows to avoid blank rendering.
        if (!isFromBubble) {
            enableEdgeToEdge()
        }
        renderInspector()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // Update state in place instead of calling setContent() again inside an embedded Bubble.
        isFromBubble = intent.getBooleanExtra("apptrace_from_bubble", false)
    }

    private fun renderInspector() {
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
                    var authError by remember { mutableStateOf<String?>(value = null) }
                    var pendingAuth by remember { mutableStateOf(value = false) }
                    val requiresAuth = state.settings.biometricLockEnabled
                    val biometricAvailable = AppTracePermissionUtils.canAuthenticateBiometric(
                        context = this@AppTraceInspectorActivity,
                    )
                    var isUnlocked by remember(
                        key1 = state.settings.biometricLockEnabled,
                        key2 = state.settings.biometricGracePeriodSeconds,
                    ) {
                        mutableStateOf(
                            value = InspectorBiometricSession.isUnlocked(
                                gracePeriodSeconds = state.settings.biometricGracePeriodSeconds,
                            ),
                        )
                    }

                    LaunchedEffect(key1 = requiresAuth) {
                        if (!requiresAuth) {
                            InspectorBiometricSession.clear()
                            isUnlocked = true
                        }
                    }
                    LaunchedEffect(key1 = requiresAuth, key2 = biometricAvailable) {
                        if (requiresAuth && !biometricAvailable) {
                            store.dispatch(
                                intent = com.apptrace.feature.inspector.mvi.InspectorIntent.UpdateSettings(
                                    transform = { cur -> cur.copy(biometricLockEnabled = false) },
                                ),
                            )
                            InspectorBiometricSession.clear()
                            isUnlocked = true
                        }
                    }
                    LaunchedEffect(key1 = requiresAuth, key2 = isUnlocked) {
                        if (requiresAuth && !isUnlocked) {
                            pendingAuth = true
                        }
                    }

                    if (!requiresAuth || isUnlocked) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(color = palette.background),
                        ) {
                            InspectorHubScreen(
                                store = store,
                                showSettingsTab = true,
                            )
                        }
                    } else {
                        if (pendingAuth) {
                            LaunchedEffect(key1 = pendingAuth) {
                                pendingAuth = false
                                authenticate(
                                    onSuccess = {
                                        InspectorBiometricSession.markUnlocked()
                                        authError = null
                                        isUnlocked = true
                                    },
                                    onError = { message ->
                                        authError = message
                                    },
                                )
                            }
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(color = palette.background)
                                .padding(all = 24.dp),
                        ) {
                            SyncSystemBarIcons(
                                statusBarBackground = palette.background,
                                navigationBarBackground = palette.background,
                            )
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(space = 10.dp),
                            ) {
                                Text(
                                    text = stringResource(id = R.string.apptrace_lock_title),
                                    color = palette.onSurface,
                                )
                                Text(
                                    text = authError ?: stringResource(id = R.string.apptrace_lock_subtitle),
                                    color = palette.onSurfaceVariant,
                                )
                                Button(
                                    onClick = {
                                        if (!biometricAvailable) {
                                            authError = getString(R.string.apptrace_lock_not_available)
                                        } else {
                                            pendingAuth = true
                                        }
                                    },
                                ) {
                                    Text(text = stringResource(id = R.string.apptrace_lock_action_unlock))
                                }
                            }
                        }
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

    private fun authenticate(
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        val executor = ContextCompat.getMainExecutor(this)
        val biometricPrompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    if (
                        errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                        errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                        errorCode == BiometricPrompt.ERROR_CANCELED
                    ) {
                        return
                    }
                    onError(errString.toString())
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    onError(getString(R.string.apptrace_lock_error))
                }
            },
        )
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(getString(R.string.apptrace_lock_title))
            .setSubtitle(getString(R.string.apptrace_lock_subtitle))
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL,
            )
            .setConfirmationRequired(false)
            .build()
        biometricPrompt.authenticate(promptInfo)
    }
}
