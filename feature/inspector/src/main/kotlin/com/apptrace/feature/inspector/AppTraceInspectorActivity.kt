package com.apptrace.feature.inspector

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.permissions.AppTracePermissionUtils
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.core.ui.theme.SyncSystemBarIcons
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.inspector.security.InspectorBiometricSession
import com.apptrace.feature.inspector.utils.InspectorActivityHolder
import com.apptrace.feature.inspector.ui.InspectorHubScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Host activity launched from the persistent notification or `AppTrace.openInspector(context)`.
 */
open class AppTraceInspectorActivity : FragmentActivity() {
    private var isFromBubble by mutableStateOf(value = false)
    private var resumeEpoch by mutableIntStateOf(value = 0)
    private var isAuthenticating = false
    private var hasCompletedInitialCreate = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isFromBubble = this is AppTraceBubbleActivity ||
            intent?.getBooleanExtra("apptrace_from_bubble", false) == true
        // Skip enableEdgeToEdge inside embedded OS Bubble windows to avoid blank rendering.
        if (!isFromBubble) {
            enableEdgeToEdge()
        }
        renderInspector()
    }

    override fun onStart() {
        super.onStart()
        if (hasCompletedInitialCreate) {
            resumeEpoch++
        } else {
            hasCompletedInitialCreate = true
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // Update state in place instead of calling setContent() again inside an embedded Bubble.
        isFromBubble = this is AppTraceBubbleActivity ||
            intent.getBooleanExtra("apptrace_from_bubble", false)
    }

    private fun renderInspector() {
        setContent {
            var store by remember {
                mutableStateOf(value = InspectorActivityHolder.storeProvider?.invoke())
            }
            var initFailed by remember { mutableStateOf(value = false) }
            var retryTrigger by remember { mutableIntStateOf(value = 0) }
            val activeStore = store

            if (activeStore != null) {
                val state by activeStore.state.collectAsState()
                AppTraceTheme(themeMode = state.settings.themeMode) {
                    val palette = LocalAppTracePalette.current
                    val requiresAuth = state.settings.biometricLockEnabled
                    val biometricAvailable = remember {
                        AppTracePermissionUtils.canAuthenticateBiometric(
                            context = this@AppTraceInspectorActivity,
                        )
                    }
                    // Keep unlocked state independent of biometricLockEnabled toggles so enabling
                    // biometric inside Settings never flashes a lock screen behind the prompt.
                    var isUnlocked by remember {
                        mutableStateOf(
                            value = !requiresAuth || InspectorBiometricSession.isUnlocked(
                                gracePeriodSeconds = state.settings.biometricGracePeriodSeconds,
                            ),
                        )
                    }

                    // Re-evaluate lock when returning to an existing activity/bubble after grace expires.
                    LaunchedEffect(key1 = resumeEpoch) {
                        if (resumeEpoch > 0 && requiresAuth) {
                            val stillUnlocked = InspectorBiometricSession.isUnlocked(
                                gracePeriodSeconds = state.settings.biometricGracePeriodSeconds,
                            )
                            if (!stillUnlocked) {
                                isUnlocked = false
                            }
                        }
                    }

                    LaunchedEffect(key1 = requiresAuth) {
                        if (!requiresAuth) {
                            InspectorBiometricSession.clear()
                            isUnlocked = true
                        } else if (isUnlocked) {
                            // User verified biometric to enable lock while already inside AppTrace;
                            // mark the current session unlocked so they aren't re-prompted immediately.
                            InspectorBiometricSession.markUnlocked()
                        }
                    }
                    LaunchedEffect(key1 = requiresAuth, key2 = biometricAvailable) {
                        if (requiresAuth && !biometricAvailable) {
                            activeStore.dispatch(
                                intent = com.apptrace.feature.inspector.mvi.InspectorIntent.UpdateSettings(
                                    transform = { cur -> cur.copy(biometricLockEnabled = false) },
                                ),
                            )
                            InspectorBiometricSession.clear()
                            isUnlocked = true
                        }
                    }

                    if (!requiresAuth || isUnlocked) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(color = palette.background),
                        ) {
                            InspectorHubScreen(
                                store = activeStore,
                                showSettingsTab = true,
                                isolateNavigation = true,
                            )
                        }
                    } else {
                        var showRetryScreen by remember { mutableStateOf(value = false) }
                        var authError by remember { mutableStateOf<String?>(value = null) }
                        var promptTrigger by remember { mutableIntStateOf(value = 0) }

                        LaunchedEffect(key1 = requiresAuth, key2 = isUnlocked, key3 = resumeEpoch) {
                            if (!isAuthenticating && biometricAvailable && !showRetryScreen) {
                                promptTrigger++
                            }
                        }

                        LaunchedEffect(key1 = promptTrigger) {
                            if (promptTrigger > 0 && !isAuthenticating && biometricAvailable) {
                                isAuthenticating = true
                                showRetryScreen = false
                                authError = null
                                authenticate(
                                    onSuccess = {
                                        isAuthenticating = false
                                        showRetryScreen = false
                                        authError = null
                                        InspectorBiometricSession.markUnlocked()
                                        isUnlocked = true
                                    },
                                    onDismiss = {
                                        isAuthenticating = false
                                        showRetryScreen = true
                                    },
                                    onError = { message ->
                                        isAuthenticating = false
                                        authError = message
                                        showRetryScreen = true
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
                            // Show unlock screen only after the user dismisses/cancels BiometricPrompt.
                            if (showRetryScreen) {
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
                                    CommonButton(
                                        text = stringResource(id = R.string.apptrace_lock_action_unlock),
                                        palette = palette,
                                        onClick = {
                                            if (!biometricAvailable) {
                                                authError = getString(R.string.apptrace_lock_not_available)
                                            } else {
                                                promptTrigger++
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                LaunchedEffect(key1 = retryTrigger) {
                    initFailed = false
                    var resolved = InspectorActivityHolder.storeProvider?.invoke()
                    if (resolved == null) {
                        withContext(Dispatchers.IO) {
                            tryAutoInitAppTrace()
                        }
                    }
                    repeat(times = 100) {
                        resolved = InspectorActivityHolder.storeProvider?.invoke()
                        if (resolved != null) {
                            store = resolved
                            return@LaunchedEffect
                        }
                        delay(timeMillis = 50L)
                    }
                    Log.e(
                        "AppTrace",
                        "InspectorActivityHolder.storeProvider is null after auto-init. Call AppTrace.init(context) in Application.onCreate().",
                    )
                    initFailed = true
                }

                AppTraceTheme(themeMode = AppTraceThemeMode.SYSTEM) {
                    val palette = LocalAppTracePalette.current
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
                        if (initFailed) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(space = 12.dp),
                            ) {
                                Text(
                                    text = stringResource(id = R.string.apptrace_not_initialized),
                                    color = palette.onSurface,
                                )
                                CommonButton(
                                    text = stringResource(id = android.R.string.ok),
                                    palette = palette,
                                    onClick = { retryTrigger++ },
                                )
                            }
                        } else {
                            CircularProgressIndicator(color = palette.primary)
                        }
                    }
                }
            }
        }
    }

    private fun tryAutoInitAppTrace() {
        if (InspectorActivityHolder.storeProvider?.invoke() != null) return
        runCatching {
            val clazz = Class.forName("com.apptrace.AppTrace")
            val instance = clazz.getField("INSTANCE").get(null)
            val configClass = Class.forName("com.apptrace.core.config.AppTraceConfig")
            val defaultConfig = configClass.getDeclaredConstructor().newInstance()
            clazz.getMethod(
                "init",
                Context::class.java,
                configClass,
                Boolean::class.javaPrimitiveType,
                Boolean::class.javaPrimitiveType,
                Boolean::class.javaPrimitiveType,
            ).invoke(instance, applicationContext, defaultConfig, true, true, true)
        }.onFailure { err ->
            Log.w("AppTrace", "Auto-init from Bubble/Inspector failed", err)
        }
    }

    private fun authenticate(
        onSuccess: () -> Unit,
        onDismiss: () -> Unit,
        onError: (message: String) -> Unit,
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
                        onDismiss()
                        return
                    }
                    onError(errString.toString())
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
