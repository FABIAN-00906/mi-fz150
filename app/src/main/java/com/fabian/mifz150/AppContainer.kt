package com.fabian.mifz150

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import com.fabian.mifz150.data.local.MiFzDatabase
import com.fabian.mifz150.data.repository.GarageRepository
import com.fabian.mifz150.data.repository.MaintenanceRepository
import com.fabian.mifz150.data.repository.SettingsRepository
import com.fabian.mifz150.data.repository.ShoppingRepository
import com.fabian.mifz150.notifications.ReminderScheduler
import java.time.Clock

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

/** Dependencias de la app. Se crean una sola vez en [MiFzApp]. */
class AppContainer(context: Context, val clock: Clock = Clock.systemDefaultZone()) {
    private val appContext = context.applicationContext

    val database: MiFzDatabase by lazy { MiFzDatabase.build(appContext) }

    val garage by lazy { GarageRepository(database, clock) }
    val maintenance by lazy { MaintenanceRepository(database, clock) }
    val shopping by lazy { ShoppingRepository(database, clock) }
    val settings by lazy { SettingsRepository(appContext.settingsDataStore) }
    val reminderScheduler by lazy { ReminderScheduler(appContext) }
}
