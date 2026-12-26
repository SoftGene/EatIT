package cz.ap7mt.eatit.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailDefaults
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import cz.ap7mt.eatit.ui.navigation.EatItNavHost
import cz.ap7mt.eatit.ui.navigation.TopLevelDestination

/** Tabs are under the content, or beside it when the screen is low (a phone on its side). */
@Composable
fun EatItApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val showTabs = TopLevelDestination.entries.any { tab ->
        currentDestination?.hasRoute(tab.route::class) == true
    }
    val isLow = LocalConfiguration.current.screenHeightDp < LOW_SCREEN_DP

    Row {
        if (showTabs && isLow) TabRail(currentDestination, navController::openTab)
        Scaffold(
            // The rail already keeps clear of the camera cutout on its side.
            modifier = if (showTabs && isLow) {
                Modifier.consumeWindowInsets(NavigationRailDefaults.windowInsets.only(WindowInsetsSides.Start))
            } else {
                Modifier
            },
            // Screens draw their own top bars, so the outer Scaffold must not add system insets.
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = { if (showTabs && !isLow) TabBar(currentDestination, navController::openTab) },
        ) { innerPadding ->
            EatItNavHost(
                navController = navController,
                modifier = Modifier
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding),
            )
        }
    }
}

/** Material calls a window "compact" below this height; every phone in landscape is. */
private const val LOW_SCREEN_DP = 480

@Composable
private fun TabBar(current: NavDestination?, onOpen: (TopLevelDestination) -> Unit) {
    NavigationBar {
        TopLevelDestination.entries.forEach { tab ->
            NavigationBarItem(
                selected = tab.isOpen(current),
                onClick = { onOpen(tab) },
                icon = { TabIcon(tab) },
                label = {
                    // One line, so the icons stay in one row: large text shrinks when it does not fit.
                    Text(
                        text = stringResource(tab.labelRes),
                        maxLines = 1,
                        softWrap = false,
                        autoSize = TextAutoSize.StepBased(minFontSize = 6.sp, maxFontSize = 12.sp),
                    )
                },
            )
        }
    }
}

@Composable
private fun TabRail(current: NavDestination?, onOpen: (TopLevelDestination) -> Unit) {
    NavigationRail(
        Modifier
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
    ) {
        TopLevelDestination.entries.forEach { tab ->
            NavigationRailItem(
                selected = tab.isOpen(current),
                onClick = { onOpen(tab) },
                icon = { TabIcon(tab) },
                label = { Text(stringResource(tab.labelRes), textAlign = TextAlign.Center) },
            )
        }
    }
}

/** The label under the icon says the same, so a screen reader skips the icon. */
@Composable
private fun TabIcon(tab: TopLevelDestination) = Icon(painterResource(tab.iconRes), contentDescription = null)

private fun TopLevelDestination.isOpen(current: NavDestination?): Boolean =
    current?.hierarchy?.any { it.hasRoute(route::class) } == true

private fun NavHostController.openTab(tab: TopLevelDestination) = navigate(tab.route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}
