package cz.ap7mt.eatit.ui.scanner

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.ap7mt.eatit.R
import cz.ap7mt.eatit.ui.components.formatDate
import java.time.LocalDate

/**
 * Reads the expiry date from the packaging. Printed dates are often misread,
 * so the found date is only offered: the user confirms it with "Použít".
 */
@Composable
fun DateScannerScreen(
    onUseDate: (LocalDate) -> Unit,
    onBack: () -> Unit,
    onEnterManually: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DateScannerViewModel = hiltViewModel(),
) {
    val cameraState by viewModel.cameraState.collectAsStateWithLifecycle()
    val foundDate by viewModel.foundDate.collectAsStateWithLifecycle()
    val permission = rememberCameraPermission(viewModel.hasCamera)

    ScannerScaffold(
        title = stringResource(R.string.scanner_date_title),
        access = permission.access,
        cameraState = cameraState,
        aim = Aim(hint = stringResource(R.string.scanner_date_hint), aspectRatio = 3f),
        onRunCamera = viewModel::runCamera,
        onToggleTorch = viewModel::toggleTorch,
        onAllow = permission.onAllow,
        onBack = onBack,
        onEnterManually = onEnterManually,
        modifier = modifier,
        result = { FoundDate(date = foundDate, onUse = onUseDate) },
    )
}

/** Has the same height with and without a date, so the preview does not jump. */
@Composable
private fun FoundDate(date: LocalDate?, onUse: (LocalDate) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = date?.let { stringResource(R.string.scanner_date_found, formatDate(it)) }
                ?: stringResource(R.string.scanner_date_searching),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier
                .weight(1f)
                // TalkBack reads the date aloud when it appears.
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
        Button(onClick = { date?.let(onUse) }, enabled = date != null) {
            Text(stringResource(R.string.action_use))
        }
    }
}
