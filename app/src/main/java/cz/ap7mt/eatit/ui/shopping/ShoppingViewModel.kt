package cz.ap7mt.eatit.ui.shopping

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.ap7mt.eatit.domain.model.Product
import cz.ap7mt.eatit.domain.model.ProductText
import cz.ap7mt.eatit.domain.model.ShoppingItem
import cz.ap7mt.eatit.domain.repository.ProductRepository
import cz.ap7mt.eatit.domain.repository.ShoppingRepository
import cz.ap7mt.eatit.domain.repository.suggestionsFor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ShoppingUiState(
    val isLoading: Boolean = true,
    /** To buy first, then bought. */
    val items: List<ShoppingItem> = emptyList(),
    /** Text in the "add" field. */
    val query: String = "",
    val suggestions: List<Product> = emptyList(),
) {
    val canAdd: Boolean
        get() = query.isNotBlank()

    val hasChecked: Boolean
        get() = items.any { it.checked }
}

@HiltViewModel
class ShoppingViewModel @Inject constructor(
    private val shoppingRepository: ShoppingRepository,
    private val productRepository: ProductRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    // The typed text survives process death.
    private val _uiState = MutableStateFlow(ShoppingUiState(query = savedStateHandle[KEY_QUERY] ?: ""))
    val uiState: StateFlow<ShoppingUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            shoppingRepository.observeItems().collect { items ->
                _uiState.update { it.copy(isLoading = false, items = items) }
            }
        }
    }

    fun onQueryChange(typed: String) {
        val query = ProductText.limit(typed)
        savedStateHandle[KEY_QUERY] = query
        _uiState.update { it.copy(query = query) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            val found = productRepository.suggestionsFor(query)
            _uiState.update { it.copy(suggestions = found) }
        }
    }

    /**
     * Adds the typed text. A name of a product typed in by hand earlier links to that product, as in
     * the batch form; otherwise saving a batch under the same name would not check the item off.
     */
    fun add() {
        val name = _uiState.value.query.trim()
        if (name.isEmpty()) return
        clearQuery()
        viewModelScope.launch {
            val product = productRepository.findManualByName(name)
            if (product == null) {
                shoppingRepository.addText(name)
            } else {
                shoppingRepository.addProduct(product.id, product.name)
            }
        }
    }

    /** A tap on a suggestion adds that product at once. */
    fun pickSuggestion(product: Product) {
        clearQuery()
        viewModelScope.launch { shoppingRepository.addProduct(product.id, product.name) }
    }

    fun setChecked(item: ShoppingItem, checked: Boolean) {
        viewModelScope.launch { shoppingRepository.setChecked(item.id, checked) }
    }

    /** "Smazat koupené". */
    fun deleteChecked() {
        viewModelScope.launch { shoppingRepository.deleteChecked() }
    }

    private fun clearQuery() {
        searchJob?.cancel()
        savedStateHandle[KEY_QUERY] = ""
        _uiState.update { it.copy(query = "", suggestions = emptyList()) }
    }

    private companion object {
        const val KEY_QUERY = "shopping_query"
    }
}
