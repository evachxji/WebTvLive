package com.lipengzhou.webtvlive

import android.app.job.JobScheduler
import android.content.Intent
import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RemoteControlKeepAliveJobTest {
    @Test
    fun scheduledJobStartsRemoteControlService() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        context.stopService(Intent(context, RemoteControlService::class.java))
        RemoteControlKeepAliveJobService.schedule(context)

        val scheduler = context.getSystemService(JobScheduler::class.java)
        assertNotNull(scheduler.getPendingJob(RemoteControlKeepAliveJobService.FIRST_JOB_ID))

        val descriptor = instrumentation.uiAutomation.executeShellCommand(
            "cmd jobscheduler run -f ${context.packageName} " +
                RemoteControlKeepAliveJobService.FIRST_JOB_ID,
        )
        ParcelFileDescriptor.AutoCloseInputStream(descriptor)
            .bufferedReader()
            .use { it.readText() }

        var services = ""
        repeat(30) {
            val dump = instrumentation.uiAutomation.executeShellCommand(
                "dumpsys activity services ${context.packageName}",
            )
            services = ParcelFileDescriptor.AutoCloseInputStream(dump)
                .bufferedReader()
                .use { it.readText() }
            if (services.contains("RemoteControlService")) return@repeat
            Thread.sleep(100)
        }
        assertTrue(services, services.contains("RemoteControlService"))
    }
}
