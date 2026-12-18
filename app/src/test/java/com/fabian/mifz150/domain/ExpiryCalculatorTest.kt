package com.fabian.mifz150.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

class ExpiryCalculatorTest {
    private val today = LocalDate.of(2026, 12, 18)

    @Test
    fun estados() {
        assertThat(ExpiryCalculator.evaluate(null, today).state).isEqualTo(ExpiryState.NO_DATE)
        assertThat(ExpiryCalculator.evaluate(today.plusDays(60), today).state).isEqualTo(ExpiryState.VALID)
        assertThat(ExpiryCalculator.evaluate(today.plusDays(30), today).state).isEqualTo(ExpiryState.EXPIRING_SOON)
        assertThat(ExpiryCalculator.evaluate(today, today).state).isEqualTo(ExpiryState.EXPIRING_SOON)
        assertThat(ExpiryCalculator.evaluate(today.minusDays(1), today).state).isEqualTo(ExpiryState.EXPIRED)
        assertThat(ExpiryCalculator.evaluate(today.plusDays(10), today).daysLeft).isEqualTo(10)
    }
}
