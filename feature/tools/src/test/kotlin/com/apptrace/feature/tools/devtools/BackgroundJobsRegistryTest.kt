package com.apptrace.feature.tools.devtools

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackgroundJobsRegistryTest {

    @After
    fun tearDown() {
        BackgroundJobsRegistry.clear()
    }

    @Test
    fun recordAppendsTimestampedLogsAndMergesDetailsAcrossUpdates() {
        BackgroundJobsRegistry.record(
            BackgroundJobRecord(
                id = "wm_1",
                name = "SyncWorker",
                status = BackgroundJobStatus.ENQUEUED,
                source = "WorkManager",
                details = mapOf("Work ID" to "1"),
            ),
        )
        BackgroundJobsRegistry.record(
            BackgroundJobRecord(
                id = "wm_1",
                name = "SyncWorker",
                status = BackgroundJobStatus.RUNNING,
                retryCount = 1,
                source = "WorkManager",
                details = mapOf("Progress" to "50%"),
            ),
        )

        val job = BackgroundJobsRegistry.jobs.value.single()
        assertEquals(BackgroundJobStatus.RUNNING, job.status)
        assertEquals("1", job.details["Work ID"])
        assertEquals("50%", job.details["Progress"])
        assertEquals(2, job.logs.size)
        assertTrue(job.logs[0].contains("[ENQUEUED]"))
        assertTrue(job.logs[1].contains("[RUNNING]"))
    }
}
