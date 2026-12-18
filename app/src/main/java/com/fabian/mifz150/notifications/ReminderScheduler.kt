package com.fabian.mifz150.notifications

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime

class ReminderScheduler(private val context: Context) {

    /** Programa la revisión diaria, alrededor de las 8 de la mañana. */
    fun scheduleDaily() {
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(Duration.ofDays(1))
            .setInitialDelay(delayUntil(LocalTime.of(8, 0)))
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(DAILY_WORK, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    /** Revisa ya mismo (por ejemplo, después de activar los avisos). */
    fun checkNow() {
        WorkManager.getInstance(context).enqueueUniqueWork(
            NOW_WORK,
            ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<ReminderWorker>().build(),
        )
    }

    companion object {
        private const val DAILY_WORK = "daily_reminders"
        private const val NOW_WORK = "reminders_now"

        fun delayUntil(time: LocalTime, now: LocalDateTime = LocalDateTime.now()): Duration {
            var next = now.toLocalDate().atTime(time)
            if (!next.isAfter(now)) next = next.plusDays(1)
            return Duration.between(now, next)
        }
    }
}
