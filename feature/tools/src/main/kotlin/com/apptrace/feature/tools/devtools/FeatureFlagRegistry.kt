package com.apptrace.feature.tools.devtools

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class FeatureFlagEntry(
    val key: String,
    val defaultValue: String,
    val overrideValue: String? = null,
    val isBoolean: Boolean = false,
) {
    val effectiveValue: String get() = overrideValue ?: defaultValue
    val isOverridden: Boolean get() = overrideValue != null
}

/**
 * Lightweight in-memory feature flag / Remote Config override store.
 * Host apps can register flags once and read overrides via [getBoolean] / [getString].
 */
object FeatureFlagRegistry {
    private val _flags = MutableStateFlow<List<FeatureFlagEntry>>(value = emptyList())
    val flags: StateFlow<List<FeatureFlagEntry>> = _flags.asStateFlow()

    fun registerBoolean(key: String, defaultValue: Boolean) {
        upsert(
            FeatureFlagEntry(
                key = key,
                defaultValue = defaultValue.toString(),
                isBoolean = true,
            ),
        )
    }

    fun registerString(key: String, defaultValue: String) {
        upsert(
            FeatureFlagEntry(
                key = key,
                defaultValue = defaultValue,
                isBoolean = false,
            ),
        )
    }

    /**
     * Registers a map of flags in one call (e.g. Firebase Remote Config defaults or fetched map).
     * Boolean values are registered as toggleable booleans; all other values as strings.
     */
    fun registerAll(flags: Map<String, Any>) {
        flags.forEach { (key, value) ->
            when (value) {
                is Boolean -> registerBoolean(key = key, defaultValue = value)
                else -> registerString(key = key, defaultValue = value.toString())
            }
        }
    }

    fun setOverride(key: String, value: String) {
        _flags.update { list ->
            val existing = list.firstOrNull { it.key == key }
            if (existing != null) {
                list.map { if (it.key == key) it.copy(overrideValue = value) else it }
            } else {
                list + FeatureFlagEntry(
                    key = key,
                    defaultValue = value,
                    overrideValue = value,
                    isBoolean = value.equals("true", true) || value.equals("false", true),
                )
            }
        }
    }

    fun clearOverride(key: String) {
        _flags.update { list ->
            list.map { if (it.key == key) it.copy(overrideValue = null) else it }
        }
    }

    fun getBoolean(key: String, fallback: Boolean): Boolean {
        val entry = _flags.value.firstOrNull { it.key == key } ?: return fallback
        return entry.effectiveValue.toBooleanStrictOrNull() ?: fallback
    }

    fun getString(key: String, fallback: String): String =
        _flags.value.firstOrNull { it.key == key }?.effectiveValue ?: fallback

    fun clearAll() {
        _flags.value = emptyList()
    }

    private fun upsert(entry: FeatureFlagEntry) {
        _flags.update { list ->
            val existing = list.firstOrNull { it.key == entry.key }
            if (existing != null) {
                list.map {
                    if (it.key == entry.key) entry.copy(overrideValue = existing.overrideValue) else it
                }
            } else {
                list + entry
            }
        }
    }
}
