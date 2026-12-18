package com.fabian.mifz150.ui.garage

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.fabian.mifz150.data.local.AttachmentOwner
import com.fabian.mifz150.data.local.DocumentEntity
import com.fabian.mifz150.data.repository.AttachmentRepository
import com.fabian.mifz150.ui.photos.FormPhotos
import com.fabian.mifz150.data.local.MotorcycleEntity
import com.fabian.mifz150.data.local.RiderEntity
import com.fabian.mifz150.data.repository.AppSettings
import com.fabian.mifz150.data.repository.GarageRepository
import com.fabian.mifz150.data.repository.MaintenanceRepository
import com.fabian.mifz150.data.repository.SettingsRepository
import com.fabian.mifz150.data.repository.ThemeMode
import com.fabian.mifz150.domain.DocumentType
import com.fabian.mifz150.domain.ExpiryCalculator
import com.fabian.mifz150.domain.ExpiryStatus
import com.fabian.mifz150.domain.MaintenanceType
import com.fabian.mifz150.domain.ServiceInterval
import com.fabian.mifz150.notifications.ReminderScheduler
import com.fabian.mifz150.ui.navigation.DocumentFormRoute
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

data class DocumentWithStatus(val document: DocumentEntity, val status: ExpiryStatus)

data class GarageState(
    val rider: RiderEntity? = null,
    val moto: MotorcycleEntity? = null,
    val documents: List<DocumentWithStatus> = emptyList(),
    val licenseStatus: ExpiryStatus? = null,
    val settings: AppSettings = AppSettings(),
)

class GarageViewModel(
    garage: GarageRepository,
    private val settingsRepository: SettingsRepository,
    private val scheduler: ReminderScheduler,
    clock: Clock,
) : ViewModel() {
    val state: StateFlow<GarageState> = combine(
        garage.rider,
        garage.motorcycle,
        garage.documents,
        settingsRepository.settings,
    ) { rider, moto, docs, settings ->
        val today = LocalDate.now(clock)
        GarageState(
            rider = rider,
            moto = moto,
            documents = docs.map { DocumentWithStatus(it, ExpiryCalculator.evaluate(it.expiresOn, today)) },
            licenseStatus = rider?.licenseExpiresOn?.let { ExpiryCalculator.evaluate(it, today) },
            settings = settings,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GarageState())

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setNotifications(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setNotificationsEnabled(enabled)
            if (enabled) scheduler.checkNow()
        }
    }
}

/** Para editar el dueño o la moto: carga una vez, deja editar y guarda. */
class RiderFormViewModel(private val garage: GarageRepository) : ViewModel() {
    private val _form = MutableStateFlow(RiderForm())
    val form: StateFlow<RiderForm> = _form.asStateFlow()
    private val _done = MutableStateFlow(false)
    val done: StateFlow<Boolean> = _done.asStateFlow()

    init {
        viewModelScope.launch { garage.rider.first()?.let { _form.value = RiderForm.from(it) } }
    }

    fun update(form: RiderForm) {
        _form.value = form
    }

    fun save() {
        val form = _form.value
        if (!form.isValid) return
        viewModelScope.launch {
            garage.saveRider(form.toEntity())
            _done.value = true
        }
    }
}

class MotoFormViewModel(private val garage: GarageRepository, attachments: AttachmentRepository) : ViewModel() {
    val photos = FormPhotos(attachments, AttachmentOwner.MOTO, viewModelScope)

    private var original = MotorcycleEntity()
    private val _form = MutableStateFlow(MotoForm())
    val form: StateFlow<MotoForm> = _form.asStateFlow()
    private val _done = MutableStateFlow(false)
    val done: StateFlow<Boolean> = _done.asStateFlow()

    init {
        viewModelScope.launch {
            garage.motorcycle.first()?.let {
                original = it
                _form.value = MotoForm.from(it)
            }
            photos.load(MotorcycleEntity.SINGLE_ID.toLong())
        }
    }

    fun update(form: MotoForm) {
        _form.value = form
    }

    fun save() {
        val form = _form.value
        if (!form.isValid) return
        viewModelScope.launch {
            garage.saveMotorcycle(form.toEntity(original))
            photos.commit(MotorcycleEntity.SINGLE_ID.toLong())
            _done.value = true
        }
    }
}

data class DocumentForm(
    val id: Long = 0,
    val type: DocumentType = DocumentType.SOAT,
    val number: String = "",
    val issuer: String = "",
    val issuedOn: LocalDate? = null,
    val expiresOn: LocalDate? = null,
    val cost: String = "",
    val notes: String = "",
) {
    val isValid: Boolean get() = !type.expires || expiresOn != null

    fun toEntity() = DocumentEntity(
        id = id,
        type = type,
        number = number.trim().ifEmpty { null },
        issuer = issuer.trim().ifEmpty { null },
        issuedOn = issuedOn,
        expiresOn = expiresOn,
        costCop = cost.toLongOrNull(),
        notes = notes.trim().ifEmpty { null },
    )
}

data class DocumentFormState(val form: DocumentForm = DocumentForm(), val isEditing: Boolean = false, val done: Boolean = false)

class DocumentFormViewModel(
    handle: SavedStateHandle,
    private val garage: GarageRepository,
    attachments: AttachmentRepository,
) : ViewModel() {
    val photos = FormPhotos(attachments, AttachmentOwner.DOCUMENT, viewModelScope)

    private val route = handle.toRoute<DocumentFormRoute>()
    private val _state = MutableStateFlow(DocumentFormState())
    val state: StateFlow<DocumentFormState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val existing = route.id.takeIf { it != 0L }?.let { garage.getDocument(it) }
            val form = existing?.let {
                DocumentForm(
                    it.id, it.type, it.number.orEmpty(), it.issuer.orEmpty(), it.issuedOn, it.expiresOn,
                    it.costCop?.toString().orEmpty(), it.notes.orEmpty(),
                )
            } ?: DocumentForm(type = route.type?.let { n -> DocumentType.entries.firstOrNull { it.name == n } } ?: DocumentType.SOAT)
            photos.load(route.id)
            _state.update { it.copy(form = form, isEditing = existing != null) }
        }
    }

    fun update(form: DocumentForm) = _state.update { it.copy(form = form) }

    /** Al poner la fecha de expedición del SOAT o la tecno, sugiere el vencimiento a un año. */
    fun updateIssued(date: LocalDate?) = _state.update {
        val form = it.form
        val suggested = if (form.expiresOn == null && date != null && form.type.expires) date.plusYears(1).minusDays(1) else form.expiresOn
        it.copy(form = form.copy(issuedOn = date, expiresOn = suggested))
    }

    fun save() {
        val form = _state.value.form
        if (!form.isValid) return
        viewModelScope.launch {
            val saved = garage.saveDocument(form.toEntity())
            photos.commit(if (form.id == 0L) saved else form.id)
            _state.update { it.copy(done = true) }
        }
    }

    fun delete() {
        val form = _state.value.form
        if (form.id == 0L) return
        viewModelScope.launch {
            garage.deleteDocument(form.toEntity())
            photos.deleteAll(form.id)
            _state.update { it.copy(done = true) }
        }
    }
}

class IntervalsViewModel(private val maintenance: MaintenanceRepository) : ViewModel() {
    val intervals: StateFlow<Map<MaintenanceType, ServiceInterval>> = maintenance.intervals
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    fun save(type: MaintenanceType, interval: ServiceInterval) {
        viewModelScope.launch { maintenance.setInterval(type, interval) }
    }

    fun reset(type: MaintenanceType) {
        viewModelScope.launch { maintenance.resetInterval(type) }
    }
}
