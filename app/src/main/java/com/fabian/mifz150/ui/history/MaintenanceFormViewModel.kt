package com.fabian.mifz150.ui.history

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.fabian.mifz150.data.local.AttachmentOwner
import com.fabian.mifz150.data.local.MaintenanceEntity
import com.fabian.mifz150.data.repository.AttachmentRepository
import com.fabian.mifz150.ui.photos.FormPhotos
import com.fabian.mifz150.data.repository.GarageRepository
import com.fabian.mifz150.data.repository.MaintenanceRepository
import com.fabian.mifz150.domain.MaintenanceType
import com.fabian.mifz150.ui.navigation.MaintenanceFormRoute
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate

data class MaintenanceForm(
    val id: Long = 0,
    val type: MaintenanceType? = null,
    val date: LocalDate? = null,
    val odometerKm: String = "",
    val cost: String = "",
    val place: String = "",
    val notes: String = "",
) {
    val isValid: Boolean get() = type != null && date != null

    fun toEntity() = MaintenanceEntity(
        id = id,
        type = requireNotNull(type),
        date = requireNotNull(date),
        odometerKm = odometerKm.toIntOrNull(),
        costCop = cost.toLongOrNull(),
        place = place.trim().ifEmpty { null },
        notes = notes.trim().ifEmpty { null },
    )
}

data class MaintenanceFormState(
    val form: MaintenanceForm = MaintenanceForm(),
    val isEditing: Boolean = false,
    val currentKm: Int = 0,
    val done: Boolean = false,
)

class MaintenanceFormViewModel(
    handle: SavedStateHandle,
    private val repository: MaintenanceRepository,
    garage: GarageRepository,
    attachments: AttachmentRepository,
    clock: Clock,
) : ViewModel() {
    val photos = FormPhotos(attachments, AttachmentOwner.MAINTENANCE, viewModelScope)

    private val route = handle.toRoute<MaintenanceFormRoute>()
    private val _state = MutableStateFlow(MaintenanceFormState())
    val state: StateFlow<MaintenanceFormState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val currentKm = garage.odometerKm.first()
            val existing = route.id.takeIf { it != 0L }?.let { repository.get(it) }
            val form = existing?.let {
                MaintenanceForm(
                    id = it.id,
                    type = it.type,
                    date = it.date,
                    odometerKm = it.odometerKm?.toString().orEmpty(),
                    cost = it.costCop?.toString().orEmpty(),
                    place = it.place.orEmpty(),
                    notes = it.notes.orEmpty(),
                )
            } ?: MaintenanceForm(
                type = route.type?.let { name -> MaintenanceType.entries.firstOrNull { it.name == name } },
                date = LocalDate.now(clock),
                odometerKm = currentKm.takeIf { it > 0 }?.toString().orEmpty(),
            )
            photos.load(route.id)
            _state.update { it.copy(form = form, isEditing = existing != null, currentKm = currentKm) }
        }
    }

    fun update(form: MaintenanceForm) = _state.update { it.copy(form = form) }

    fun save() {
        val form = _state.value.form
        if (!form.isValid) return
        viewModelScope.launch {
            val id = repository.save(form.toEntity())
            photos.commit(id)
            _state.update { it.copy(done = true) }
        }
    }

    fun delete() {
        val form = _state.value.form
        if (form.id == 0L) return
        viewModelScope.launch {
            repository.delete(form.toEntity())
            photos.deleteAll(form.id)
            _state.update { it.copy(done = true) }
        }
    }
}
