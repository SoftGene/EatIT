package cz.ap7mt.eatit.ui.batch

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.ap7mt.eatit.R
import cz.ap7mt.eatit.domain.model.Location
import cz.ap7mt.eatit.domain.model.Product
import cz.ap7mt.eatit.ui.components.BackTopBar
import cz.ap7mt.eatit.ui.components.formatDate
import cz.ap7mt.eatit.ui.components.labelRes
import java.time.LocalDate

/** Add or edit form. [onDone] is called after saving, and when the edited batch is gone. */
@Composable
fun BatchFormScreen(
    onBack: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BatchFormViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // isDone is a one-time signal: leave the screen once it turns true.
    LaunchedEffect(state.isDone) {
        if (state.isDone) onDone()
    }

    BatchFormContent(
        state = state,
        onBack = onBack,
        onNameChange = viewModel::onNameChange,
        onPickSuggestion = viewModel::pickSuggestion,
        onChangeProduct = viewModel::changeProduct,
        onLocationChange = viewModel::setLocation,
        onIncrement = viewModel::increment,
        onDecrement = viewModel::decrement,
        onExpiryChange = viewModel::setExpiryDate,
        onSave = viewModel::save,
        modifier = modifier,
    )
}

@Composable
private fun BatchFormContent(
    state: BatchFormUiState,
    onBack: () -> Unit,
    onNameChange: (String) -> Unit,
    onPickSuggestion: (Product) -> Unit,
    onChangeProduct: () -> Unit,
    onLocationChange: (Location) -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onExpiryChange: (LocalDate?) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = stringResource(if (state.isEdit) R.string.screen_edit_batch else R.string.screen_add_batch)
    Scaffold(
        modifier = modifier,
        topBar = { BackTopBar(title = title, onBack = onBack) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            if (state.isLoading) return@Column

            ProductSection(state, onNameChange, onPickSuggestion, onChangeProduct)

            SectionLabel(R.string.form_location)
            LocationPicker(selected = state.location, onSelect = onLocationChange)

            SectionLabel(R.string.form_count)
            CountStepper(count = state.count, onIncrement = onIncrement, onDecrement = onDecrement)

            SectionLabel(R.string.form_expiry)
            ExpiryField(date = state.expiryDate, onChange = onExpiryChange)

            Button(
                onClick = onSave,
                enabled = state.canSave,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.action_save))
            }
        }
    }
}

/** A fixed product (known barcode or editing), or a name field with suggestions. */
@Composable
private fun ProductSection(
    state: BatchFormUiState,
    onNameChange: (String) -> Unit,
    onPickSuggestion: (Product) -> Unit,
    onChangeProduct: () -> Unit,
) {
    val product = state.product
    if (product != null) {
        Column {
            Text(product.name, style = MaterialTheme.typography.titleLarge)
            product.brand?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            if (!state.isEdit) {
                TextButton(onClick = onChangeProduct) {
                    Text(stringResource(R.string.form_change_product))
                }
            }
        }
    } else {
        Column {
            OutlinedTextField(
                value = state.name,
                onValueChange = onNameChange,
                label = { Text(stringResource(R.string.form_name)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
            state.suggestions.forEach { suggestion ->
                ListItem(
                    modifier = Modifier.clickable { onPickSuggestion(suggestion) },
                    supportingContent = suggestion.brand?.let { brand -> { Text(brand) } },
                ) {
                    Text(suggestion.name)
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(textRes: Int) {
    Text(stringResource(textRes), style = MaterialTheme.typography.titleSmall)
}

/** Lednice / Mrazák / Spíž as one segmented button row. */
@Composable
private fun LocationPicker(selected: Location, onSelect: (Location) -> Unit) {
    val places = Location.entries
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        places.forEachIndexed { index, location ->
            SegmentedButton(
                selected = location == selected,
                onClick = { onSelect(location) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = places.size),
            ) {
                Text(stringResource(location.labelRes()))
            }
        }
    }
}

@Composable
private fun CountStepper(count: Int, onIncrement: () -> Unit, onDecrement: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onDecrement, enabled = count > BatchFormViewModel.COUNT_RANGE.first) {
            Icon(painterResource(R.drawable.ic_remove), contentDescription = stringResource(R.string.form_decrease))
        }
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        IconButton(onClick = onIncrement, enabled = count < BatchFormViewModel.COUNT_RANGE.last) {
            Icon(painterResource(R.drawable.ic_add), contentDescription = stringResource(R.string.form_increase))
        }
    }
}

/** Shows the date (or "Vybrat datum") and opens a calendar; the cross clears the date. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpiryField(date: LocalDate?, onChange: (LocalDate?) -> Unit) {
    var showPicker by rememberSaveable { mutableStateOf(false) }

    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = { showPicker = true }) {
            Text(date?.let { formatDate(it) } ?: stringResource(R.string.form_pick_date))
        }
        if (date != null) {
            IconButton(onClick = { onChange(null) }) {
                Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.form_clear_date))
            }
        }
    }

    if (showPicker) {
        // DatePicker works in UTC milliseconds; a LocalDate is converted at midnight UTC and back.
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = date?.let { it.toEpochDay() * MILLIS_PER_DAY })
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { onChange(LocalDate.ofEpochDay(it / MILLIS_PER_DAY)) }
                    showPicker = false
                }) { Text(stringResource(R.string.action_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

private const val MILLIS_PER_DAY = 24 * 60 * 60 * 1000L
