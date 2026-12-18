package com.fabian.mifz150.data.repository

import com.fabian.mifz150.data.local.MiFzDatabase
import com.fabian.mifz150.data.local.MotorcycleEntity
import com.fabian.mifz150.data.local.OdometerReadingEntity
import com.fabian.mifz150.domain.OdometerEstimate
import com.fabian.mifz150.domain.OdometerEstimator
import com.fabian.mifz150.domain.OdometerReading
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import java.time.Clock
import java.time.LocalDate

/** Historial del tablero y estimación del kilometraje de hoy. */
class OdometerRepository(private val db: MiFzDatabase, private val clock: Clock) {
    private val dao = db.odometerDao()

    val estimate: Flow<OdometerEstimate> = combine(dao.observeAll(), db.profileDao().observeMotorcycle()) { readings, moto ->
        estimateFrom(readings, moto, LocalDate.now(clock))
    }.distinctUntilChanged()

    suspend fun currentEstimate(): OdometerEstimate =
        estimateFrom(dao.getAll(), db.profileDao().getMotorcycle(), LocalDate.now(clock))

    /** Anota una lectura del tablero. Se llama desde transacciones de otros repositorios. */
    suspend fun record(km: Int, date: LocalDate = LocalDate.now(clock)) {
        dao.insert(OdometerReadingEntity(date = date, km = km))
    }

    companion object {
        fun estimateFrom(readings: List<OdometerReadingEntity>, moto: MotorcycleEntity?, today: LocalDate): OdometerEstimate {
            val all = readings.map { OdometerReading(it.date, it.km) } +
                listOfNotNull(moto?.let { OdometerReading(it.odometerUpdatedOn ?: today, it.odometerKm) })
            return OdometerEstimator.estimate(all, today)
        }
    }
}
