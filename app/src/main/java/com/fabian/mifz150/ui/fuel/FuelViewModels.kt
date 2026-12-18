package com.fabian.mifz150.ui.fuel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.fabian.mifz150.data.local.AttachmentOwner
import com.fabian.mifz150.data.local.FuelEntity
import com.fabian.mifz150.data.repository.AttachmentRepository
import com.fabian.mifz150.data.repository.FuelRepository
import com.fabian.mifz150.data.repository.OdometerRepository
import com.fabian.mifz150.domain.FuelStats
import com.fabian.mifz150.domain.FuelCalculator
import com.fabian.mifz150.ui.navigation.FuelFormRoute
import com.fabian.mifz150.ui.photos.FormPhotos
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate

data class FuelState(
    val fills: List<FuelEntity> = emptyList(),
    val stats: FuelStats = FuelCalculator.stats(emptyList()),
    /** Consumo de cada tanqueada llena, por id, para mostrarlo en la lista. */
    val kmPerGallonById: Map<Long, Double> = emptyMap(),
    val loaded: Boolean = false,
)

class FuelViewModel(fuel: FuelRepository) : ViewModel() {
    val state: StateFlow<FuelState> = combine(fuel.fills, fuel.stats) { fills, stats ->
        val byKm = fills.associateBy { it.odometerKm to it.date }
        FuelState(
            fills = fills,
            stats = stats,
            kmPerGallonById = stats.segments.mapNotNull { seg ->
                byKm[seg.to.odometerKm to seg.to.date]?.let { it.id to seg.kmPerGallon }
            }.toMap(),
            loaded = true,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FuelState())
}

/** Acepta "1,85" o "1.85". */
fun parseGallons(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 && it < 100 }

data class FuelForm(
    val id: Long = 0,
    val date: LocalDate? = null,
    val odometerKm: String = "",
    val gallons: String = "",
    val total: String = "",
    val fullTank: Boolean = true,
    val station: String = "",
    val notes: String = "",
) {
    val isValid: Boolean
        get() = date != null && odometerKm.toIntOrNull() != null && parseGallons(gallons) != null && total.toLongOrNull() != null

    val pricePerGallon: Long?
        get() {
            val g = parseGallons(gallons) ?: return null
            val t = total.toLongOrNull() ?: return null
            return (t / g).toLong()
        }

    fun toEntity() = FuelEntity(
        id = id,
        date = requireNotNull(date),
        odometerKm = requireNotNull(odometerKm.toIntOrNull()),
        gallons = requireNotNull(parseGallons(gallons)),
        totalCop = requireNotNull(total.toLongOrNull()),
        fullTank = fullTank,
        station = station.trim().ifEmpty { null },
        notes = notes.trim().ifEmpty { null },
    )
}

data class FuelFormState(val form: FuelForm = FuelForm(), val isEditing: Boolean = false, val done: Boolean = false)

class FuelFormViewModel(
    handle: SavedStateHandle,
    private val fuel: FuelRepository,
    odometer: OdometerRepository,
    attachments: AttachmentRepository,
    clock: Clock,
) : ViewModel() {
    private val route = handle.toRoute<FuelFormRoute>()
    private val _state = MutableStateFlow(FuelFormState())
    val state: StateFlow<FuelFormState> = _state.asStateFlow()
    val photos = FormPhotos(attachments, AttachmentOwner.FUEL, viewModelScope)

    init {
        viewModelScope.launch {
            val existing = route.id.takeIf { it != 0L }?.let { fuel.get(it) }
            val form = existing?.let {
                FuelForm(
                    it.id, it.date, it.odometerKm.toString(), it.gallons.toString().removeSuffix(".0"),
                    it.totalCop.toString(), it.fullTank, it.station.orEmpty(), it.notes.orEmpty(),
                )
            } ?: FuelForm(
                date = LocalDate.now(clock),
                odometerKm = odometer.estimate.first().lastKnownKm.takeIf { it > 0 }?.toString().orEmpty(),
            )
            photos.load(route.id)
            _state.update { it.copy(form = form, isEditing = existing != null) }
        }
    }

    fun update(form: FuelForm) = _state.update { it.copy(form = form) }

    fun save() {
        val form = _state.value.form
        if (!form.isValid) return
        viewModelScope.launch {
            val id = fuel.save(form.toEntity())
            photos.commit(id)
            _state.update { it.copy(done = true) }
        }
    }

    fun delete() {
        val form = _state.value.form
        if (form.id == 0L) return
        viewModelScope.launch {
            fuel.delete(form.toEntity())
            photos.deleteAll(form.id)
            _state.update { it.copy(done = true) }
        }
    }
}
