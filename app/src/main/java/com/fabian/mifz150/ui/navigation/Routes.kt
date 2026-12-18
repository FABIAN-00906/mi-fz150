package com.fabian.mifz150.ui.navigation

import kotlinx.serialization.Serializable

@Serializable data object HomeRoute
@Serializable data object HistoryRoute
@Serializable data object PurchasesRoute
@Serializable data object PlanRoute
@Serializable data object GarageRoute

/** [type] es el nombre de un MaintenanceType para crear uno nuevo ya escogido. */
@Serializable data class MaintenanceFormRoute(val id: Long = 0, val type: String? = null)

@Serializable data class PurchaseFormRoute(val id: Long = 0, val part: String? = null)

@Serializable data class PlanFormRoute(val id: Long = 0, val kind: String = "WISH")

@Serializable data class DocumentFormRoute(val id: Long = 0, val type: String? = null)

@Serializable data object RiderFormRoute
@Serializable data object MotoFormRoute
@Serializable data object IntervalsRoute

@Serializable data object FuelRoute
@Serializable data class FuelFormRoute(val id: Long = 0)
@Serializable data object ExpensesRoute
