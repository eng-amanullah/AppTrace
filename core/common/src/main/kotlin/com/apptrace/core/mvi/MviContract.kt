package com.apptrace.core.mvi

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update

/** Marker interface for user actions/intents in MVI. */
interface MviIntent

/** Marker interface for immutable UI state snapshots in MVI. */
interface MviState

/** Marker interface for one-shot side effects (snackbar, navigation, share) in MVI. */
interface MviEffect

/**
 * Lightweight, framework-agnostic MVI state holder (pure Kotlin).
 * Promotes strict unidirectional data flow: Intent -> Reduce -> State / Effect.
 */
abstract class MviStore<I : MviIntent, S : MviState, E : MviEffect>(initialState: S) {
    private val _state = MutableStateFlow(initialState)
    val state: StateFlow<S> = _state.asStateFlow()

    private val _effects = Channel<E>(Channel.BUFFERED)
    val effects: Flow<E> = _effects.receiveAsFlow()

    val currentState: S get() = _state.value

    abstract fun dispatch(intent: I)

    protected fun reduce(transform: S.() -> S) {
        _state.update(transform)
    }

    protected fun emitEffect(effect: E) {
        _effects.trySend(effect)
    }
}
