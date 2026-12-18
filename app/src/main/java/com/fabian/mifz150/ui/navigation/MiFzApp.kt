package com.fabian.mifz150.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Garage
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.fabian.mifz150.ui.expenses.ExpensesScreen
import com.fabian.mifz150.ui.fuel.FuelFormScreen
import com.fabian.mifz150.ui.fuel.FuelScreen
import com.fabian.mifz150.ui.garage.DocumentFormScreen
import com.fabian.mifz150.ui.garage.GarageScreen
import com.fabian.mifz150.ui.garage.IntervalsScreen
import com.fabian.mifz150.ui.garage.MotoFormScreen
import com.fabian.mifz150.ui.garage.RiderFormScreen
import com.fabian.mifz150.ui.history.HistoryScreen
import com.fabian.mifz150.ui.history.MaintenanceFormScreen
import com.fabian.mifz150.ui.home.HomeScreen
import com.fabian.mifz150.ui.plan.PlanFormScreen
import com.fabian.mifz150.ui.plan.PlanScreen
import com.fabian.mifz150.ui.purchases.PurchaseFormScreen
import com.fabian.mifz150.ui.purchases.PurchasesScreen
import kotlin.reflect.KClass

private data class Tab(val route: Any, val routeClass: KClass<*>, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(HomeRoute, HomeRoute::class, "Moto", Icons.Rounded.TwoWheeler),
    Tab(HistoryRoute, HistoryRoute::class, "Historial", Icons.Rounded.History),
    Tab(PurchasesRoute, PurchasesRoute::class, "Compras", Icons.Rounded.ShoppingBag),
    Tab(PlanRoute, PlanRoute::class, "Planes", Icons.Rounded.Checklist),
    Tab(GarageRoute, GarageRoute::class, "Garaje", Icons.Rounded.Garage),
)

@Composable
fun MiFzNavigation() {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val destination = entry?.destination
    val showBar = tabs.any { tab -> destination?.hierarchy?.any { it.hasRoute(tab.routeClass) } == true }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    tabs.forEach { tab ->
                        val selected = destination?.hierarchy?.any { it.hasRoute(tab.routeClass) } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = { nav.navigateToTab(tab.route) },
                            icon = { Icon(tab.icon, null) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = HomeRoute,
            enterTransition = { fadeIn(tween(220)) + slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(260)) { it / 8 } },
            exitTransition = { fadeOut(tween(160)) },
            popEnterTransition = { fadeIn(tween(220)) },
            popExitTransition = { fadeOut(tween(160)) + slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(260)) { it / 8 } },
        ) {
            graph(nav, padding)
        }
    }
}

private fun NavHostController.navigateToTab(route: Any) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private fun androidx.navigation.NavGraphBuilder.graph(nav: NavHostController, padding: PaddingValues) {
    val back: () -> Unit = { nav.popBackStack() }

    composable<HomeRoute> {
        HomeScreen(
            contentPadding = padding,
            onAddMaintenance = { nav.navigate(MaintenanceFormRoute(type = it?.name)) },
            onOpenMaintenance = { nav.navigate(MaintenanceFormRoute(id = it)) },
            onAddPurchase = { nav.navigate(PurchaseFormRoute(part = it?.name)) },
            onOpenPurchase = { nav.navigate(PurchaseFormRoute(id = it)) },
            onOpenDocument = { nav.navigate(DocumentFormRoute(id = it)) },
            onOpenFuel = { nav.navigate(FuelRoute) },
            onAddFuel = { nav.navigate(FuelFormRoute()) },
            onOpenExpenses = { nav.navigate(ExpensesRoute) },
        )
    }
    composable<HistoryRoute> {
        HistoryScreen(padding, onAdd = { nav.navigate(MaintenanceFormRoute()) }, onOpen = { nav.navigate(MaintenanceFormRoute(id = it)) })
    }
    composable<PurchasesRoute> {
        PurchasesScreen(
            padding,
            onAdd = { nav.navigate(PurchaseFormRoute()) },
            onOpen = { nav.navigate(PurchaseFormRoute(id = it)) },
            onOpenExpenses = { nav.navigate(ExpensesRoute) },
        )
    }
    composable<PlanRoute> {
        PlanScreen(padding, onAdd = { nav.navigate(PlanFormRoute(kind = it.name)) }, onOpen = { nav.navigate(PlanFormRoute(id = it)) })
    }
    composable<GarageRoute> {
        GarageScreen(
            contentPadding = padding,
            onEditRider = { nav.navigate(RiderFormRoute) },
            onEditMoto = { nav.navigate(MotoFormRoute) },
            onOpenDocument = { nav.navigate(DocumentFormRoute(id = it)) },
            onAddDocument = { nav.navigate(DocumentFormRoute(type = it.name)) },
            onOpenIntervals = { nav.navigate(IntervalsRoute) },
        )
    }
    composable<MaintenanceFormRoute> { MaintenanceFormScreen(onDone = back) }
    composable<PurchaseFormRoute> { PurchaseFormScreen(onDone = back) }
    composable<PlanFormRoute> { PlanFormScreen(onDone = back) }
    composable<DocumentFormRoute> { DocumentFormScreen(onDone = back) }
    composable<RiderFormRoute> { RiderFormScreen(onDone = back) }
    composable<MotoFormRoute> { MotoFormScreen(onDone = back) }
    composable<IntervalsRoute> { IntervalsScreen(onBack = back) }
    composable<FuelRoute> {
        FuelScreen(onBack = back, onAdd = { nav.navigate(FuelFormRoute()) }, onOpen = { nav.navigate(FuelFormRoute(id = it)) })
    }
    composable<FuelFormRoute> { FuelFormScreen(onDone = back) }
    composable<ExpensesRoute> { ExpensesScreen(onBack = back) }
}
