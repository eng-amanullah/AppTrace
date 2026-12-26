package com.apptrace.core.service.alert

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.apptrace.domain.repository.AlertFeedbackService

/**
 * Android implementation of [AlertFeedbackService] that triggers a noticeable
 * vibration pattern whenever a crash or ANR is recorded.
 */
class AndroidAlertFeedbackService(
    context: Context,
) : AlertFeedbackService {
    private val appContext = context.applicationContext

    @SuppressLint("MissingPermission")
    override fun vibrateForAlert() {
        runCatching {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }

            if (vibrator?.hasVibrator() != true) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(180L, VibrationEffect.DEFAULT_AMPLITUDE),
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(180L)
            }
        }
    }
}
