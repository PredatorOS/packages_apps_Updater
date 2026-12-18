/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-FileCopyrightText: 2026 The PredatorOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.predatoros.updater.updatescheck

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.predatoros.updater.UpdaterApplication
import org.predatoros.updater.UpdaterReceiver
import org.predatoros.updater.data.CheckInterval
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.toJavaDuration

class UpdatesCheckWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val application = applicationContext as UpdaterApplication
        val prefs = application.userPreferencesRepository
        val periodicEnabled = prefs.getPeriodicCheckEnabled()
        val interval = prefs.getCheckInterval()

        return withShortWakeLock(applicationContext) {
            try {
                val fetchedAt = application.updatesRepository.fetchUpdates(notifyNew = true)
                if (fetchedAt != null) {
                    application.appStateRepository.setLastCheckedTimestamp(fetchedAt)
                    Result.success()
                } else if (interval.isShortInterval) {
                    Result.success()
                } else {
                    Result.retry()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Update check failed", e)
                if (interval.isShortInterval) Result.success() else Result.retry()
            } finally {
                if (periodicEnabled) {
                    scheduleIdleAlarm(applicationContext, interval)
                    if (interval.isShortInterval) {
                        enqueueShortIntervalCheck(
                            context = applicationContext,
                            interval = interval,
                            policy = ExistingWorkPolicy.REPLACE,
                        )
                    }
                }
            }
        }
    }

    companion object {
        private const val TAG = "UpdatesCheckWorker"

        private const val WORK_NAME_ONESHOT = "update_check_oneshot"
        private const val WORK_NAME_BOOT = "update_check_boot"
        private const val WORK_NAME_PERIODIC = "update_check_periodic"
        private const val WORK_NAME_SHORT_INTERVAL = "update_check_short_interval"

        private const val ALARM_REQUEST_CODE = 7102
        private const val WAKELOCK_TAG = "PredatorUpdater:CheckWakeLock"
        private const val WAKELOCK_TIMEOUT_MS = 30_000L

        private val networkConstraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        private suspend fun <T> withShortWakeLock(context: Context, block: suspend () -> T): T {
            val pm = context.getSystemService(PowerManager::class.java)
            val wl = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKELOCK_TAG)?.apply {
                setReferenceCounted(false)
            }
            runCatching { wl?.acquire(WAKELOCK_TIMEOUT_MS) }
            return try {
                block()
            } finally {
                runCatching {
                    if (wl?.isHeld == true) wl.release()
                }
            }
        }

        private fun idleAlarmIntent(context: Context): PendingIntent {
            val intent = Intent(context.applicationContext, UpdaterReceiver::class.java).apply {
                action = UpdaterReceiver.ACTION_BACKGROUND_CHECK
            }
            return PendingIntent.getBroadcast(
                context.applicationContext,
                ALARM_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        private fun scheduleIdleAlarm(context: Context, interval: CheckInterval) {
            val am = context.getSystemService(AlarmManager::class.java) ?: return
            val delayMs = interval.duration.inWholeMilliseconds.coerceAtLeast(60_000L)
            val triggerAt = SystemClock.elapsedRealtime() + delayMs
            am.setAndAllowWhileIdle(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                triggerAt,
                idleAlarmIntent(context),
            )
            Log.d(TAG, "Scheduled Doze-safe idle alarm in ${interval.duration}")
        }

        private fun cancelIdleAlarm(context: Context) {
            val am = context.getSystemService(AlarmManager::class.java) ?: return
            am.cancel(idleAlarmIntent(context))
        }

        @JvmStatic
        fun cancelPeriodicCheck(context: Context) {
            val wm = WorkManager.getInstance(context)
            wm.cancelUniqueWork(WORK_NAME_PERIODIC)
            wm.cancelUniqueWork(WORK_NAME_SHORT_INTERVAL)
            cancelIdleAlarm(context)
        }

        @JvmStatic
        fun scheduleOneshotCheck(context: Context) {
            WorkManager.getInstance(context).enqueueUniqueWork(
                WORK_NAME_ONESHOT,
                ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<UpdatesCheckWorker>()
                    .setConstraints(networkConstraints)
                    .build(),
            )
        }

        /**
         * Triggered by the Doze-safe AlarmManager wakeup while the screen may be off or locked.
         * Acquires a brief WakeLock, fetches the small OTA JSON directly, posts a lockscreen
         * notification if a new build is available, and schedules the next idle alarm.
         */
        @JvmStatic
        fun runDirectBackgroundCheck(context: Context, onComplete: Runnable?) {
            val appContext = context.applicationContext
            CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
                withShortWakeLock(appContext) {
                    try {
                        val app = appContext as UpdaterApplication
                        val prefs = app.userPreferencesRepository
                        if (!prefs.getPeriodicCheckEnabled()) {
                            cancelPeriodicCheck(appContext)
                            return@withShortWakeLock
                        }
                        val interval = prefs.getCheckInterval()
                        val minGapMs = (interval.duration.inWholeMilliseconds / 2L)
                            .coerceAtMost(60_000L)
                        val lastChecked = app.appStateRepository.getLastCheckedTimestamp()
                        if (System.currentTimeMillis() - lastChecked >= minGapMs) {
                            val fetchedAt = app.updatesRepository.fetchUpdates(notifyNew = true)
                            if (fetchedAt != null) {
                                app.appStateRepository.setLastCheckedTimestamp(fetchedAt)
                            }
                        }
                        scheduleIdleAlarm(appContext, interval)
                    } catch (e: Exception) {
                        Log.e(TAG, "Direct background update check failed", e)
                        runCatching {
                            val app = appContext as UpdaterApplication
                            if (app.userPreferencesRepository.getPeriodicCheckEnabled()) {
                                scheduleIdleAlarm(
                                    appContext,
                                    app.userPreferencesRepository.getCheckInterval(),
                                )
                            }
                        }
                    } finally {
                        onComplete?.run()
                    }
                }
            }
        }

        @JvmStatic
        fun scheduleOnBoot(context: Context, onComplete: Runnable?) {
            val appContext = context.applicationContext
            CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
                try {
                    val prefs = (appContext as UpdaterApplication).userPreferencesRepository
                    if (prefs.getPeriodicCheckEnabled()) {
                        val interval = prefs.getCheckInterval()
                        applySchedule(
                            context = appContext,
                            interval = interval,
                            replaceShortInterval = true,
                        )
                        WorkManager.getInstance(appContext).enqueueUniqueWork(
                            WORK_NAME_BOOT,
                            ExistingWorkPolicy.REPLACE,
                            OneTimeWorkRequestBuilder<UpdatesCheckWorker>()
                                .setInitialDelay(1.minutes.toJavaDuration())
                                .setConstraints(networkConstraints)
                                .build(),
                        )
                        Log.d(TAG, "Scheduled post-boot and periodic check (interval=${interval.duration})")
                    } else {
                        cancelPeriodicCheck(appContext)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to schedule boot update check", e)
                } finally {
                    onComplete?.run()
                }
            }
        }

        @JvmStatic
        fun schedulePeriodicCheck(context: Context) {
            val appContext = context.applicationContext
            CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
                val prefs = (appContext as UpdaterApplication).userPreferencesRepository
                if (prefs.getPeriodicCheckEnabled()) {
                    applySchedule(
                        context = appContext,
                        interval = prefs.getCheckInterval(),
                        replaceShortInterval = false,
                    )
                } else {
                    cancelPeriodicCheck(appContext)
                }
            }
        }

        @JvmStatic
        fun reschedulePeriodicCheck(context: Context) {
            val appContext = context.applicationContext
            CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
                val prefs = (appContext as UpdaterApplication).userPreferencesRepository
                if (!prefs.getPeriodicCheckEnabled()) {
                    cancelPeriodicCheck(appContext)
                } else {
                    applySchedule(
                        context = appContext,
                        interval = prefs.getCheckInterval(),
                        replaceShortInterval = true,
                    )
                }
            }
        }

        private fun applySchedule(
            context: Context,
            interval: CheckInterval,
            replaceShortInterval: Boolean,
        ) {
            val wm = WorkManager.getInstance(context)
            scheduleIdleAlarm(context, interval)
            if (interval.isShortInterval) {
                wm.cancelUniqueWork(WORK_NAME_PERIODIC)
                enqueueShortIntervalCheck(
                    context = context,
                    interval = interval,
                    policy = if (replaceShortInterval) {
                        ExistingWorkPolicy.REPLACE
                    } else {
                        ExistingWorkPolicy.KEEP
                    },
                )
            } else {
                wm.cancelUniqueWork(WORK_NAME_SHORT_INTERVAL)
                enqueuePeriodicCheck(
                    context = context,
                    interval = interval,
                    policy = ExistingPeriodicWorkPolicy.UPDATE,
                )
            }
        }

        private fun enqueueShortIntervalCheck(
            context: Context,
            interval: CheckInterval,
            policy: ExistingWorkPolicy,
        ) {
            val request = OneTimeWorkRequestBuilder<UpdatesCheckWorker>()
                .setInitialDelay(interval.duration.toJavaDuration())
                .setConstraints(networkConstraints)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                WORK_NAME_SHORT_INTERVAL,
                policy,
                request,
            )
            Log.d(TAG, "Scheduled short-interval check (policy=$policy, interval=${interval.duration})")
        }

        private fun enqueuePeriodicCheck(
            context: Context,
            interval: CheckInterval,
            policy: ExistingPeriodicWorkPolicy,
        ) {
            val request =
                PeriodicWorkRequestBuilder<UpdatesCheckWorker>(interval.duration.toJavaDuration())
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1.hours.toJavaDuration())
                    .setConstraints(networkConstraints)
                    .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME_PERIODIC,
                policy,
                request,
            )
            Log.d(TAG, "Scheduled periodic check (policy=$policy, interval=${interval.duration})")
        }
    }
}
