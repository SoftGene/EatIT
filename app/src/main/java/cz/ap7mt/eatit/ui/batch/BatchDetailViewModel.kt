package cz.ap7mt.eatit.ui.batch

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.ap7mt.eatit.domain.expiry.expiryStatus
import cz.ap7mt.eatit.domain.model.Batch
import cz.ap7mt.eatit.domain.model.ConsumptionKind
import cz.ap7mt.eatit.domain.model.ExpiryStatus
import cz.ap7mt.eatit.domain.repository.InventoryRepository
import cz.ap7mt.eatit.domain.repository.SettingsRepository
import cz.ap7mt.eatit.domain.repository.ShoppingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject

data class BatchDetailUiState(
    val isLoading: Boolean = true,
    val batch: Batch? = null,
    val status: ExpiryStatus = ExpiryStatus.NO_DATE,
    /** Days until the expiry date (negative when expired), null without a date. */
    val daysLeft: Long? = null,
    /** The batch no longer exists (used up, deleted, or a wrong id): the screen closes. */
    val isGone: Boolean = false,
    /** Set together with [isGone] when the last pieces were eaten or thrown away here. */
    val usedUpProductId: Long? = null,
    /** Result of "Na nákupní seznam"; shown once in a snackbar, then cleared. */
    val shoppingMessage: ShoppingMessage? = null,
)

enum class ShoppingMessage { ADDED, ALREADY_THERE }

@HiltViewModel
class BatchDetailViewModel @Inject constructor(
    private val inventoryRepository: InventoryRepository,
    private val shoppingRepository: ShoppingRepository,
    settingsRepository: SettingsRepository,
    private val clock: Clock,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    // Argument of BatchDetailRoute, stored by Navigation under the property name.
    private val batchId: Long = checkNotNull(savedStateHandle[ARG_BATCH_ID])

    private data class Consumption(val isRunning: Boolean = false, val usedUpProductId: Long? = null)

    private val consumption = MutableStateFlow(Consumption())

    private val shoppingMessage = MutableStateFlow<ShoppingMessage?>(null)

    // The screen does not remember the batch: it watches the database, so after
    // consume() or an edit the new values arrive by themselves.
    val uiState: StateFlow<BatchDetailUiState> = combine(
        inventoryRepository.observeBatch(batchId),
        settingsRepository.settings,
        consumption,
        shoppingMessage,
    ) { batch, settings, consumption, shoppingMessage ->
        if (batch == null) {
            // The database reports the deleted batch before consume() returns. The screen closes
            // only after that, when it is known whether the product was used up.
            if (consumption.isRunning) {
                BatchDetailUiState()
            } else {
                BatchDetailUiState(isLoading = false, isGone = true, usedUpProductId = consumption.usedUpProductId)
            }
        } else {
            val today = LocalDate.now(clock)
            BatchDetailUiState(
                isLoading = false,
                batch = batch,
                status = expiryStatus(batch.expiryDate, today, settings.thresholdDays),
                daysLeft = batch.expiryDate?.let { ChronoUnit.DAYS.between(today, it) },
                shoppingMessage = shoppingMessage,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = BatchDetailUiState(),
    )

    /** "Snědeno" / "Vyhozeno": takes [count] pieces out and records them in the history. */
    fun consume(count: Int, kind: ConsumptionKind) {
        val productId = uiState.value.batch?.product?.id
        viewModelScope.launch {
            consumption.value = Consumption(isRunning = true)
            val left = inventoryRepository.consume(batchId, count, kind)
            consumption.value = Consumption(usedUpProductId = productId.takeIf { left == 0 })
        }
    }

    /** "Smazat": the batch was added by mistake, so nothing goes to the history. */
    fun delete() {
        viewModelScope.launch { inventoryRepository.deleteBatch(batchId) }
    }

    /** "Na nákupní seznam"; a product that already waits there is not added twice. */
    fun addToShoppingList() {
        val product = uiState.value.batch?.product ?: return
        viewModelScope.launch {
            val added = shoppingRepository.addProduct(product.id, product.name)
            shoppingMessage.value = if (added) ShoppingMessage.ADDED else ShoppingMessage.ALREADY_THERE
        }
    }

    fun shoppingMessageShown() {
        shoppingMessage.value = null
    }

    companion object {
        const val ARG_BATCH_ID = "batchId"
        private const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
