package cz.ap7mt.eatit.ui.batch

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import cz.ap7mt.eatit.R
import cz.ap7mt.eatit.ui.components.BackTopBar
import cz.ap7mt.eatit.ui.components.ComingSoon

@Composable
fun BatchDetailScreen(
    batchId: Long,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { BackTopBar(title = stringResource(R.string.screen_batch_detail), onBack = onBack) },
    ) { innerPadding ->
        ComingSoon(Modifier.padding(innerPadding)) {
            Text(stringResource(R.string.placeholder_batch_id, batchId))
        }
    }
}