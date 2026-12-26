package cz.ap7mt.eatit.ui.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.ap7mt.eatit.R
import cz.ap7mt.eatit.domain.model.Settings
import cz.ap7mt.eatit.ui.components.BackTopBar
import android.provider.Settings as AndroidSettings

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Whatever the answer is, the ViewModel looks at what Android allows now.
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.setNotificationsEnabled(true)
    }
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshNotificationAccess()
        onPauseOrDispose { }
    }

    Scaffold(
        modifier = modifier,
        topBar = { BackTopBar(title = stringResource(R.string.screen_settings), onBack = onBack) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.isLoading) return@Column

            DigestSetting(
                state = state.digest,
                onChange = { enabled ->
                    // Before Android 13 there is no permission to ask for. If it is already given,
                    // the launcher answers at once, without a dialog.
                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        viewModel.setNotificationsEnabled(enabled)
                    }
                },
                onOpenSystemSettings = { context.openNotificationSettings() },
            )

            HorizontalDivider(Modifier.padding(vertical = 8.dp))

            Text(stringResource(R.string.settings_threshold_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.settings_threshold_hint), style = MaterialTheme.typography.bodyMedium)
            ThresholdPicker(selected = state.thresholdDays, onSelect = viewModel::setThresholdDays)

            HorizontalDivider(Modifier.padding(vertical = 8.dp))

            // ODbL (the data) and CC BY-SA (the photos) both ask to name the source.
            Text(stringResource(R.string.settings_data_source), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** The switch of the daily digest; when Android blocks notifications, it is off and says why. */
@Composable
private fun DigestSetting(
    state: DigestSwitch,
    onChange: (Boolean) -> Unit,
    onOpenSystemSettings: () -> Unit,
) {
    val isOn = state == DigestSwitch.ON
    // The whole row is one switch: easier to hit and read out by TalkBack with its label.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = isOn, role = Role.Switch, onValueChange = onChange),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.settings_digest_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.settings_digest_hint), style = MaterialTheme.typography.bodyMedium)
        }
        Switch(checked = isOn, onCheckedChange = null)
    }
    if (state == DigestSwitch.BLOCKED) {
        Text(
            text = stringResource(R.string.settings_digest_blocked),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
        OutlinedButton(onClick = onOpenSystemSettings) {
            Text(stringResource(R.string.action_open_settings))
        }
    }
}

private fun Context.openNotificationSettings() {
    startActivity(
        Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(AndroidSettings.EXTRA_APP_PACKAGE, packageName)
    )
}

/** "1 den / 2 dny / 3 dny / 5 dní". */
@Composable
private fun ThresholdPicker(selected: Int, onSelect: (Int) -> Unit) {
    val options = Settings.THRESHOLD_OPTIONS
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, days ->
            SegmentedButton(
                selected = days == selected,
                onClick = { onSelect(days) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
            ) {
                Text(pluralStringResource(R.plurals.settings_days, days, days))
            }
        }
    }
}
