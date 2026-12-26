package com.apptrace.feature.tools.devtools

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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
    val source: String = "Custom",
    val details: Map<String, String> = emptyMap(),
    val logs: List<String> = emptyList(),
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
    private const val MAX_LOGS_PER_JOB = 50
    private val _jobs = MutableStateFlow<List<BackgroundJobRecord>>(value = emptyList())
    val jobs: StateFlow<List<BackgroundJobRecord>> = _jobs.asStateFlow()

    fun record(job: BackgroundJobRecord) {
        _jobs.update { current ->
            val previous = current.firstOrNull { it.id == job.id }
            val merged = mergeJobHistory(previous = previous, incoming = job)
            (listOf(merged) + current.filterNot { it.id == job.id }).take(MAX_JOBS)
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
                val prevById = current.associateBy { it.id }
                val mergedDiscovered = discovered.map { job ->
                    mergeJobHistory(previous = prevById[job.id], incoming = job)
                }
                val discoveredIds = mergedDiscovered.mapTo(mutableSetOf()) { it.id }
                (mergedDiscovered + current.filterNot { it.id in discoveredIds }).take(MAX_JOBS)
            }
        }
        return discovered.size
    }

    fun clear() {
        _jobs.value = emptyList()
    }

    internal fun mergeJobHistory(
        previous: BackgroundJobRecord?,
        incoming: BackgroundJobRecord,
    ): BackgroundJobRecord {
        val timestamp = formatTimestamp(millis = incoming.updatedAtMillis)
        val mergedLogs = buildList {
            previous?.logs?.let(::addAll)
            incoming.logs.forEach { entry ->
                if (lastOrNull() != entry) add(entry)
            }
            val statusChanged = previous == null ||
                previous.status != incoming.status ||
                previous.retryCount != incoming.retryCount ||
                previous.lastError != incoming.lastError
            if (statusChanged) {
                val errorSuffix = incoming.lastError?.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
                add("$timestamp [${incoming.status}] attempts=${incoming.retryCount}$errorSuffix")
            }
        }.takeLast(MAX_LOGS_PER_JOB)

        val mergedDetails = buildMap {
            previous?.details?.let(::putAll)
            putAll(incoming.details)
        }

        return incoming.copy(
            details = mergedDetails,
            logs = mergedLogs,
        )
    }

    internal fun mapWorkStateName(stateName: String?): BackgroundJobStatus = when (stateName?.uppercase()) {
        "RUNNING" -> BackgroundJobStatus.RUNNING
        "SUCCEEDED" -> BackgroundJobStatus.SUCCEEDED
        "FAILED" -> BackgroundJobStatus.FAILED
        "CANCELLED" -> BackgroundJobStatus.CANCELLED
        else -> BackgroundJobStatus.ENQUEUED
    }

    private fun formatTimestamp(millis: Long): String {
        val formatter = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
        return formatter.format(Date(millis))
    }

    private fun discoverJobSchedulerJobs(context: Context): List<BackgroundJobRecord> = runCatching {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
            ?: return emptyList()
        scheduler.allPendingJobs.map { info ->
            val fullService = info.service.className
            val serviceName = fullService.substringAfterLast('.').ifBlank { fullService }
            val networkTypeLabel = when (info.networkType) {
                JobInfo.NETWORK_TYPE_ANY -> "ANY"
                JobInfo.NETWORK_TYPE_UNMETERED -> "UNMETERED"
                JobInfo.NETWORK_TYPE_NOT_ROAMING -> "NOT_ROAMING"
                JobInfo.NETWORK_TYPE_CELLULAR -> "CELLULAR"
                else -> "NONE"
            }
            val details = linkedMapOf(
                "Job ID" to info.id.toString(),
                "Service" to fullService,
                "Network" to networkTypeLabel,
                "Periodic" to info.isPeriodic.toString(),
                "Persisted" to info.isPersisted.toString(),
                "Requires Charging" to info.isRequireCharging.toString(),
                "Requires Idle" to info.isRequireDeviceIdle.toString(),
            )
            if (info.isPeriodic) {
                details["Interval"] = "${info.intervalMillis} ms"
            }
            if (info.minLatencyMillis > 0L) {
                details["Min Latency"] = "${info.minLatencyMillis} ms"
            }
            if (info.maxExecutionDelayMillis > 0L) {
                details["Max Delay"] = "${info.maxExecutionDelayMillis} ms"
            }
            BackgroundJobRecord(
                id = "job_${info.id}",
                name = "$serviceName (#${info.id})",
                status = BackgroundJobStatus.ENQUEUED,
                retryCount = 0,
                source = "JobScheduler",
                details = details,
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
            val workerTag = tags?.firstOrNull().orEmpty()
            val workerName = workerTag.substringAfterLast('.').ifBlank { "Worker" }
            val outputData = runCatching {
                infoClass.getMethod("getOutputData").invoke(info)?.toString()
            }.getOrNull()
            val progressData = runCatching {
                infoClass.getMethod("getProgress").invoke(info)?.toString()
            }.getOrNull()

            val details = linkedMapOf(
                "Work ID" to id,
                "State" to (stateName ?: "UNKNOWN"),
                "Run Attempts" to attempts.toString(),
            )
            if (!tags.isNullOrEmpty()) {
                details["Tags"] = tags.joinToString(separator = "\n")
            }
            if (!outputData.isNullOrBlank() && outputData != "Data {}") {
                details["Output Data"] = outputData
            }
            if (!progressData.isNullOrBlank() && progressData != "Data {}") {
                details["Progress"] = progressData
            }

            BackgroundJobRecord(
                id = "wm_$id",
                name = workerName,
                status = mapWorkStateName(stateName = stateName),
                retryCount = attempts,
                source = "WorkManager",
                details = details,
            )
        }
    }.getOrDefault(defaultValue = emptyList())
}
