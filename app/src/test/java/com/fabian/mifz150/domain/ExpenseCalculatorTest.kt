package com.fabian.mifz150.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class ExpenseCalculatorTest {
    private val today = LocalDate.of(2026, 12, 18)

    private val expenses = listOf(
        Expense(LocalDate.of(2026, 12, 2), 279_000, ExpenseCategory.PURCHASES, MotoPart.REAR_WHEEL),
        Expense(LocalDate.of(2026, 12, 10), 45_000, ExpenseCategory.MAINTENANCE, MotoPart.ENGINE),
        Expense(LocalDate.of(2026, 11, 5), 30_000, ExpenseCategory.FUEL, null),
        Expense(LocalDate.of(2025, 6, 1), 600_000, ExpenseCategory.DOCUMENTS, null),
    )

    @Test
    fun `arma los ultimos doce meses aunque esten vacios`() {
        val s = ExpenseCalculator.summarize(expenses, today, kmRidden = null)
        assertThat(s.months).hasSize(12)
        assertThat(s.months.last().month).isEqualTo(YearMonth.of(2026, 12))
        assertThat(s.months.last().total).isEqualTo(324_000)
        assertThat(s.months.first().total).isEqualTo(0)
    }

    @Test
    fun `totales por categoria, parte y año`() {
        val s = ExpenseCalculator.summarize(expenses, today, kmRidden = 1_000)
        assertThat(s.total).isEqualTo(954_000)
        assertThat(s.byCategory[ExpenseCategory.DOCUMENTS]).isEqualTo(600_000)
        assertThat(s.byPart.first()).isEqualTo(MotoPart.REAR_WHEEL to 279_000L)
        assertThat(s.byYear).containsExactly(2026 to 354_000L, 2025 to 600_000L).inOrder()
        assertThat(s.monthlyAverage).isEqualTo(954_000 / 3)
        assertThat(s.costPerKm).isWithin(0.01).of(954.0)
    }

    @Test
    fun `sin km rodados no calcula costo por km`() {
        assertThat(ExpenseCalculator.summarize(expenses, today, kmRidden = 0).costPerKm).isNull()
        assertThat(ExpenseCalculator.summarize(emptyList(), today, kmRidden = 10).monthlyAverage).isEqualTo(0)
    }
}
