package com.fabian.mifz150

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import com.fabian.mifz150.data.local.MiFzDatabase
import com.fabian.mifz150.data.repository.AttachmentRepository
import com.fabian.mifz150.data.repository.BackupRepository
import com.fabian.mifz150.data.repository.ExpensesRepository
import com.fabian.mifz150.data.repository.FuelRepository
import com.fabian.mifz150.data.repository.GarageRepository
import com.fabian.mifz150.data.repository.OdometerRepository
import com.fabian.mifz150.data.repository.MaintenanceRepository
import com.fabian.mifz150.data.repository.SettingsRepository
import com.fabian.mifz150.data.repository.ShoppingRepository
import com.fabian.mifz150.notifications.ReminderScheduler
import java.time.Clock

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

/** Dependencias de la app. Se crean una sola vez en [MiFzApp]. */
class AppContainer(context: Context, val clock: Clock = Clock.systemDefaultZone()) {
    val appContext: Context = context.applicationContext

    val database: MiFzDatabase by lazy { MiFzDatabase.build(appContext) }

    val odometer by lazy { OdometerRepository(database, clock) }
    val garage by lazy { GarageRepository(database, odometer, clock) }
    val maintenance by lazy { MaintenanceRepository(database, odometer, clock) }
    val fuel by lazy { FuelRepository(database, odometer, clock) }
    val attachments by lazy { AttachmentRepository(appContext, database, clock) }
    val expenses by lazy { ExpensesRepository(database, clock) }
    val backup by lazy { BackupRepository(database) { attachments.photosDir } }
    val shopping by lazy { ShoppingRepository(database, clock) }
    val settings by lazy { SettingsRepository(appContext.settingsDataStore) }
    val reminderScheduler by lazy { ReminderScheduler(appContext) }
}
