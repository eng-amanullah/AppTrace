package com.apptrace

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.apptrace.core.config.AppTraceConfig
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppTraceSdkSmokeTest {
    @Before
    fun setUp() {
        AppTrace.shutdown(clearData = true)
    }

    @After
    fun tearDown() {
        AppTrace.shutdown(clearData = true)
    }

    @Test
    fun initAndReinitAreSafeWithSdkManagedDefaults() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val config = AppTraceConfig(
            autoRequestNotificationPermission = false,
            persistCapturedData = false,
            persistMockRules = false,
        )

        AppTrace.init(
            context = context,
            config = config,
            enableNotifications = false,
        )
        AppTrace.logEvent(title = "sdk_smoke")
        AppTrace.shutdown(clearData = false)

        AppTrace.init(
            context = context,
            config = config,
            enableNotifications = false,
        )
        AppTrace.clearAll()
        assertTrue(AppTrace.config.enabled)
    }
}
