package cz.ap7mt.eatit.ui.stats

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import cz.ap7mt.eatit.R
import cz.ap7mt.eatit.ui.components.ComingSoon
import cz.ap7mt.eatit.ui.components.TopLevelTopBar

@Composable
fun StatsScreen(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { TopLevelTopBar(titleRes = R.string.tab_stats, onOpenSettings = onOpenSettings) },
    ) { innerPadding ->
        ComingSoon(Modifier.padding(innerPadding))
    }
}