package com.fabian.mifz150.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import com.fabian.mifz150.MiFzApp
import com.fabian.mifz150.data.local.MaintenanceEntity
import com.fabian.mifz150.domain.MaintenanceType
import com.fabian.mifz150.util.Format
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Botones de las notificaciones: "Ya lo hice" y escribir el kilometraje sin abrir la app. */
class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val container = (context.applicationContext as MiFzApp).container
        val pending = goAsync()
        scope.launch {
            try {
                when (intent.action) {
                    ACTION_DONE -> {
                        val type = intent.getStringExtra(EXTRA_TYPE)?.let { n -> MaintenanceType.entries.firstOrNull { it.name == n } }
                        if (type != null) {
                            val km = container.odometer.currentEstimate().estimatedKm.takeIf { it > 0 }
                            container.maintenance.save(
                                MaintenanceEntity(
                                    type = type,
                                    date = LocalDate.now(container.clock),
                                    odometerKm = km,
                                    notes = "Registrado desde la notificación",
                                ),
                            )
                            NotificationHelper.showConfirmation(
                                context,
                                NotificationPlanner.ID_MAINTENANCE,
                                "¡Listo! ${type.label} quedó registrado",
                            )
                        }
                    }
                    ACTION_ODOMETER -> {
                        val text = RemoteInput.getResultsFromIntent(intent)?.getCharSequence(KEY_KM)?.toString().orEmpty()
                        val km = Format.digitsOnly(text, 7).toIntOrNull()
                        if (km != null) {
                            container.garage.updateOdometer(km)
                            NotificationHelper.showConfirmation(context, NotificationPlanner.ID_ODOMETER, "Kilometraje: ${Format.km(km)}")
                        } else {
                            NotificationManagerCompat.from(context).cancel(NotificationPlanner.ID_ODOMETER)
                        }
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_DONE = "com.fabian.mifz150.action.MAINTENANCE_DONE"
        const val ACTION_ODOMETER = "com.fabian.mifz150.action.UPDATE_ODOMETER"
        const val EXTRA_TYPE = "type"
        const val KEY_KM = "km"
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }
}
