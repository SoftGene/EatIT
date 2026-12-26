package cz.ap7mt.eatit.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import cz.ap7mt.eatit.ui.batch.BatchDetailScreen
import cz.ap7mt.eatit.ui.batch.BatchFormScreen
import cz.ap7mt.eatit.ui.inventory.InventoryScreen
import cz.ap7mt.eatit.ui.scanner.BarcodeScannerScreen
import cz.ap7mt.eatit.ui.scanner.DateScannerScreen
import cz.ap7mt.eatit.ui.shopping.ShoppingScreen
import cz.ap7mt.eatit.ui.stats.StatsScreen
import cz.ap7mt.eatit.ui.settings.SettingsScreen

@Composable
fun EatItNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    val openSettings: () -> Unit = {
        navController.navigate(SettingsRoute) { launchSingleTop = true }
    }
    val goBack: () -> Unit = { navController.navigateUp() }
    val openDateScanner: () -> Unit = {
        navController.navigate(DateScannerRoute) { launchSingleTop = true }
    }

    NavHost(
        navController = navController,
        startDestination = InventoryRoute,
        modifier = modifier,
    ) {
        composable<InventoryRoute> { entry ->
            InventoryScreen(
                onOpenSettings = openSettings,
                onOpenBatch = { batchId -> navController.navigate(BatchDetailRoute(batchId)) },
                onScan = { navController.navigate(BarcodeScannerRoute) { launchSingleTop = true } },
                onAddManually = { navController.navigate(AddBatchRoute()) },
                onAddByBarcode = { code -> navController.navigate(AddBatchRoute(barcode = code)) },
                usedUpResult = remember(entry) { UsedUpResult(entry.savedStateHandle) },
            )
        }
        composable<ShoppingRoute> {
            ShoppingScreen(onOpenSettings = openSettings)
        }
        composable<StatsRoute> {
            StatsScreen(onOpenSettings = openSettings)
        }
        composable<SettingsRoute> {
            SettingsScreen(onBack = goBack)
        }
        // BatchDetailViewModel reads batchId from SavedStateHandle itself.
        composable<BatchDetailRoute> {
            BatchDetailScreen(
                onBack = goBack,
                onEdit = { batchId -> navController.navigate(EditBatchRoute(batchId)) },
                onGone = { usedUpProductId -> navController.closeDetail(usedUpProductId) },
            )
        }
        composable<BarcodeScannerRoute> {
            BarcodeScannerScreen(
                onScanned = { code -> navController.replaceScannerWith(AddBatchRoute(barcode = code)) },
                onBack = goBack,
                onEnterManually = { navController.replaceScannerWith(AddBatchRoute()) },
            )
        }
        // Both form routes use one screen; BatchFormViewModel reads batchId / barcode itself.
        composable<AddBatchRoute> { entry ->
            BatchFormScreen(
                onBack = goBack,
                onDone = goBack,
                onScanDate = openDateScanner,
                dateScanResult = remember(entry) { DateScanResult(entry.savedStateHandle) },
            )
        }
        composable<EditBatchRoute> { entry ->
            BatchFormScreen(
                onBack = goBack,
                onDone = goBack,
                onScanDate = openDateScanner,
                dateScanResult = remember(entry) { DateScanResult(entry.savedStateHandle) },
            )
        }
        composable<DateScannerRoute> {
            DateScannerScreen(
                onUseDate = { date -> navController.returnToForm { setDate(date) } },
                onBack = goBack,
                onEnterManually = { navController.returnToForm { askForCalendar() } },
            )
        }
    }
}

/**
 * Opens the form in place of the scanner, so "back" from the form goes to the inventory.
 * Does nothing when the scanner is already gone: two quick taps must not open two forms.
 */
private fun NavController.replaceScannerWith(form: AddBatchRoute) {
    if (currentDestination?.hasRoute<BarcodeScannerRoute>() != true) return
    navigate(form) {
        popUpTo<BarcodeScannerRoute> { inclusive = true }
    }
}

/** Closes the detail of a batch that is gone; the inventory under it offers to buy the used-up product. */
private fun NavController.closeDetail(usedUpProductId: Long?) {
    if (currentDestination?.hasRoute<BatchDetailRoute>() != true) return
    if (usedUpProductId != null) {
        previousBackStackEntry?.let { inventory -> UsedUpResult(inventory.savedStateHandle).set(usedUpProductId) }
    }
    popBackStack()
}

/** Closes the date scanner and leaves [result] for the form under it. A second quick tap does nothing. */
private fun NavController.returnToForm(result: DateScanResult.() -> Unit) {
    if (currentDestination?.hasRoute<DateScannerRoute>() != true) return
    previousBackStackEntry?.let { form -> DateScanResult(form.savedStateHandle).result() }
    popBackStack()
}
