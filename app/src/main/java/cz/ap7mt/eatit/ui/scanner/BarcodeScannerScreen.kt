package cz.ap7mt.eatit.ui.scanner

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.ap7mt.eatit.R

@Composable
fun BarcodeScannerScreen(
    onScanned: (String) -> Unit,
    onBack: () -> Unit,
    onEnterManually: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BarcodeScannerViewModel = hiltViewModel(),
) {
    val cameraState by viewModel.cameraState.collectAsStateWithLifecycle()
    val scannedCode by viewModel.scannedCode.collectAsStateWithLifecycle()
    val permission = rememberCameraPermission(viewModel.hasCamera)

    // The code is set once, so the screen is left once too.
    LaunchedEffect(scannedCode) {
        scannedCode?.let(onScanned)
    }

    ScannerScaffold(
        title = stringResource(R.string.scanner_barcode_title),
        access = permission.access,
        cameraState = cameraState,
        onRunCamera = viewModel::runCamera,
        onAllow = permission.onAllow,
        onBack = onBack,
        onEnterManually = onEnterManually,
        modifier = modifier,
    )
}
