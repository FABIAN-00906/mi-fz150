package com.fabian.mifz150.data.repository

import androidx.room.withTransaction
import com.fabian.mifz150.data.local.DocumentEntity
import com.fabian.mifz150.data.local.MiFzDatabase
import com.fabian.mifz150.data.local.MotorcycleEntity
import com.fabian.mifz150.data.local.RiderEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.LocalDate

/** Dueño, moto y papeles. */
class GarageRepository(
    private val db: MiFzDatabase,
    private val odometer: OdometerRepository,
    private val clock: Clock,
) {
    private val profileDao = db.profileDao()
    private val documentDao = db.documentDao()

    val rider: Flow<RiderEntity?> = profileDao.observeRider()
    val motorcycle: Flow<MotorcycleEntity?> = profileDao.observeMotorcycle()
    val documents: Flow<List<DocumentEntity>> = documentDao.observeAll()

    /** La app está configurada cuando ya hay dueño y moto guardados. */
    val isSetUp: Flow<Boolean> = combine(rider, motorcycle) { r, m -> r != null && m != null }
        .distinctUntilChanged()

    val odometerKm: Flow<Int> = motorcycle.map { it?.odometerKm ?: 0 }.distinctUntilChanged()

    suspend fun completeOnboarding(rider: RiderEntity, moto: MotorcycleEntity) = db.withTransaction {
        profileDao.upsertRider(rider.copy(id = RiderEntity.SINGLE_ID))
        profileDao.upsertMotorcycle(
            moto.copy(id = MotorcycleEntity.SINGLE_ID, odometerUpdatedOn = LocalDate.now(clock)),
        )
        odometer.record(moto.odometerKm)
    }

    suspend fun saveRider(rider: RiderEntity) = profileDao.upsertRider(rider.copy(id = RiderEntity.SINGLE_ID))

    /** Guarda los datos de la moto. Si cambió el kilometraje, queda anotado como lectura de hoy. */
    suspend fun saveMotorcycle(moto: MotorcycleEntity) = db.withTransaction {
        val previous = profileDao.getMotorcycle()
        val kmChanged = previous == null || previous.odometerKm != moto.odometerKm
        val today = LocalDate.now(clock)
        profileDao.upsertMotorcycle(
            moto.copy(
                id = MotorcycleEntity.SINGLE_ID,
                odometerUpdatedOn = if (kmChanged) today else moto.odometerUpdatedOn,
            ),
        )
        if (kmChanged) odometer.record(moto.odometerKm, today)
    }

    /** Actualiza el kilometraje. Nunca lo baja salvo que [allowDecrease] sea true (corrección manual). */
    suspend fun updateOdometer(km: Int, allowDecrease: Boolean = false) = db.withTransaction {
        val moto = profileDao.getMotorcycle() ?: return@withTransaction
        if (km >= moto.odometerKm || allowDecrease) {
            profileDao.upsertMotorcycle(
                moto.copy(odometerKm = km.coerceAtLeast(0), odometerUpdatedOn = LocalDate.now(clock)),
            )
            odometer.record(km.coerceAtLeast(0))
        }
    }

    suspend fun getDocument(id: Long) = documentDao.get(id)
    suspend fun saveDocument(document: DocumentEntity) = documentDao.upsert(document)
    suspend fun deleteDocument(document: DocumentEntity) = documentDao.delete(document)
}
