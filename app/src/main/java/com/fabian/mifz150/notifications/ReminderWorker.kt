package com.fabian.mifz150.notifications

import android.content.Context
import androidx.core.content.edit
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.fabian.mifz150.MiFzApp
import com.fabian.mifz150.domain.DocumentType
import com.fabian.mifz150.widget.MiFzWidget
import kotlinx.coroutines.flow.first
import java.time.LocalDate

/** Corre una vez al día: revisa mantenimientos, papeles y kilometraje, y avisa. */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as MiFzApp).container
        runCatching { MiFzWidget.refresh(applicationContext) }
        if (!container.settings.settings.first().notificationsEnabled) return Result.success()

        val moto = container.database.profileDao().getMotorcycle() ?: return Result.success()
        val rider = container.database.profileDao().getRider()
        val today = LocalDate.now(container.clock)
        val reminders = container.maintenance.currentReminders()

        val expiring = buildList {
            container.database.documentDao().getAll().forEach { doc ->
                val expires = doc.expiresOn ?: return@forEach
                if (doc.type.expires || doc.type == DocumentType.OTHER) {
                    add(ExpiringItem("doc-${doc.id}", doc.type.label, expires))
                }
            }
            rider?.licenseExpiresOn?.let { add(ExpiringItem("license", "Tu licencia de conducción", it)) }
        }

        val prefs = applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val planned = NotificationPlanner.plan(
            reminders = reminders,
            expiring = expiring,
            odometerUpdatedOn = moto.odometerUpdatedOn,
            today = today,
            lastMaintenanceSignature = prefs.getString(KEY_SIGNATURE, null),
            lastMaintenanceNotifiedOn = prefs.getLong(KEY_NOTIFIED_ON, Long.MIN_VALUE)
                .takeIf { it != Long.MIN_VALUE }?.let(LocalDate::ofEpochDay),
        )

        planned.forEach { NotificationHelper.show(applicationContext, it) }
        if (planned.any { it.id == NotificationPlanner.ID_MAINTENANCE }) {
            prefs.edit {
                putString(KEY_SIGNATURE, NotificationPlanner.maintenanceSignature(reminders))
                putLong(KEY_NOTIFIED_ON, today.toEpochDay())
            }
        }
        return Result.success()
    }

    private companion object {
        const val PREFS = "reminder_worker"
        const val KEY_SIGNATURE = "maintenance_signature"
        const val KEY_NOTIFIED_ON = "maintenance_notified_on"
    }
}
