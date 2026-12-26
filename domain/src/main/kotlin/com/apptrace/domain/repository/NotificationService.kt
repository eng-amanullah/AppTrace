package com.apptrace.domain.repository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Platform abstraction for Chucker-style live notification updates. */
interface NotificationService {
    val isBubbleShowing: StateFlow<Boolean> get() = DefaultBubbleState
    fun start(onOpenInspector: (() -> Unit)? = null)
    fun refresh() {}
    fun showBubble(autoExpand: Boolean = true): Boolean = false
    fun dismissBubble() {}
    fun syncBubbleState() {}
    fun cancel()
    fun stop()
}

private val DefaultBubbleState: StateFlow<Boolean> = MutableStateFlow(value = false)
