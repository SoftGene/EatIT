package cz.ap7mt.eatit.ui.batch

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.ap7mt.eatit.R
import cz.ap7mt.eatit.domain.model.Batch
import cz.ap7mt.eatit.domain.model.ConsumptionKind
import cz.ap7mt.eatit.domain.model.ExpiryStatus
import cz.ap7mt.eatit.ui.components.BackTopBar
import cz.ap7mt.eatit.ui.components.CountStepper
import cz.ap7mt.eatit.ui.components.ProductPhoto
import cz.ap7mt.eatit.ui.components.StatusLabel
import cz.ap7mt.eatit.ui.components.expiryLabel
import cz.ap7mt.eatit.ui.components.formatDate
import cz.ap7mt.eatit.ui.components.isUrgent
import cz.ap7mt.eatit.ui.components.labelRes
import java.time.LocalDate

/**
 * Detail of one batch. [onGone] is called when the batch no longer exists: with the product id
 * when it was used up here, with null when it was deleted.
 */
@Composable
fun BatchDetailScreen(
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onGone: (usedUpProductId: Long?) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BatchDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.isGone) {
        if (state.isGone) onGone(state.usedUpProductId)
    }

    // The ViewModel forgets the message only after the snackbar is gone (see BatchFormScreen).
    val snackbarHostState = remember { SnackbarHostState() }
    val shoppingMessage = state.shoppingMessage?.let { stringResource(it.textRes()) }
    LaunchedEffect(shoppingMessage) {
        if (shoppingMessage != null) {
            snackbarHostState.showSnackbar(shoppingMessage)
            viewModel.shoppingMessageShown()
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = { BackTopBar(title = stringResource(R.string.screen_batch_detail), onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        val batch = state.batch ?: return@Scaffold
        BatchDetailContent(
            batch = batch,
            expiryText = expiryLabel(state.status, state.daysLeft, batch.expiryDate),
            status = state.status,
            onConsume = viewModel::consume,
            onEdit = { onEdit(batch.id) },
            onDelete = viewModel::delete,
            onAddToShoppingList = viewModel::addToShoppingList,
            modifier = Modifier.padding(innerPadding),
        )
    }
}

@Composable
private fun BatchDetailContent(
    batch: Batch,
    expiryText: String,
    status: ExpiryStatus,
    onConsume: (Int, ConsumptionKind) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAddToShoppingList: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Which dialog is open; rememberSaveable keeps it open after rotation.
    var consumeKind by rememberSaveable { mutableStateOf<ConsumptionKind?>(null) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            ProductPhoto(url = batch.product.imageUrl, size = 96.dp)
            Column {
                Text(batch.product.name, style = MaterialTheme.typography.headlineSmall)
                batch.product.brand?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
            }
        }

        InfoRow(R.string.form_location, stringResource(batch.location.labelRes()))
        InfoRow(R.string.form_count, stringResource(R.string.batch_count, batch.count))
        Expiry(status = status, text = expiryText, date = batch.expiryDate)

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { consumeKind = ConsumptionKind.EATEN }) {
                Text(stringResource(R.string.action_eaten))
            }
            Button(onClick = { consumeKind = ConsumptionKind.THROWN }) {
                Text(stringResource(R.string.action_thrown))
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onEdit) { Text(stringResource(R.string.action_edit)) }
            OutlinedButton(onClick = { confirmDelete = true }) { Text(stringResource(R.string.action_delete)) }
        }
        OutlinedButton(onClick = onAddToShoppingList) { Text(stringResource(R.string.action_to_shopping_list)) }
    }

    consumeKind?.let { kind ->
        ConsumeDialog(
            kind = kind,
            max = batch.count,
            onConfirm = { count ->
                onConsume(count, kind)
                consumeKind = null
            },
            onDismiss = { consumeKind = null },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_title)) },
            text = { Text(stringResource(R.string.delete_text)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@StringRes
private fun ShoppingMessage.textRes(): Int = when (this) {
    ShoppingMessage.ADDED -> R.string.shopping_added
    ShoppingMessage.ALREADY_THERE -> R.string.shopping_already_there
}

@Composable
private fun InfoRow(@StringRes labelRes: Int, value: String) {
    Row {
        Text(
            stringResource(labelRes),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier
                .padding(end = 8.dp)
                .alignByBaseline(),
        )
        Text(value, Modifier.alignByBaseline())
    }
}

/** "Prošlé 14. 11. 2026": an urgent label does not say the date, so it stands next to it. */
@Composable
private fun Expiry(status: ExpiryStatus, text: String, date: LocalDate?) {
    if (!status.isUrgent || date == null) {
        Text(text)
        return
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        StatusLabel(status, text)
        Text(formatDate(date))
    }
}

/** "Kolik kusů?" with a 1…[max] stepper; the confirm button says what happens (Snědeno / Vyhozeno). */
@Composable
private fun ConsumeDialog(
    kind: ConsumptionKind,
    max: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var count by rememberSaveable { mutableIntStateOf(1) }
    val actionRes = if (kind == ConsumptionKind.EATEN) R.string.action_eaten else R.string.action_thrown

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.consume_title)) },
        text = {
            CountStepper(
                count = count,
                range = 1..max,
                onDecrement = { count-- },
                onIncrement = { count++ },
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(count) }) { Text(stringResource(actionRes)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}
