package cz.ap7mt.eatit.ui.shopping

import androidx.lifecycle.SavedStateHandle
import cz.ap7mt.eatit.domain.model.ShoppingItem
import cz.ap7mt.eatit.testing.FakeProductRepository
import cz.ap7mt.eatit.testing.FakeShoppingRepository
import cz.ap7mt.eatit.testing.MainDispatcherRule
import cz.ap7mt.eatit.testing.product
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ShoppingViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val shopping = FakeShoppingRepository()
    private val products = FakeProductRepository()

    // The ViewModel keeps its own MutableStateFlow, so uiState.value is current without a collector.
    private fun viewModel(savedState: SavedStateHandle = SavedStateHandle()) =
        ShoppingViewModel(shopping, products, savedState)

    private val milk = product(id = 3, name = "Mléko polotučné", barcode = "8594001")

    @Test
    fun showsItemsAndFollowsChanges() {
        val candles = ShoppingItem(1, productId = null, name = "Svíčky", checked = false)
        shopping.items.value = listOf(candles)
        val vm = viewModel()

        assertFalse(vm.uiState.value.isLoading)
        assertEquals(listOf(candles), vm.uiState.value.items)
        assertFalse(vm.uiState.value.hasChecked)

        shopping.items.value = listOf(candles.copy(checked = true))
        assertTrue(vm.uiState.value.hasChecked)
    }

    @Test
    fun emptyListIsLoadedToo() {
        assertEquals(ShoppingUiState(isLoading = false), viewModel().uiState.value)
    }

    @Test
    fun typedTextIsAddedTrimmedAndFieldIsCleared() {
        val vm = viewModel()
        vm.onQueryChange("  Svíčky ")
        assertTrue(vm.uiState.value.canAdd)

        vm.add()

        assertEquals(listOf(ShoppingItem(1, productId = null, name = "Svíčky", checked = false)), shopping.items.value)
        assertEquals("", vm.uiState.value.query)
        assertFalse(vm.uiState.value.canAdd)
    }

    @Test
    fun pastedLongTextIsCut() {
        val vm = viewModel()

        vm.onQueryChange("A".repeat(5_000))

        assertEquals("A".repeat(150), vm.uiState.value.query)
    }

    @Test
    fun spacesAreNotAdded() {
        val vm = viewModel()
        vm.onQueryChange("   ")
        assertEquals("   ", vm.uiState.value.query)

        vm.add()

        assertFalse(vm.uiState.value.canAdd)
        assertTrue(shopping.items.value.isEmpty())
    }

    @Test
    fun suggestionsStartAtTwoCharacters() {
        products.products += milk
        val vm = viewModel()

        vm.onQueryChange("ml")
        assertEquals(listOf(milk), vm.uiState.value.suggestions)

        vm.onQueryChange("m")
        assertTrue(vm.uiState.value.suggestions.isEmpty())
    }

    @Test
    fun pickedSuggestionIsAddedAsThatProduct() {
        products.products += milk
        val vm = viewModel()
        vm.onQueryChange("mlé")

        vm.pickSuggestion(milk)

        assertEquals(
            listOf(ShoppingItem(1, productId = 3, name = "Mléko polotučné", checked = false)),
            shopping.items.value,
        )
        assertEquals("", vm.uiState.value.query)
        assertTrue(vm.uiState.value.suggestions.isEmpty())
    }

    @Test
    fun typedNameOfHandMadeProductIsLinkedToIt() {
        // The add form would reuse this product for the same name, so buying it can check the item off.
        products.products += product(id = 7, name = "Jogurt")
        val vm = viewModel()
        vm.onQueryChange("jogurt")

        vm.add()

        assertEquals(listOf(ShoppingItem(1, productId = 7, name = "Jogurt", checked = false)), shopping.items.value)
    }

    @Test
    fun checkingAndDeletingBought() {
        val candles = ShoppingItem(1, productId = null, name = "Svíčky", checked = false)
        val bread = ShoppingItem(2, productId = null, name = "Chléb", checked = false)
        shopping.items.value = listOf(candles, bread)
        val vm = viewModel()

        vm.setChecked(candles, true)
        assertEquals(listOf(candles.copy(checked = true), bread), shopping.items.value)

        vm.deleteChecked()
        assertEquals(listOf(bread), shopping.items.value)
    }

    @Test
    fun typedTextIsRestoredAfterProcessDeath() {
        val savedState = SavedStateHandle()
        viewModel(savedState).onQueryChange("Svíč")

        assertEquals("Svíč", viewModel(savedState).uiState.value.query)
    }
}
