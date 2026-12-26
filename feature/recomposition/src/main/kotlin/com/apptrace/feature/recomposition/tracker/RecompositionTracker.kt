package com.apptrace.feature.recomposition.tracker

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

enum class RecompositionStability(val label: String) {
    STABLE("STABLE"),
    WARM("WARM"),
    UNSTABLE("UNSTABLE"),
}

data class RecompositionEntry(
    val name: String,
    val tag: String,
    val count: Int,
    val firstTimestampMillis: Long,
    val lastTimestampMillis: Long,
    val avgIntervalMs: Long,
    val ratePerSecond: Float,
    val stability: RecompositionStability,
)

/**
 * In-memory recomposition counter and stability estimator keyed by composable name.
 * Call `AppTrace.trackRecomposition("MyScreen")` inside any composable to measure
 * how frequently it recomposes and flag unstable hotspots inside Device Studio.
 *
 * Cleared automatically when leaving Device Studio or pressing Clear.
 */
object RecompositionTracker {
    val FILTERS = listOf("ALL", "UNSTABLE", "WARM", "STABLE")

    private data class MutableRecord(
        val name: String,
        val tag: String,
        var count: Int,
        val firstTs: Long,
        var lastTs: Long,
    )

    private val records = ConcurrentHashMap<String, MutableRecord>()
    private val _entries = MutableStateFlow<List<RecompositionEntry>>(value = emptyList())
    val entries: StateFlow<List<RecompositionEntry>> = _entries.asStateFlow()

    fun record(name: String, tag: String = "") {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val now = System.currentTimeMillis()
        synchronized(records) {
            val existing = records[cleanName]
            if (existing == null) {
                records[cleanName] = MutableRecord(
                    name = cleanName,
                    tag = tag.trim(),
                    count = 1,
                    firstTs = now,
                    lastTs = now,
                )
            } else {
                existing.count += 1
                existing.lastTs = now
            }
            emitSnapshotLocked()
        }
    }

    fun clear() {
        synchronized(records) {
            records.clear()
            _entries.value = emptyList()
        }
    }

    private fun emitSnapshotLocked() {
        val list = records.values.map { r ->
            val elapsedMs = (r.lastTs - r.firstTs).coerceAtLeast(1L)
            val transitions = (r.count - 1).coerceAtLeast(1)
            val avgIntervalMs = if (r.count <= 1) 0L else elapsedMs / transitions
            val ratePerSecond = if (r.count <= 1) {
                0f
            } else {
                (r.count - 1) * 1000f / elapsedMs.coerceAtLeast(250L)
            }
            val stability = when {
                ratePerSecond >= 5f || (r.count >= 20 && avgIntervalMs in 1L..249L) ->
                    RecompositionStability.UNSTABLE
                ratePerSecond >= 1.5f || (r.count >= 8 && avgIntervalMs in 1L..699L) ->
                    RecompositionStability.WARM
                else -> RecompositionStability.STABLE
            }
            RecompositionEntry(
                name = r.name,
                tag = r.tag,
                count = r.count,
                firstTimestampMillis = r.firstTs,
                lastTimestampMillis = r.lastTs,
                avgIntervalMs = avgIntervalMs,
                ratePerSecond = ratePerSecond,
                stability = stability,
            )
        }.sortedWith(
            compareByDescending<RecompositionEntry> { it.stability == RecompositionStability.UNSTABLE }
                .thenByDescending { it.count },
        )
        _entries.value = list
    }
}
