package com.fabian.mifz150.data.repository

import androidx.room.withTransaction
import com.fabian.mifz150.data.local.IntervalOverrideEntity
import com.fabian.mifz150.data.local.MaintenanceEntity
import com.fabian.mifz150.data.local.MiFzDatabase
import com.fabian.mifz150.domain.LastService
import com.fabian.mifz150.domain.MaintenanceType
import com.fabian.mifz150.domain.Reminder
import com.fabian.mifz150.domain.ReminderCalculator
import com.fabian.mifz150.domain.ServiceInterval
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.LocalDate

class MaintenanceRepository(
    private val db: MiFzDatabase,
    private val odometer: OdometerRepository,
    private val clock: Clock,
) {
    private val dao = db.maintenanceDao()
    private val profileDao = db.profileDao()

    val records: Flow<List<MaintenanceEntity>> = dao.observeAll()

    val intervals: Flow<Map<MaintenanceType, ServiceInterval>> =
        dao.observeOverrides().map(::resolveIntervals)

    /**
     * Estado de cada tipo de mantenimiento según el kilometraje estimado de hoy (el real,
     * o más si por el ritmo de uso ya debe ir más adelante) y la fecha de hoy.
     */
    val reminders: Flow<List<Reminder>> = combine(
        records,
        intervals,
        odometer.estimate,
    ) { records, intervals, estimate ->
        buildReminders(records, intervals, estimate.estimatedKm, LocalDate.now(clock))
    }

    suspend fun currentReminders(): List<Reminder> = buildReminders(
        dao.getAll(),
        resolveIntervals(dao.getOverrides()),
        odometer.currentEstimate().estimatedKm,
        LocalDate.now(clock),
    )

    suspend fun get(id: Long) = dao.get(id)

    /** Guarda el registro y, si trae un kilometraje mayor al actual, sube el odómetro de la moto. */
    suspend fun save(record: MaintenanceEntity): Long = db.withTransaction {
        val id = dao.upsert(record)
        val km = record.odometerKm
        if (km != null) odometer.record(km, record.date)
        val moto = profileDao.getMotorcycle()
        if (km != null && moto != null && km > moto.odometerKm) {
            profileDao.upsertMotorcycle(moto.copy(odometerKm = km, odometerUpdatedOn = LocalDate.now(clock)))
        }
        if (record.id == 0L) id else record.id
    }

    suspend fun delete(record: MaintenanceEntity) = dao.delete(record)

    suspend fun setInterval(type: MaintenanceType, interval: ServiceInterval) {
        if (interval == type.defaultInterval) {
            dao.deleteOverride(type)
        } else {
            dao.upsertOverride(IntervalOverrideEntity(type, interval.km, interval.days))
        }
    }

    suspend fun resetInterval(type: MaintenanceType) = dao.deleteOverride(type)

    companion object {
        fun resolveIntervals(overrides: List<IntervalOverrideEntity>): Map<MaintenanceType, ServiceInterval> {
            val byType = overrides.associateBy { it.type }
            return MaintenanceType.entries.associateWith { type ->
                byType[type]?.let { ServiceInterval(it.intervalKm, it.intervalDays) } ?: type.defaultInterval
            }
        }

        fun buildReminders(
            records: List<MaintenanceEntity>,
            intervals: Map<MaintenanceType, ServiceInterval>,
            currentKm: Int,
            today: LocalDate,
        ): List<Reminder> {
            val latest = latestByType(records)
            return MaintenanceType.entries.map { type ->
                ReminderCalculator.evaluate(
                    type = type,
                    interval = intervals[type] ?: type.defaultInterval,
                    last = latest[type]?.let { LastService(it.date, it.odometerKm) },
                    currentKm = currentKm,
                    today = today,
                )
            }
        }

        /** El registro más reciente de cada tipo (por fecha y luego por kilometraje). */
        fun latestByType(records: List<MaintenanceEntity>): Map<MaintenanceType, MaintenanceEntity> =
            records.groupBy { it.type }.mapValues { (_, list) ->
                list.maxWith(compareBy<MaintenanceEntity> { it.date }.thenBy { it.odometerKm ?: -1 }.thenBy { it.id })
            }
    }
}
