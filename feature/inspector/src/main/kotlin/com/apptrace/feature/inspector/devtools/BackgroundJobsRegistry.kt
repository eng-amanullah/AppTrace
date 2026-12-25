package com.apptrace.feature.inspector.devtools

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class BackgroundJobStatus {
    ENQUEUED,
    RUNNING,
    SUCCEEDED,
    FAILED,
    CANCELLED,
}

data class BackgroundJobRecord(
    val id: String,
    val name: String,
    val status: BackgroundJobStatus,
    val retryCount: Int = 0,
    val lastError: String? = null,
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

/**
 * Dependency-free registry for inspecting background jobs (WorkManager, JobScheduler, coroutines).
 * Host apps call [record] whenever job status changes.
 */
object BackgroundJobsRegistry {
    private const val MAX_JOBS = 100
    private val _jobs = MutableStateFlow<List<BackgroundJobRecord>>(value = emptyList())
    val jobs: StateFlow<List<BackgroundJobRecord>> = _jobs.asStateFlow()

    fun record(job: BackgroundJobRecord) {
        _jobs.update { current ->
            (listOf(job) + current.filterNot { it.id == job.id }).take(MAX_JOBS)
        }
    }

    fun clear() {
        _jobs.value = emptyList()
    }
}
