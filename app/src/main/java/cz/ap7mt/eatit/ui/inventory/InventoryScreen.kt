package cz.ap7mt.eatit.ui.inventory

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.ap7mt.eatit.R
import cz.ap7mt.eatit.domain.model.Batch
import cz.ap7mt.eatit.domain.model.ConsumptionKind
import cz.ap7mt.eatit.domain.model.Location
import cz.ap7mt.eatit.ui.components.EmptyState
import cz.ap7mt.eatit.ui.components.TopLevelTopBar
import cz.ap7mt.eatit.ui.components.labelRes
import cz.ap7mt.eatit.ui.navigation.UsedUpResult

/** Entry point used by navigation: gets the ViewModel from Hilt and collects its state. */
@Composable
fun InventoryScreen(
    onOpenSettings: () -> Unit,
    onOpenBatch: (Long) -> Unit,
    onScan: () -> Unit,
    onAddManually: () -> Unit,
    onAddByBarcode: (String) -> Unit,
    usedUpResult: UsedUpResult,
    modifier: Modifier = Modifier,
    viewModel: InventoryViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Which of the "+" windows is open; kept across rotation.
    var showMenu by rememberSaveable { mutableStateOf(false) }
    var showBarcodeDialog by rememberSaveable { mutableStateOf(false) }

    // Take what the detail screen left, once.
    val usedUpProductId by usedUpResult.productId.collectAsStateWithLifecycle()
    LaunchedEffect(usedUpProductId) {
        usedUpProductId?.let {
            viewModel.onUsedUp(it)
            usedUpResult.clear()
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    state.restockOffer?.let { offer ->
        RestockSnackbar(
            offer = offer,
            hostState = snackbarHostState,
            onAccept = viewModel::acceptRestock,
            onDismiss = viewModel::dismissRestock,
        )
    }

    InventoryContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onFilterChange = viewModel::setFilter,
        onConsumeOne = viewModel::consumeOne,
        onOpenSettings = onOpenSettings,
        onOpenBatch = onOpenBatch,
        onAddBatch = { showMenu = true },
        modifier = modifier,
    )

    if (showMenu) {
        AddBatchSheet(
            onDismiss = { showMenu = false },
            onScan = {
                showMenu = false
                onScan()
            },
            onEnterBarcode = {
                showMenu = false
                showBarcodeDialog = true
            },
            onAddManually = {
                showMenu = false
                onAddManually()
            },
        )
    }
    if (showBarcodeDialog) {
        BarcodeDialog(
            onDismiss = { showBarcodeDialog = false },
            onConfirm = { code ->
                showBarcodeDialog = false
                onAddByBarcode(code)
            },
        )
    }
}

/**
 * "Došlo: {name}. Přidat na nákupní seznam?" The ViewModel forgets the offer only after the
 * snackbar is gone, so a rotation in the meantime shows it again instead of losing it.
 */
@Composable
private fun RestockSnackbar(
    offer: RestockOffer,
    hostState: SnackbarHostState,
    onAccept: (RestockOffer) -> Unit,
    onDismiss: (RestockOffer) -> Unit,
) {
    val message = stringResource(R.string.restock_offer, offer.productName)
    val add = stringResource(R.string.action_add)
    LaunchedEffect(offer) {
        val result = hostState.showSnackbar(
            message = message,
            actionLabel = add,
            withDismissAction = true,
            duration = SnackbarDuration.Long,
        )
        when (result) {
            SnackbarResult.ActionPerformed -> onAccept(offer)
            SnackbarResult.Dismissed -> onDismiss(offer)
        }
    }
}

/** The screen itself: draws [state] and reports clicks, knows nothing about the ViewModel. */
@Composable
private fun InventoryContent(
    state: InventoryUiState,
    snackbarHostState: SnackbarHostState,
    onFilterChange: (Location?) -> Unit,
    onConsumeOne: (Batch, ConsumptionKind) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenBatch: (Long) -> Unit,
    onAddBatch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { TopLevelTopBar(titleRes = R.string.tab_inventory, onOpenSettings = onOpenSettings) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddBatch) {
                Icon(painterResource(R.drawable.ic_add), contentDescription = stringResource(R.string.screen_add_batch))
            }
        },
    ) { innerPadding ->
        Column(
            Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            when {
                state.isLoading -> Unit
                state.isInventoryEmpty -> EmptyState(
                    title = stringResource(R.string.inventory_empty_title),
                    hint = stringResource(R.string.inventory_empty_hint),
                )
                else -> {
                    LocationFilterRow(selected = state.filter, onSelect = onFilterChange)
                    if (state.items.isEmpty()) {
                        EmptyState(title = stringResource(emptyPlaceRes(state.filter)))
                    } else {
                        LazyColumn(contentPadding = PaddingValues(bottom = 88.dp)) {
                            items(state.items, key = { it.batch.id }) { item ->
                                InventoryRow(
                                    item = item,
                                    onClick = { onOpenBatch(item.batch.id) },
                                    onConsumeOne = { kind -> onConsumeOne(item.batch, kind) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Chips "Vše / Lednice / Mrazák / Spíž"; null means all places. */
@Composable
private fun LocationFilterRow(selected: Location?, onSelect: (Location?) -> Unit) {
    Row(
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = selected == null,
            onClick = { onSelect(null) },
            label = { Text(stringResource(R.string.filter_all)) },
        )
        Location.entries.forEach { location ->
            FilterChip(
                selected = selected == location,
                onClick = { onSelect(location) },
                label = { Text(stringResource(location.labelRes())) },
            )
        }
    }
}

@StringRes
private fun emptyPlaceRes(filter: Location?): Int = when (filter) {
    Location.FRIDGE -> R.string.inventory_empty_fridge
    Location.FREEZER -> R.string.inventory_empty_freezer
    Location.PANTRY -> R.string.inventory_empty_pantry
    null -> R.string.inventory_empty_title
}
