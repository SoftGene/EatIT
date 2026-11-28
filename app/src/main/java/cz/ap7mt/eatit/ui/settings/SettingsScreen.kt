package cz.ap7mt.eatit.ui.settings

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import cz.ap7mt.eatit.R
import cz.ap7mt.eatit.ui.components.BackTopBar
import cz.ap7mt.eatit.ui.components.ComingSoon

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { BackTopBar(title = stringResource(R.string.screen_settings), onBack = onBack) },
    ) { innerPadding ->
        ComingSoon(Modifier.padding(innerPadding))
    }
}