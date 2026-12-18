package com.fabian.mifz150.domain

import java.time.LocalDate
import java.time.YearMonth

enum class ExpenseCategory(val label: String) {
    MAINTENANCE("Mantenimiento"),
    PURCHASES("Compras"),
    FUEL("Gasolina"),
    DOCUMENTS("Papeles"),
}

data class Expense(val date: LocalDate, val amount: Long, val category: ExpenseCategory, val part: MotoPart?)

data class MonthExpenses(val month: YearMonth, val byCategory: Map<ExpenseCategory, Long>) {
    val total: Long get() = byCategory.values.sum()
}

data class ExpenseSummary(
    val months: List<MonthExpenses>,
    val byCategory: Map<ExpenseCategory, Long>,
    val byPart: List<Pair<MotoPart, Long>>,
    val byYear: List<Pair<Int, Long>>,
    val total: Long,
    val monthlyAverage: Long,
    /** Todo lo gastado dividido entre los km rodados desde el primer registro. */
    val costPerKm: Double?,
)

object ExpenseCalculator {
    fun summarize(
        expenses: List<Expense>,
        today: LocalDate,
        kmRidden: Int?,
        monthsBack: Int = 12,
    ): ExpenseSummary {
        val current = YearMonth.from(today)
        val months = (monthsBack - 1 downTo 0).map { current.minusMonths(it.toLong()) }
        val byMonth = expenses.groupBy { YearMonth.from(it.date) }
        val monthly = months.map { month ->
            MonthExpenses(
                month,
                byMonth[month].orEmpty().groupBy { it.category }.mapValues { (_, list) -> list.sumOf { it.amount } },
            )
        }
        val total = expenses.sumOf { it.amount }
        val activeMonths = expenses.map { YearMonth.from(it.date) }.distinct().size
        return ExpenseSummary(
            months = monthly,
            byCategory = expenses.groupBy { it.category }.mapValues { (_, l) -> l.sumOf { it.amount } },
            byPart = expenses.filter { it.part != null }.groupBy { it.part!! }
                .map { (part, l) -> part to l.sumOf { it.amount } }
                .sortedByDescending { it.second },
            byYear = expenses.groupBy { it.date.year }.map { (y, l) -> y to l.sumOf { it.amount } }.sortedByDescending { it.first },
            total = total,
            monthlyAverage = if (activeMonths > 0) total / activeMonths else 0,
            costPerKm = kmRidden?.takeIf { it > 0 }?.let { total.toDouble() / it },
        )
    }
}
