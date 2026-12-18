package com.fabian.mifz150.data.repository

import androidx.room.withTransaction
import com.fabian.mifz150.data.local.MiFzDatabase
import com.fabian.mifz150.data.local.PlanItemEntity
import com.fabian.mifz150.data.local.PlanKind
import com.fabian.mifz150.data.local.PurchaseEntity
import kotlinx.coroutines.flow.Flow
import java.time.Clock
import java.time.LocalDate

/** Compras hechas, cosas por comprar y pendientes por hacer. */
class ShoppingRepository(
    private val db: MiFzDatabase,
    private val clock: Clock,
) {
    private val purchaseDao = db.purchaseDao()
    private val planDao = db.planDao()

    val purchases: Flow<List<PurchaseEntity>> = purchaseDao.observeAll()
    val planItems: Flow<List<PlanItemEntity>> = planDao.observeAll()

    suspend fun getPurchase(id: Long) = purchaseDao.get(id)
    suspend fun savePurchase(purchase: PurchaseEntity) = purchaseDao.upsert(purchase)
    suspend fun deletePurchase(purchase: PurchaseEntity) = purchaseDao.delete(purchase)

    suspend fun getPlanItem(id: Long) = planDao.get(id)
    suspend fun savePlanItem(item: PlanItemEntity) = planDao.upsert(item)
    suspend fun deletePlanItem(item: PlanItemEntity) = planDao.delete(item)

    suspend fun setDone(item: PlanItemEntity, done: Boolean) {
        planDao.upsert(item.copy(done = done, completedOn = if (done) LocalDate.now(clock) else null))
    }

    /**
     * Marca algo de la lista de deseos como comprado y lo pasa a las compras
     * con el precio que se pagó.
     */
    suspend fun markWishBought(item: PlanItemEntity, pricePaid: Long, brand: String?, store: String?): Long =
        db.withTransaction {
            require(item.kind == PlanKind.WISH) { "Solo los deseos se pueden comprar" }
            val today = LocalDate.now(clock)
            planDao.upsert(item.copy(done = true, completedOn = today))
            purchaseDao.upsert(
                PurchaseEntity(
                    name = item.title,
                    brand = brand,
                    part = item.part,
                    priceCop = pricePaid,
                    date = today,
                    store = store,
                    notes = item.notes,
                ),
            )
        }
}
