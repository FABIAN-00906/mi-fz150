package com.fabian.mifz150.data.local

import androidx.room.TypeConverter
import com.fabian.mifz150.domain.DocumentType
import com.fabian.mifz150.domain.MaintenanceType
import com.fabian.mifz150.domain.MotoPart
import java.time.LocalDate

class Converters {
    @TypeConverter fun dateToEpochDay(date: LocalDate?): Long? = date?.toEpochDay()
    @TypeConverter fun epochDayToDate(value: Long?): LocalDate? = value?.let(LocalDate::ofEpochDay)

    @TypeConverter fun typeToName(type: MaintenanceType?): String? = type?.name
    @TypeConverter fun nameToType(name: String?): MaintenanceType? =
        name?.let { runCatching { MaintenanceType.valueOf(it) }.getOrDefault(MaintenanceType.OTHER) }

    @TypeConverter fun partToName(part: MotoPart?): String? = part?.name
    @TypeConverter fun nameToPart(name: String?): MotoPart? =
        name?.let { runCatching { MotoPart.valueOf(it) }.getOrDefault(MotoPart.GENERAL) }

    @TypeConverter fun docTypeToName(type: DocumentType?): String? = type?.name
    @TypeConverter fun nameToDocType(name: String?): DocumentType? =
        name?.let { runCatching { DocumentType.valueOf(it) }.getOrDefault(DocumentType.OTHER) }

    @TypeConverter fun kindToName(kind: PlanKind?): String? = kind?.name
    @TypeConverter fun nameToKind(name: String?): PlanKind? = name?.let(PlanKind::valueOf)

    @TypeConverter fun ownerToName(owner: AttachmentOwner?): String? = owner?.name
    @TypeConverter fun nameToOwner(name: String?): AttachmentOwner? = name?.let(AttachmentOwner::valueOf)
}
