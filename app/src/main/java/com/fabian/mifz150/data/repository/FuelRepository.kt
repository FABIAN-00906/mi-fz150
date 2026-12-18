package com.fabian.mifz150.data.repository

import androidx.room.withTransaction
import com.fabian.mifz150.data.local.FuelEntity
import com.fabian.mifz150.data.local.MiFzDatabase
import com.fabian.mifz150.domain.FuelCalculator
import com.fabian.mifz150.domain.FuelFill
import com.fabian.mifz150.domain.FuelStats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.LocalDate

class FuelRepository(
    private val db: MiFzDatabase,
    private val odometer: OdometerRepository,
    private val clock: Clock,
) {
    private val dao = db.fuelDao()

    val fills: Flow<List<FuelEntity>> = dao.observeAll()
    val stats: Flow<FuelStats> = fills.map { FuelCalculator.stats(it.map(FuelEntity::toFill)) }

    suspend fun get(id: Long) = dao.get(id)

    /** Guarda la tanqueada y, si el kilometraje es mayor al de la moto, lo actualiza. */
    suspend fun save(fuel: FuelEntity): Long = db.withTransaction {
        val id = dao.upsert(fuel)
        odometer.record(fuel.odometerKm, fuel.date)
        val moto = db.profileDao().getMotorcycle()
        if (moto != null && fuel.odometerKm > moto.odometerKm) {
            db.profileDao().upsertMotorcycle(moto.copy(odometerKm = fuel.odometerKm, odometerUpdatedOn = LocalDate.now(clock)))
        }
        if (fuel.id == 0L) id else fuel.id
    }

    suspend fun delete(fuel: FuelEntity) = dao.delete(fuel)
}

fun FuelEntity.toFill() = FuelFill(date, odometerKm, gallons, totalCop, fullTank)
