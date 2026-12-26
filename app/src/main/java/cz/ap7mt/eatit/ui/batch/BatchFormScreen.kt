package cz.ap7mt.eatit.ui.batch

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.remember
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
import cz.ap7mt.eatit.ui.components.CountStepper
import cz.ap7mt.eatit.ui.components.ProductPhoto
import cz.ap7mt.eatit.ui.components.SuggestionList
import cz.ap7mt.eatit.ui.components.formatDate
import cz.ap7mt.eatit.ui.components.labelRes
import cz.ap7mt.eatit.ui.navigation.DateScanResult
import java.time.LocalDate

/** Add or edit form. [onDone] is called after saving, and when the edited batch is gone. */
@Composable
fun BatchFormScreen(
    onBack: () -> Unit,
    onDone: () -> Unit,
    onScanDate: () -> Unit,
    dateScanResult: DateScanResult,
    modifier: Modifier = Modifier,
    viewModel: BatchFormViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showCalendar by rememberSaveable { mutableStateOf(false) }

    // Take what the date scanner left, once.
    val scannedEpochDay by dateScanResult.scannedEpochDay.collectAsStateWithLifecycle()
    val openCalendar by dateScanResult.openCalendar.collectAsStateWithLifecycle()
    LaunchedEffect(scannedEpochDay, openCalendar) {
        scannedEpochDay?.let { viewModel.onDateScanned(LocalDate.ofEpochDay(it)) }
        if (openCalendar) showCalendar = true
        dateScanResult.clear()
    }

    // isDone is a one-time signal: leave the screen once it turns true.
    LaunchedEffect(state.isDone) {
        if (state.isDone) onDone()
    }

    // Why the barcode gave no product. The ViewModel forgets it only after the snackbar is gone:
    // clearing it earlier would change the effect key and cancel the snackbar at once.
    val snackbarHostState = remember { SnackbarHostState() }
    val lookupMessage = state.lookupError?.let { stringResource(it.messageRes()) }
    LaunchedEffect(lookupMessage) {
        if (lookupMessage != null) {
            snackbarHostState.showSnackbar(lookupMessage)
            viewModel.lookupErrorShown()
        }
    }

    BatchFormContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onNameChange = viewModel::onNameChange,
        onPickSuggestion = viewModel::pickSuggestion,
        onChangeProduct = viewModel::changeProduct,
        onLocationChange = viewModel::setLocation,
        onIncrement = viewModel::increment,
        onDecrement = viewModel::decrement,
        onExpiryChange = viewModel::setExpiryDate,
        showCalendar = showCalendar,
        onShowCalendarChange = { showCalendar = it },
        onScanDate = onScanDate,
        onSave = viewModel::save,
        modifier = modifier,
    )
}

@Composable
private fun BatchFormContent(
    state: BatchFormUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onNameChange: (String) -> Unit,
    onPickSuggestion: (Product) -> Unit,
    onChangeProduct: () -> Unit,
    onLocationChange: (Location) -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onExpiryChange: (LocalDate?) -> Unit,
    showCalendar: Boolean,
    onShowCalendarChange: (Boolean) -> Unit,
    onScanDate: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = stringResource(if (state.isEdit) R.string.screen_edit_batch else R.string.screen_add_batch)
    Scaffold(
        modifier = modifier,
        topBar = { BackTopBar(title = title, onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        if (state.isLoading) {
            // Looking the barcode up can take a few seconds on a slow network.
            Box(Modifier.padding(innerPadding).fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            ProductSection(state, onNameChange, onPickSuggestion, onChangeProduct)

            SectionLabel(R.string.form_location)
            LocationPicker(selected = state.location, onSelect = onLocationChange)

            SectionLabel(R.string.form_count)
            CountStepper(
                count = state.count,
                range = BatchFormViewModel.COUNT_RANGE,
                onDecrement = onDecrement,
                onIncrement = onIncrement,
            )

            SectionLabel(R.string.form_expiry)
            ExpiryField(
                date = state.expiryDate,
                onChange = onExpiryChange,
                showCalendar = showCalendar,
                onShowCalendarChange = onShowCalendarChange,
                onScan = onScanDate,
            )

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
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                ProductPhoto(url = product.imageUrl, size = 72.dp)
                Column {
                    Text(product.name, style = MaterialTheme.typography.titleLarge)
                    product.brand?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                }
            }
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
            // An unknown barcode is saved with the new product, so the user sees it is not lost.
            state.barcode?.let { code ->
                Text(
                    stringResource(R.string.form_barcode, code),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            SuggestionList(suggestions = state.suggestions, onPick = onPickSuggestion)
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

/**
 * Shows the date (or "Vybrat datum") and opens a calendar; the cross clears the date.
 * "Naskenovat datum" opens the camera; on a narrow screen it moves to the next line.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpiryField(
    date: LocalDate?,
    onChange: (LocalDate?) -> Unit,
    showCalendar: Boolean,
    onShowCalendarChange: (Boolean) -> Unit,
    onScan: () -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedButton(onClick = { onShowCalendarChange(true) }) {
            Text(date?.let { formatDate(it) } ?: stringResource(R.string.form_pick_date))
        }
        if (date != null) {
            IconButton(onClick = { onChange(null) }) {
                Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.form_clear_date))
            }
        }
        TextButton(onClick = onScan) { Text(stringResource(R.string.form_scan_date)) }
    }

    if (showCalendar) {
        // DatePicker works in UTC milliseconds; a LocalDate is converted at midnight UTC and back.
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = date?.let { it.toEpochDay() * MILLIS_PER_DAY })
        DatePickerDialog(
            onDismissRequest = { onShowCalendarChange(false) },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { onChange(LocalDate.ofEpochDay(it / MILLIS_PER_DAY)) }
                    onShowCalendarChange(false)
                }) { Text(stringResource(R.string.action_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { onShowCalendarChange(false) }) { Text(stringResource(R.string.action_cancel)) }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

private const val MILLIS_PER_DAY = 24 * 60 * 60 * 1000L

@StringRes
private fun LookupError.messageRes(): Int = when (this) {
    LookupError.NOT_FOUND -> R.string.lookup_not_found
    LookupError.NO_CONNECTION -> R.string.lookup_no_connection
    LookupError.RATE_LIMITED -> R.string.lookup_rate_limited
    LookupError.OTHER -> R.string.lookup_failed
}
