package com.fabian.mifz150.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fabian.mifz150.data.local.MaintenanceEntity
import com.fabian.mifz150.data.repository.MaintenanceRepository
import com.fabian.mifz150.domain.MotoPart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.YearMonth

data class HistoryState(
    val filter: MotoPart? = null,
    val months: List<Pair<YearMonth, List<MaintenanceEntity>>> = emptyList(),
    val totalSpent: Long = 0,
    val count: Int = 0,
    val loaded: Boolean = false,
)

class HistoryViewModel(maintenance: MaintenanceRepository) : ViewModel() {
    private val filter = MutableStateFlow<MotoPart?>(null)

    val state: StateFlow<HistoryState> = combine(maintenance.records, filter) { records, part ->
        val filtered = if (part == null) records else records.filter { it.type.part == part }
        HistoryState(
            filter = part,
            months = filtered.groupBy { YearMonth.from(it.date) }.toList(),
            totalSpent = filtered.sumOf { it.costCop ?: 0 },
            count = filtered.size,
            loaded = true,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryState())

    fun setFilter(part: MotoPart?) {
        filter.value = part
    }
}
