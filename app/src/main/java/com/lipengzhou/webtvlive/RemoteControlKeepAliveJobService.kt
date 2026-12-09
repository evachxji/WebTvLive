package com.lipengzhou.webtvlive

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context

/** Restarts the lightweight LAN endpoint after the projector suspends background apps. */
class RemoteControlKeepAliveJobService : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        RemoteControlService.start(this)
        schedule(this, nextJobId(params.jobId))
        return false
    }

    override fun onStopJob(params: JobParameters): Boolean = true

    companion object {
        internal const val FIRST_JOB_ID = 7001
        internal const val SECOND_JOB_ID = 7002
        private const val RESTART_DELAY_MS = 60_000L

        fun schedule(context: Context) {
            val scheduler = context.getSystemService(JobScheduler::class.java)
            if (scheduler.getPendingJob(FIRST_JOB_ID) != null ||
                scheduler.getPendingJob(SECOND_JOB_ID) != null
            ) {
                return
            }
            schedule(context, FIRST_JOB_ID)
        }

        private fun schedule(context: Context, jobId: Int) {
            val component = ComponentName(context, RemoteControlKeepAliveJobService::class.java)
            val job = JobInfo.Builder(jobId, component)
                .setMinimumLatency(RESTART_DELAY_MS)
                .setOverrideDeadline(RESTART_DELAY_MS)
                .setPersisted(true)
                .build()
            context.getSystemService(JobScheduler::class.java).schedule(job)
        }

        private fun nextJobId(currentJobId: Int): Int =
            if (currentJobId == FIRST_JOB_ID) SECOND_JOB_ID else FIRST_JOB_ID
    }
}
