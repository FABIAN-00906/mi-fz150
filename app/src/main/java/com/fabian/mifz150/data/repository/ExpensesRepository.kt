package com.fabian.mifz150.data.repository

import com.fabian.mifz150.data.local.DocumentEntity
import com.fabian.mifz150.data.local.FuelEntity
import com.fabian.mifz150.data.local.MaintenanceEntity
import com.fabian.mifz150.data.local.MiFzDatabase
import com.fabian.mifz150.data.local.PurchaseEntity
import com.fabian.mifz150.domain.Expense
import com.fabian.mifz150.domain.ExpenseCalculator
import com.fabian.mifz150.domain.ExpenseCategory
import com.fabian.mifz150.domain.ExpenseSummary
import com.fabian.mifz150.domain.MotoPart
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.Clock
import java.time.LocalDate

/** Junta todo lo que se ha gastado en la moto: mantenimientos, compras, gasolina y papeles. */
class ExpensesRepository(db: MiFzDatabase, private val clock: Clock) {

    val summary: Flow<ExpenseSummary> = combine(
        db.maintenanceDao().observeAll(),
        db.purchaseDao().observeAll(),
        db.fuelDao().observeAll(),
        db.documentDao().observeAll(),
        db.odometerDao().observeAll(),
    ) { maintenance, purchases, fuel, documents, readings ->
        val kms = readings.map { it.km }
        ExpenseCalculator.summarize(
            expenses = toExpenses(maintenance, purchases, fuel, documents),
            today = LocalDate.now(clock),
            kmRidden = if (kms.size >= 2) kms.max() - kms.min() else null,
        )
    }

    companion object {
        fun toExpenses(
            maintenance: List<MaintenanceEntity>,
            purchases: List<PurchaseEntity>,
            fuel: List<FuelEntity>,
            documents: List<DocumentEntity>,
        ): List<Expense> = buildList {
            maintenance.forEach { m ->
                m.costCop?.takeIf { it > 0 }?.let { add(Expense(m.date, it, ExpenseCategory.MAINTENANCE, m.type.part)) }
            }
            purchases.forEach { add(Expense(it.date, it.priceCop, ExpenseCategory.PURCHASES, it.part ?: MotoPart.GENERAL)) }
            fuel.forEach { add(Expense(it.date, it.totalCop, ExpenseCategory.FUEL, MotoPart.TANK)) }
            documents.forEach { d ->
                val cost = d.costCop?.takeIf { it > 0 } ?: return@forEach
                add(Expense(d.issuedOn ?: d.expiresOn?.minusYears(1) ?: return@forEach, cost, ExpenseCategory.DOCUMENTS, null))
            }
        }
    }
}
