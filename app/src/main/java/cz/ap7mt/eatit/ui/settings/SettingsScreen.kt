package cz.ap7mt.eatit.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.ap7mt.eatit.R
import cz.ap7mt.eatit.domain.model.Settings
import cz.ap7mt.eatit.ui.components.BackTopBar

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier,
        topBar = { BackTopBar(title = stringResource(R.string.screen_settings), onBack = onBack) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.isLoading) return@Column

            Text(stringResource(R.string.settings_threshold_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.settings_threshold_hint), style = MaterialTheme.typography.bodyMedium)
            ThresholdPicker(selected = state.thresholdDays, onSelect = viewModel::setThresholdDays)

            HorizontalDivider(Modifier.padding(vertical = 8.dp))

            // Open Food Facts data is under ODbL, which asks for attribution.
            Text(stringResource(R.string.settings_data_source), style = MaterialTheme.typography.bodyMedium)
        }
    }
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
