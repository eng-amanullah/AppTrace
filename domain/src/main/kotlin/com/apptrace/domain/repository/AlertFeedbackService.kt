package com.apptrace.domain.repository

/** Platform abstraction for crash/ANR haptic vibration feedback. */
interface AlertFeedbackService {
    fun vibrateForAlert()
}
