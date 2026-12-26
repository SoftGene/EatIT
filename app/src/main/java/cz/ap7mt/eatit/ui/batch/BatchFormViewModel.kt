package cz.ap7mt.eatit.ui.batch

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.ap7mt.eatit.domain.model.Location
import cz.ap7mt.eatit.domain.model.Product
import cz.ap7mt.eatit.domain.model.ProductLookup
import cz.ap7mt.eatit.domain.model.ProductText
import cz.ap7mt.eatit.domain.repository.InventoryRepository
import cz.ap7mt.eatit.domain.repository.ProductRepository
import cz.ap7mt.eatit.domain.repository.suggestionsFor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/**
 * The add/edit form.
 * [product] is set when the product is fixed (known barcode, or editing) and [name] is not used;
 * otherwise the user types [name] and may pick one of the [suggestions].
 */
data class BatchFormUiState(
    val isLoading: Boolean = false,
    val isEdit: Boolean = false,
    val product: Product? = null,
    val name: String = "",
    val suggestions: List<Product> = emptyList(),
    val location: Location = Location.FRIDGE,
    val count: Int = 1,
    val expiryDate: LocalDate? = null,
    val isSaving: Boolean = false,
    /** The batch was saved (or the edited batch no longer exists): the screen closes. */
    val isDone: Boolean = false,
    /** The barcode the form was opened with; saved with a new product if it is not known. */
    val barcode: String? = null,
    /** Why the barcode gave no product; shown once in a snackbar, then cleared. */
    val lookupError: LookupError? = null,
) {
    val canSave: Boolean
        get() = !isLoading && !isSaving && count in BatchFormViewModel.COUNT_RANGE &&
            (product != null || name.isNotBlank())
}

/** The snackbar messages: server and parse errors are both "something went wrong". */
enum class LookupError { NOT_FOUND, NO_CONNECTION, RATE_LIMITED, OTHER }

@HiltViewModel
class BatchFormViewModel @Inject constructor(
    private val productRepository: ProductRepository,
    private val inventoryRepository: InventoryRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    // Arguments of AddBatchRoute / EditBatchRoute: Navigation stores them under the property names.
    private val batchId: Long? = savedStateHandle[ARG_BATCH_ID]
    private val barcode: String? = savedStateHandle[ARG_BARCODE]

    private val _uiState = MutableStateFlow(
        BatchFormUiState(isLoading = batchId != null || barcode != null, isEdit = batchId != null, barcode = barcode)
    )
    val uiState: StateFlow<BatchFormUiState> = _uiState.asStateFlow()

    /** A product picked from the suggestions; forgotten as soon as the name is edited again. */
    private var pickedProductId: Long?
        get() = savedStateHandle[KEY_PICKED_ID]
        set(value) {
            savedStateHandle[KEY_PICKED_ID] = value
        }

    private var searchJob: Job? = null

    /** Fills the form: from the draft when there is one, otherwise from the route arguments. */
    private val starting: Job = viewModelScope.launch {
        if (savedStateHandle.contains(KEY_COUNT)) restoreDraft() else loadStart()
    }

    fun onNameChange(typed: String) {
        val name = ProductText.limit(typed)
        pickedProductId = null
        edit { it.copy(name = name) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            val found = productRepository.suggestionsFor(name)
            _uiState.update { it.copy(suggestions = found) }
        }
    }

    fun pickSuggestion(product: Product) {
        searchJob?.cancel()
        edit { it.copy(name = product.name, suggestions = emptyList()) }
        pickedProductId = product.id
    }

    /** "Změnit produkt": drop the product found by barcode and type a name instead. */
    fun changeProduct() = edit { it.copy(product = null, name = "") }

    fun lookupErrorShown() = _uiState.update { it.copy(lookupError = null) }

    fun setLocation(location: Location) = edit { it.copy(location = location) }

    fun increment() = edit { it.copy(count = (it.count + 1).coerceAtMost(COUNT_RANGE.last)) }

    fun decrement() = edit { it.copy(count = (it.count - 1).coerceAtLeast(COUNT_RANGE.first)) }

    fun setExpiryDate(date: LocalDate?) = edit { it.copy(expiryDate = date) }

    /**
     * The date that the scanner returned. After process death it can come before the draft
     * is read back; changing the form then would overwrite the draft with an empty one.
     */
    fun onDateScanned(date: LocalDate) {
        viewModelScope.launch {
            starting.join()
            setExpiryDate(date)
        }
    }

    fun save() {
        val state = _uiState.value
        if (!state.canSave) return
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            if (batchId != null) {
                inventoryRepository.updateBatch(batchId, state.location, state.count, state.expiryDate)
            } else {
                val productId = state.product?.id ?: pickedProductId ?: productFor(state.name.trim())
                inventoryRepository.addBatch(productId, state.location, state.count, state.expiryDate)
            }
            _uiState.update { it.copy(isSaving = false, isDone = true) }
        }
    }

    /**
     * The product for a typed name. An unknown barcode goes with a new product;
     * otherwise a product typed in earlier under the same name is used again.
     */
    private suspend fun productFor(name: String): Long {
        val newBarcode = barcode?.takeIf { productRepository.findByBarcode(it) == null }
        if (newBarcode == null) {
            productRepository.findManualByName(name)?.let { return it.id }
        }
        return productRepository.createManual(name, newBarcode).id
    }

    /** First start: load the edited batch or look up the product of the scanned or typed barcode. */
    private suspend fun loadStart() {
        if (batchId != null) {
            val batch = inventoryRepository.observeBatch(batchId).first()
            if (batch == null) {
                _uiState.update { it.copy(isLoading = false, isDone = true) }
                return
            }
            edit {
                it.copy(
                    isLoading = false,
                    product = batch.product,
                    location = batch.location,
                    count = batch.count,
                    expiryDate = batch.expiryDate,
                )
            }
        } else if (barcode != null) {
            val result = productRepository.lookUp(barcode)
            edit {
                it.copy(
                    isLoading = false,
                    product = (result as? ProductLookup.Found)?.product,
                    lookupError = result.toLookupError(),
                )
            }
        }
    }

    private fun ProductLookup.toLookupError(): LookupError? = when (this) {
        is ProductLookup.Found -> null
        ProductLookup.NotFound -> LookupError.NOT_FOUND
        ProductLookup.NoConnection -> LookupError.NO_CONNECTION
        ProductLookup.RateLimited -> LookupError.RATE_LIMITED
        ProductLookup.ServerError, ProductLookup.ParseError -> LookupError.OTHER
    }

    /** After the process was killed: the draft is still in SavedStateHandle. */
    private suspend fun restoreDraft() {
        val productId: Long? = savedStateHandle[KEY_PRODUCT_ID]
        _uiState.update {
            it.copy(
                isLoading = false,
                product = productId?.let { id -> productRepository.getById(id) },
                name = savedStateHandle[KEY_NAME] ?: "",
                location = Location.valueOf(savedStateHandle[KEY_LOCATION] ?: Location.FRIDGE.name),
                count = savedStateHandle[KEY_COUNT] ?: 1,
                expiryDate = savedStateHandle.get<Long>(KEY_EXPIRY)?.let(LocalDate::ofEpochDay),
            )
        }
    }

    /** Changes the state and writes the draft to SavedStateHandle. */
    private fun edit(change: (BatchFormUiState) -> BatchFormUiState) {
        val state = _uiState.updateAndGet(change)
        savedStateHandle[KEY_PRODUCT_ID] = state.product?.id
        savedStateHandle[KEY_NAME] = state.name
        savedStateHandle[KEY_LOCATION] = state.location.name
        savedStateHandle[KEY_COUNT] = state.count
        savedStateHandle[KEY_EXPIRY] = state.expiryDate?.toEpochDay()
    }

    companion object {
        val COUNT_RANGE = 1..99

        const val ARG_BATCH_ID = "batchId"
        const val ARG_BARCODE = "barcode"

        private const val KEY_PRODUCT_ID = "form_product_id"
        private const val KEY_PICKED_ID = "form_picked_id"
        private const val KEY_NAME = "form_name"
        private const val KEY_LOCATION = "form_location"
        private const val KEY_COUNT = "form_count"
        private const val KEY_EXPIRY = "form_expiry"
    }
}
