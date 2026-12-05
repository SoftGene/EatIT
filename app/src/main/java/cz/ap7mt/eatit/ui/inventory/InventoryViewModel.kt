package cz.ap7mt.eatit.ui.inventory

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.ap7mt.eatit.domain.expiry.expiryStatus
import cz.ap7mt.eatit.domain.model.Batch
import cz.ap7mt.eatit.domain.model.ExpiryStatus
import cz.ap7mt.eatit.domain.model.Location
import cz.ap7mt.eatit.domain.repository.InventoryRepository
import cz.ap7mt.eatit.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject

/** One row of the inventory list. */
data class InventoryItem(
    val batch: Batch,
    val status: ExpiryStatus,
    /** Days until the expiry date (negative when expired), null without a date. */
    val daysLeft: Long?,
)

data class InventoryUiState(
    val isLoading: Boolean = true,
    /** Selected place, null = all places. */
    val filter: Location? = null,
    val items: List<InventoryItem> = emptyList(),
    /** True when there is nothing at all; an empty filter result is not an empty inventory. */
    val isInventoryEmpty: Boolean = false,
)

@HiltViewModel
class InventoryViewModel @Inject constructor(
    inventoryRepository: InventoryRepository,
    settingsRepository: SettingsRepository,
    private val clock: Clock,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    // Kept in SavedStateHandle, so the chosen chip survives rotation and process death.
    private val filter = savedStateHandle.getStateFlow<String?>(KEY_FILTER, null)
        .map { name -> name?.let(Location::valueOf) }

    val uiState: StateFlow<InventoryUiState> = combine(
        inventoryRepository.observeBatches(),
        settingsRepository.settings,
        filter,
    ) { batches, settings, filter ->
        val today = LocalDate.now(clock)
        val items = batches
            .filter { filter == null || it.location == filter }
            .map { batch ->
                InventoryItem(
                    batch = batch,
                    status = expiryStatus(batch.expiryDate, today, settings.thresholdDays),
                    daysLeft = batch.expiryDate?.let { ChronoUnit.DAYS.between(today, it) },
                )
            }
            .sortedWith(LIST_ORDER)
        InventoryUiState(
            isLoading = false,
            filter = filter,
            items = items,
            isInventoryEmpty = batches.isEmpty(),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = InventoryUiState(),
    )

    fun setFilter(location: Location?) {
        savedStateHandle[KEY_FILTER] = location?.name
    }

    companion object {
        const val KEY_FILTER = "inventory_filter"

        /** Keeps the database query alive for 5 s, e.g. while the screen rotates. */
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        /** Spec, section 8: by status, then by date, then by name. */
        private val LIST_ORDER = compareBy<InventoryItem>(
            { it.status },
            { it.batch.expiryDate },
            { it.batch.product.name.lowercase() },
        )
    }
}
