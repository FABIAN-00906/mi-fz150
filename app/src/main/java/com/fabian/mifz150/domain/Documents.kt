package com.fabian.mifz150.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class DocumentType(val label: String, val expires: Boolean) {
    SOAT("SOAT", true),
    TECNOMECANICA("Revisión técnico-mecánica", true),
    INSURANCE("Seguro todo riesgo", true),
    OTHER("Otro documento", false),
}

enum class ExpiryState { NO_DATE, VALID, EXPIRING_SOON, EXPIRED }

data class ExpiryStatus(val state: ExpiryState, val daysLeft: Long?)

object ExpiryCalculator {
    const val WARNING_DAYS = 30L

    fun evaluate(expiresOn: LocalDate?, today: LocalDate): ExpiryStatus {
        if (expiresOn == null) return ExpiryStatus(ExpiryState.NO_DATE, null)
        val daysLeft = ChronoUnit.DAYS.between(today, expiresOn)
        val state = when {
            daysLeft < 0 -> ExpiryState.EXPIRED
            daysLeft <= WARNING_DAYS -> ExpiryState.EXPIRING_SOON
            else -> ExpiryState.VALID
        }
        return ExpiryStatus(state, daysLeft)
    }
}
