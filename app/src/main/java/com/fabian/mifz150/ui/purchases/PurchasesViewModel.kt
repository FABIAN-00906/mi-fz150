package com.fabian.mifz150.ui.purchases

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.fabian.mifz150.data.local.AttachmentOwner
import com.fabian.mifz150.data.local.PurchaseEntity
import com.fabian.mifz150.data.repository.AttachmentRepository
import com.fabian.mifz150.ui.photos.FormPhotos
import com.fabian.mifz150.data.repository.ShoppingRepository
import com.fabian.mifz150.domain.MotoPart
import com.fabian.mifz150.ui.navigation.PurchaseFormRoute
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate

data class PurchasesState(
    val purchases: List<PurchaseEntity> = emptyList(),
    val total: Long = 0,
    val thisYear: Long = 0,
    val byPart: List<Pair<MotoPart?, Long>> = emptyList(),
    val loaded: Boolean = false,
)

class PurchasesViewModel(shopping: ShoppingRepository, clock: Clock) : ViewModel() {
    val state: StateFlow<PurchasesState> = shopping.purchases.map { list ->
        val year = LocalDate.now(clock).year
        PurchasesState(
            purchases = list,
            total = list.sumOf { it.priceCop },
            thisYear = list.filter { it.date.year == year }.sumOf { it.priceCop },
            byPart = list.groupBy { it.part }.map { (part, items) -> part to items.sumOf { it.priceCop } }
                .sortedByDescending { it.second },
            loaded = true,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PurchasesState())
}

data class PurchaseForm(
    val id: Long = 0,
    val name: String = "",
    val brand: String = "",
    val part: MotoPart? = null,
    val price: String = "",
    val date: LocalDate? = null,
    val store: String = "",
    val notes: String = "",
) {
    val isValid: Boolean get() = name.isNotBlank() && price.toLongOrNull() != null && date != null

    fun toEntity() = PurchaseEntity(
        id = id,
        name = name.trim(),
        brand = brand.trim().ifEmpty { null },
        part = part,
        priceCop = requireNotNull(price.toLongOrNull()),
        date = requireNotNull(date),
        store = store.trim().ifEmpty { null },
        notes = notes.trim().ifEmpty { null },
    )
}

data class PurchaseFormState(val form: PurchaseForm = PurchaseForm(), val isEditing: Boolean = false, val done: Boolean = false)

class PurchaseFormViewModel(
    handle: SavedStateHandle,
    private val shopping: ShoppingRepository,
    attachments: AttachmentRepository,
    clock: Clock,
) : ViewModel() {
    val photos = FormPhotos(attachments, AttachmentOwner.PURCHASE, viewModelScope)

    private val route = handle.toRoute<PurchaseFormRoute>()
    private val _state = MutableStateFlow(PurchaseFormState())
    val state: StateFlow<PurchaseFormState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val existing = route.id.takeIf { it != 0L }?.let { shopping.getPurchase(it) }
            val form = existing?.let {
                PurchaseForm(it.id, it.name, it.brand.orEmpty(), it.part, it.priceCop.toString(), it.date, it.store.orEmpty(), it.notes.orEmpty())
            } ?: PurchaseForm(
                part = route.part?.let { name -> MotoPart.entries.firstOrNull { it.name == name } },
                date = LocalDate.now(clock),
            )
            photos.load(route.id)
            _state.update { it.copy(form = form, isEditing = existing != null) }
        }
    }

    fun update(form: PurchaseForm) = _state.update { it.copy(form = form) }

    fun save() {
        val form = _state.value.form
        if (!form.isValid) return
        viewModelScope.launch {
            val saved = shopping.savePurchase(form.toEntity())
            photos.commit(if (form.id == 0L) saved else form.id)
            _state.update { it.copy(done = true) }
        }
    }

    fun delete() {
        val form = _state.value.form
        if (form.id == 0L) return
        viewModelScope.launch {
            shopping.deletePurchase(form.toEntity())
            photos.deleteAll(form.id)
            _state.update { it.copy(done = true) }
        }
    }
}
