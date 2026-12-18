package com.fabian.mifz150.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fabian.mifz150.data.local.DocumentEntity
import com.fabian.mifz150.data.local.MaintenanceEntity
import com.fabian.mifz150.data.local.MotorcycleEntity
import com.fabian.mifz150.data.local.PurchaseEntity
import com.fabian.mifz150.data.local.RiderEntity
import com.fabian.mifz150.data.repository.FuelRepository
import com.fabian.mifz150.data.repository.GarageRepository
import com.fabian.mifz150.data.repository.OdometerRepository
import com.fabian.mifz150.domain.FuelStats
import com.fabian.mifz150.domain.OdometerEstimate
import com.fabian.mifz150.data.repository.MaintenanceRepository
import com.fabian.mifz150.data.repository.SettingsRepository
import com.fabian.mifz150.data.repository.ShoppingRepository
import com.fabian.mifz150.domain.DueState
import com.fabian.mifz150.domain.ExpiryCalculator
import com.fabian.mifz150.domain.ExpiryState
import com.fabian.mifz150.domain.ExpiryStatus
import com.fabian.mifz150.domain.MotoLook
import com.fabian.mifz150.domain.MotoPart
import com.fabian.mifz150.domain.Reminder
import com.fabian.mifz150.domain.ReminderCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate

data class DocumentAlert(val document: DocumentEntity, val status: ExpiryStatus)

data class HomeState(
    val rider: RiderEntity? = null,
    val moto: MotorcycleEntity? = null,
    val selectedPart: MotoPart? = null,
    val reminders: List<Reminder> = emptyList(),
    val partStates: Map<MotoPart, DueState> = emptyMap(),
    val recentByPart: Map<MotoPart, List<MaintenanceEntity>> = emptyMap(),
    val purchasesByPart: Map<MotoPart, List<PurchaseEntity>> = emptyMap(),
    val documentAlerts: List<DocumentAlert> = emptyList(),
    val odometer: OdometerEstimate? = null,
    val fuel: FuelStats? = null,
) {
    val urgent: List<Reminder> get() = ReminderCalculator.mostUrgentFirst(reminders).filter { it.needsAttention }

    fun remindersFor(part: MotoPart) = reminders.filter { it.type.part == part }
}

class HomeViewModel(
    private val garage: GarageRepository,
    maintenance: MaintenanceRepository,
    shopping: ShoppingRepository,
    odometer: OdometerRepository,
    fuel: FuelRepository,
    private val settings: SettingsRepository,
    private val clock: Clock,
) : ViewModel() {
    /** Estilo y pintura de la moto 3D; se guardan para la próxima vez. */
    val look: StateFlow<MotoLook> = settings.motoLook.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MotoLook())

    fun setLook(look: MotoLook) {
        viewModelScope.launch { settings.setMotoLook(look) }
    }

    private val selected = MutableStateFlow<MotoPart?>(null)
    private val extras = combine(odometer.estimate, fuel.stats) { o, f -> o to f }

    private val profile = combine(garage.rider, garage.motorcycle, garage.documents) { r, m, d -> Triple(r, m, d) }

    private val base = combine(
        profile,
        maintenance.reminders,
        maintenance.records,
        shopping.purchases,
        selected,
    ) { (rider, moto, documents), reminders, records, purchases, part ->
        val today = LocalDate.now(clock)
        HomeState(
            rider = rider,
            moto = moto,
            selectedPart = part,
            reminders = reminders,
            partStates = partStates(reminders),
            recentByPart = records.groupBy { it.type.part }.mapValues { it.value.take(3) },
            purchasesByPart = purchases.filter { it.part != null }.groupBy { it.part!! }.mapValues { it.value.take(3) },
            documentAlerts = buildList {
                documents.forEach { doc ->
                    val status = ExpiryCalculator.evaluate(doc.expiresOn, today)
                    if (status.state == ExpiryState.EXPIRING_SOON || status.state == ExpiryState.EXPIRED) {
                        add(DocumentAlert(doc, status))
                    }
                }
            },
        )
    }

    val state: StateFlow<HomeState> = combine(base, extras) { home, (estimate, fuelStats) ->
        home.copy(odometer = estimate, fuel = fuelStats.takeIf { it.totalGallons > 0 })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeState())

    fun select(part: MotoPart?) {
        selected.value = part
    }

    fun updateOdometer(km: Int) {
        viewModelScope.launch { garage.updateOdometer(km) }
    }

    companion object {
        /** El estado de una parte es el peor de sus mantenimientos. */
        fun partStates(reminders: List<Reminder>): Map<MotoPart, DueState> =
            reminders.groupBy { it.type.part }.mapValues { (_, list) ->
                when {
                    list.any { it.state == DueState.OVERDUE } -> DueState.OVERDUE
                    list.any { it.state == DueState.SOON } -> DueState.SOON
                    list.any { it.state == DueState.NEVER_DONE } -> DueState.NEVER_DONE
                    list.any { it.state == DueState.OK } -> DueState.OK
                    else -> DueState.NO_INTERVAL
                }
            }
    }
}
