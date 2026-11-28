package cz.ap7mt.eatit.ui.inventory

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import cz.ap7mt.eatit.R
import cz.ap7mt.eatit.ui.components.ComingSoon
import cz.ap7mt.eatit.ui.components.TopLevelTopBar

// Temporary: opens a detail with an argument until the real inventory list exists (block 3).
private const val SAMPLE_BATCH_ID = 1L

@Composable
fun InventoryScreen(
    onOpenSettings: () -> Unit,
    onOpenBatch: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { TopLevelTopBar(titleRes = R.string.tab_inventory, onOpenSettings = onOpenSettings) },
    ) { innerPadding ->
        ComingSoon(Modifier.padding(innerPadding)) {
            Button(onClick = { onOpenBatch(SAMPLE_BATCH_ID) }) {
                Text(stringResource(R.string.debug_open_sample_batch))
            }
        }
    }
}