package com.apptrace.core.ui.permissions

import android.Manifest
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.fragment.app.FragmentActivity

/**
 * Helper utilities for checking and opening Android system Settings screens
 * for AppTrace notification and display-over-other-apps permissions.
 */
object AppTracePermissionUtils {
    val biometricAuthenticators: Int =
        BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL

    /** True when notifications are permitted (API 33+ runtime permission + OS toggle). */
    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    /** True when the app is allowed to draw over other apps. */
    fun canDrawOverlays(context: Context): Boolean {
        return Settings.canDrawOverlays(context)
    }

    /** True on Android 11+ when "All conversations can bubble" is enabled for this app. */
    fun hasBubblePermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return true
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
            ?: return false
        return manager.bubblePreference == android.app.NotificationManager.BUBBLE_PREFERENCE_ALL
    }

    /** Opens Android 11+ per-app Bubble settings ("All conversations can bubble"). */
    fun openBubbleSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(Settings.ACTION_APP_NOTIFICATION_BUBBLE_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            return openNotificationSettings(context)
        }
        launchSafely(context, intent)
    }

    /** Opens the system notification settings for this app (or App Details fallback). */
    fun openNotificationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            appDetailsIntent(context)
        }
        launchSafely(context, intent)
    }

    /** Opens Android's "Display over other apps" settings screen for this app. */
    fun openOverlaySettings(context: Context) {
        val intent =
            Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                "package:${context.packageName}".toUri(),
            )
        launchSafely(context, intent)
    }

    /** Opens Android's App Info / Details settings (fallback for permanently denied permissions). */
    fun openAppDetailsSettings(context: Context) {
        launchSafely(context, appDetailsIntent(context))
    }

    fun biometricAvailability(context: Context): Int {
        return BiometricManager.from(context).canAuthenticate(biometricAuthenticators)
    }

    fun canAuthenticateBiometric(context: Context): Boolean {
        return biometricAvailability(context) == BiometricManager.BIOMETRIC_SUCCESS
    }

    /**
     * Prompts biometric / device credential authentication using the hosting [FragmentActivity]
     * unwrapped through any [ContextWrapper] (e.g. localization wrappers).
     */
    fun authenticateBiometric(
        context: Context,
        title: String,
        subtitle: String,
        fallbackError: String,
        onSuccess: () -> Unit,
        onCancel: () -> Unit = {},
        onError: (String) -> Unit = {},
    ) {
        val activity = context.findFragmentActivity()
        if (activity == null) {
            onError(fallbackError)
            return
        }
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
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
                        onCancel()
                        return
                    }
                    onError(errString.toString())
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    onError(fallbackError)
                }
            },
        )
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(biometricAuthenticators)
            .setConfirmationRequired(false)
            .build()
        prompt.authenticate(promptInfo)
    }

    private tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
        is FragmentActivity -> this
        is ContextWrapper -> baseContext.findFragmentActivity()
        else -> null
    }

    private fun appDetailsIntent(context: Context): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }

    private fun launchSafely(context: Context, intent: Intent) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }
}
