package com.apptrace.feature.tools.devtools

import android.app.job.JobScheduler
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.TimeUnit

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
 *
 * Automatically discovers active **JobScheduler** jobs and **WorkManager** workers (via reflection
 * when `androidx.work:work-runtime` is present on the host classpath) when [refreshFromSystem] is
 * called — zero host-app registration required. Host apps can still call [record] for custom jobs.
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

    /**
     * Auto-discovers **JobScheduler** pending jobs and **WorkManager** work infos without
     * requiring any host-app registration or extra SDK dependencies.
     */
    fun refreshFromSystem(context: Context): Int {
        val discovered = buildList {
            addAll(discoverJobSchedulerJobs(context = context))
            addAll(discoverWorkManagerJobs(context = context))
        }
        if (discovered.isNotEmpty()) {
            _jobs.update { current ->
                val discoveredIds = discovered.mapTo(mutableSetOf()) { it.id }
                (discovered + current.filterNot { it.id in discoveredIds }).take(MAX_JOBS)
            }
        }
        return discovered.size
    }

    fun clear() {
        _jobs.value = emptyList()
    }

    internal fun mapWorkStateName(stateName: String?): BackgroundJobStatus = when (stateName?.uppercase()) {
        "RUNNING" -> BackgroundJobStatus.RUNNING
        "SUCCEEDED" -> BackgroundJobStatus.SUCCEEDED
        "FAILED" -> BackgroundJobStatus.FAILED
        "CANCELLED" -> BackgroundJobStatus.CANCELLED
        else -> BackgroundJobStatus.ENQUEUED
    }

    private fun discoverJobSchedulerJobs(context: Context): List<BackgroundJobRecord> = runCatching {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
            ?: return emptyList()
        scheduler.allPendingJobs.map { info ->
            val serviceName = info.service.className.substringAfterLast('.').ifBlank { info.service.className }
            BackgroundJobRecord(
                id = "job_${info.id}",
                name = "$serviceName (#${info.id})",
                status = BackgroundJobStatus.ENQUEUED,
                retryCount = 0,
                lastError = "JobScheduler",
            )
        }
    }.getOrDefault(defaultValue = emptyList())

    private fun discoverWorkManagerJobs(context: Context): List<BackgroundJobRecord> = runCatching {
        val wmClass = Class.forName("androidx.work.WorkManager")
        val workInfoStateClass = Class.forName("androidx.work.WorkInfo\$State")
        val workQueryClass = Class.forName("androidx.work.WorkQuery")
        val builderClass = Class.forName("androidx.work.WorkQuery\$Builder")

        val allStates = workInfoStateClass.enumConstants?.toList().orEmpty()
        val builder = builderClass.getMethod("fromStates", List::class.java).invoke(null, allStates)
        val query = builderClass.getMethod("build").invoke(builder)

        val wm = wmClass.getMethod("getInstance", Context::class.java).invoke(null, context.applicationContext)
        val future = wmClass.getMethod("getWorkInfos", workQueryClass).invoke(wm, query)
        val infos = future?.javaClass
            ?.getMethod("get", Long::class.javaPrimitiveType, TimeUnit::class.java)
            ?.invoke(future, 1_000L, TimeUnit.MILLISECONDS) as? List<*>
            ?: return emptyList()

        infos.mapNotNull { info ->
            if (info == null) return@mapNotNull null
            val infoClass = info.javaClass
            val id = infoClass.getMethod("getId").invoke(info)?.toString() ?: return@mapNotNull null
            val stateName = infoClass.getMethod("getState").invoke(info)?.toString()
            val attempts = (infoClass.getMethod("getRunAttemptCount").invoke(info) as? Int) ?: 0
            @Suppress("UNCHECKED_CAST")
            val tags = infoClass.getMethod("getTags").invoke(info) as? Set<String>
            val workerName = tags
                ?.firstOrNull()
                ?.substringAfterLast('.')
                ?.ifBlank { "Worker" }
                ?: "Worker"
            BackgroundJobRecord(
                id = "wm_$id",
                name = workerName,
                status = mapWorkStateName(stateName = stateName),
                retryCount = attempts,
                lastError = "WorkManager",
            )
        }
    }.getOrDefault(defaultValue = emptyList())
}
