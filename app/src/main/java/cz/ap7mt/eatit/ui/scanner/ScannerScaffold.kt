package cz.ap7mt.eatit.ui.scanner

import androidx.camera.compose.CameraXViewfinder
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import cz.ap7mt.eatit.R
import cz.ap7mt.eatit.ui.components.BackTopBar

/**
 * What both scanners share: the preview, or the reason why there is none,
 * and "Zadat ručně", which is there in every state. [result] is what the camera has found;
 * it is shown above that button while the camera works.
 */
@Composable
fun ScannerScaffold(
    title: String,
    access: CameraAccess,
    cameraState: ScannerCameraState,
    aim: Aim,
    onRunCamera: suspend (LifecycleOwner) -> Unit,
    onToggleTorch: () -> Unit,
    onAllow: () -> Unit,
    onBack: () -> Unit,
    onEnterManually: () -> Unit,
    modifier: Modifier = Modifier,
    result: @Composable () -> Unit = {},
) {
    Scaffold(
        modifier = modifier,
        topBar = { BackTopBar(title = title, onBack = onBack) },
        bottomBar = {
            Column(
                Modifier
                    .windowInsetsPadding(
                        ScaffoldDefaults.contentWindowInsets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                    )
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                if (access == CameraAccess.GRANTED && !cameraState.isFailed) result()
                OutlinedButton(onClick = onEnterManually, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.scanner_enter_manually))
                }
            }
        },
    ) { innerPadding ->
        Box(
            Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            when {
                access != CameraAccess.GRANTED -> CameraAccessMessage(access, onAllow)
                cameraState.isFailed -> ScannerMessage(stringResource(R.string.scanner_camera_failed))
                else -> {
                    CameraPreview(cameraState, onRunCamera)
                    AimOverlay(aim)
                    if (cameraState.hasTorch) {
                        TorchButton(
                            isOn = cameraState.isTorchOn,
                            onClick = onToggleTorch,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(16.dp),
                        )
                    }
                }
            }
        }
    }
}

/** The camera is open only while this is on the screen: leaving it cancels [onRunCamera]. */
@Composable
private fun CameraPreview(state: ScannerCameraState, onRunCamera: suspend (LifecycleOwner) -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) { onRunCamera(lifecycleOwner) }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        state.surfaceRequest?.let { request ->
            CameraXViewfinder(surfaceRequest = request, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun TorchButton(isOn: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    FilledTonalIconButton(onClick = onClick, modifier = modifier) {
        // The icon and its label say what the button will do.
        Icon(
            painter = painterResource(if (isOn) R.drawable.ic_flash_off else R.drawable.ic_flash_on),
            contentDescription = stringResource(if (isOn) R.string.scanner_torch_off else R.string.scanner_torch_on),
        )
    }
}

@Composable
private fun CameraAccessMessage(access: CameraAccess, onAllow: () -> Unit) {
    when (access) {
        CameraAccess.GRANTED -> Unit
        CameraAccess.NO_CAMERA -> ScannerMessage(stringResource(R.string.scanner_no_camera))
        CameraAccess.NOT_ASKED, CameraAccess.DENIED -> ScannerMessage(
            text = stringResource(R.string.scanner_permission_title),
            action = stringResource(R.string.action_allow),
            onAction = onAllow,
        )
        CameraAccess.BLOCKED -> ScannerMessage(
            text = stringResource(R.string.scanner_permission_title),
            hint = stringResource(R.string.scanner_permission_blocked),
            action = stringResource(R.string.action_open_settings),
            onAction = onAllow,
        )
    }
}

@Composable
private fun ScannerMessage(
    text: String,
    hint: String? = null,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        if (hint != null) {
            Text(
                text = hint,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        if (action != null) {
            Button(onClick = onAction) { Text(action) }
        }
    }
}
