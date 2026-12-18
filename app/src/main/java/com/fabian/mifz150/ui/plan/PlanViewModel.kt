package com.fabian.mifz150.ui.plan

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.fabian.mifz150.data.local.PlanItemEntity
import com.fabian.mifz150.data.local.PlanKind
import com.fabian.mifz150.data.repository.ShoppingRepository
import com.fabian.mifz150.domain.MotoPart
import com.fabian.mifz150.ui.navigation.PlanFormRoute
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate

data class PlanState(
    val kind: PlanKind = PlanKind.WISH,
    val pending: List<PlanItemEntity> = emptyList(),
    val done: List<PlanItemEntity> = emptyList(),
    val pendingCost: Long = 0,
    val loaded: Boolean = false,
)

class PlanViewModel(private val shopping: ShoppingRepository) : ViewModel() {
    private val kind = MutableStateFlow(PlanKind.WISH)

    val state: StateFlow<PlanState> = combine(shopping.planItems, kind) { items, k ->
        val ofKind = items.filter { it.kind == k }
        val pending = ofKind.filterNot { it.done }
        PlanState(
            kind = k,
            pending = pending,
            done = ofKind.filter { it.done },
            pendingCost = pending.sumOf { it.estimatedCostCop ?: 0 },
            loaded = true,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlanState())

    fun setKind(value: PlanKind) {
        kind.value = value
    }

    fun toggle(item: PlanItemEntity) {
        viewModelScope.launch { shopping.setDone(item, !item.done) }
    }

    fun markBought(item: PlanItemEntity, price: Long, brand: String?, store: String?) {
        viewModelScope.launch { shopping.markWishBought(item, price, brand, store) }
    }
}

data class PlanForm(
    val id: Long = 0,
    val kind: PlanKind = PlanKind.WISH,
    val title: String = "",
    val part: MotoPart? = null,
    val estimatedCost: String = "",
    val priority: Int = 1,
    val notes: String = "",
    val createdOn: LocalDate? = null,
    val done: Boolean = false,
    val completedOn: LocalDate? = null,
) {
    val isValid: Boolean get() = title.isNotBlank()

    fun toEntity(today: LocalDate) = PlanItemEntity(
        id = id,
        kind = kind,
        title = title.trim(),
        part = part,
        estimatedCostCop = estimatedCost.toLongOrNull(),
        priority = priority,
        done = done,
        createdOn = createdOn ?: today,
        completedOn = completedOn,
        notes = notes.trim().ifEmpty { null },
    )
}

data class PlanFormState(val form: PlanForm = PlanForm(), val isEditing: Boolean = false, val done: Boolean = false)

class PlanFormViewModel(
    handle: SavedStateHandle,
    private val shopping: ShoppingRepository,
    private val clock: Clock,
) : ViewModel() {
    private val route = handle.toRoute<PlanFormRoute>()
    private val _state = MutableStateFlow(PlanFormState())
    val state: StateFlow<PlanFormState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val existing = route.id.takeIf { it != 0L }?.let { shopping.getPlanItem(it) }
            val form = existing?.let {
                PlanForm(
                    it.id, it.kind, it.title, it.part, it.estimatedCostCop?.toString().orEmpty(), it.priority,
                    it.notes.orEmpty(), it.createdOn, it.done, it.completedOn,
                )
            } ?: PlanForm(kind = runCatching { PlanKind.valueOf(route.kind) }.getOrDefault(PlanKind.WISH))
            _state.update { it.copy(form = form, isEditing = existing != null) }
        }
    }

    fun update(form: PlanForm) = _state.update { it.copy(form = form) }

    fun save() {
        val form = _state.value.form
        if (!form.isValid) return
        viewModelScope.launch {
            shopping.savePlanItem(form.toEntity(LocalDate.now(clock)))
            _state.update { it.copy(done = true) }
        }
    }

    fun delete() {
        val form = _state.value.form
        if (form.id == 0L) return
        viewModelScope.launch {
            shopping.deletePlanItem(form.toEntity(LocalDate.now(clock)))
            _state.update { it.copy(done = true) }
        }
    }
}
