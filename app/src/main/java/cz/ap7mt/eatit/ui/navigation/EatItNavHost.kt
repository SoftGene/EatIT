package cz.ap7mt.eatit.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import cz.ap7mt.eatit.ui.batch.BatchDetailScreen
import cz.ap7mt.eatit.ui.batch.BatchFormScreen
import cz.ap7mt.eatit.ui.inventory.InventoryScreen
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
                onAddBatch = { navController.navigate(AddBatchRoute()) },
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
        composable<BatchDetailRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<BatchDetailRoute>()
            BatchDetailScreen(batchId = route.batchId, onBack = goBack)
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