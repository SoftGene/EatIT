package cz.ap7mt.eatit.ui.navigation

import androidx.compose.runtime.Composable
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

    NavHost(
        navController = navController,
        startDestination = InventoryRoute,
        modifier = modifier,
    ) {
        composable<InventoryRoute> {
            InventoryScreen(
                onOpenSettings = openSettings,
                onOpenBatch = { batchId -> navController.navigate(BatchDetailRoute(batchId)) },
                onScan = { navController.navigate(BarcodeScannerRoute) { launchSingleTop = true } },
                onAddManually = { navController.navigate(AddBatchRoute()) },
                onAddByBarcode = { code -> navController.navigate(AddBatchRoute(barcode = code)) },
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
                onGone = goBack,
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
        composable<AddBatchRoute> {
            BatchFormScreen(onBack = goBack, onDone = goBack)
        }
        composable<EditBatchRoute> {
            BatchFormScreen(onBack = goBack, onDone = goBack)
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
