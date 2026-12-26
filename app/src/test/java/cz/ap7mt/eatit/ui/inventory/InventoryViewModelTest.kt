package cz.ap7mt.eatit.ui.inventory

import androidx.lifecycle.SavedStateHandle
import cz.ap7mt.eatit.domain.model.Batch
import cz.ap7mt.eatit.domain.model.ConsumptionKind
import cz.ap7mt.eatit.domain.model.ExpiryStatus
import cz.ap7mt.eatit.domain.model.Location
import cz.ap7mt.eatit.domain.model.Settings
import cz.ap7mt.eatit.domain.model.ShoppingItem
import cz.ap7mt.eatit.testing.FakeInventoryRepository
import cz.ap7mt.eatit.testing.FakeInventoryRepository.Consumed
import cz.ap7mt.eatit.testing.FakeProductRepository
import cz.ap7mt.eatit.testing.FakeSettingsRepository
import cz.ap7mt.eatit.testing.FakeShoppingRepository
import cz.ap7mt.eatit.testing.MainDispatcherRule
import cz.ap7mt.eatit.testing.TEST_CLOCK
import cz.ap7mt.eatit.testing.batch
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class InventoryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val inventory = FakeInventoryRepository()
    private val products = FakeProductRepository()
    private val shopping = FakeShoppingRepository()
    private val settings = FakeSettingsRepository()

    /** Creates the ViewModel and keeps its uiState collected, as a screen would. */
    private fun TestScope.viewModel(savedState: SavedStateHandle = SavedStateHandle()): InventoryViewModel {
        val viewModel = InventoryViewModel(inventory, products, shopping, settings, TEST_CLOCK, savedState)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
        return viewModel
    }

    private fun InventoryViewModel.names(): List<String> = uiState.value.items.map { it.batch.product.name }

    @Test
    fun expiredComeFirstAndItemsWithoutDateLast() = runTest {
        inventory.batches.value = listOf(
            batch(1, "Rýže", days = 10),
            batch(2, "Sůl", days = null),
            batch(3, "Kečup", days = -1),
            batch(4, "Mléko", days = 0),
            batch(5, "Sýr", days = 2),
        )

        assertEquals(listOf("Kečup", "Mléko", "Sýr", "Rýže", "Sůl"), viewModel().names())
    }

    @Test
    fun sameStatusIsSortedByDateThenName() = runTest {
        inventory.batches.value = listOf(
            batch(1, "Ananas", days = 20),
            batch(2, "rýže", days = 10),
            batch(3, "Mouka", days = 10),
        )

        assertEquals(listOf("Mouka", "rýže", "Ananas"), viewModel().names())
    }

    @Test
    fun statusUsesThresholdFromSettings() = runTest {
        inventory.batches.value = listOf(batch(1, "Jogurt", days = 3))
        val viewModel = viewModel()
        assertEquals(ExpiryStatus.OK, viewModel.uiState.value.items.single().status)

        settings.state.value = Settings(thresholdDays = 5)

        assertEquals(ExpiryStatus.SOON, viewModel.uiState.value.items.single().status)
    }

    @Test
    fun daysLeftAreCounted() = runTest {
        inventory.batches.value = listOf(batch(1, "Jogurt", days = 3), batch(2, "Sůl", days = null))

        val items = viewModel().uiState.value.items

        assertEquals(3L, items.first { it.batch.id == 1L }.daysLeft)
        assertNull(items.first { it.batch.id == 2L }.daysLeft)
    }

    @Test
    fun filterShowsOnlyOnePlace() = runTest {
        inventory.batches.value = listOf(
            batch(1, "Mléko", days = 3, location = Location.FRIDGE),
            batch(2, "Hrášek", days = 90, location = Location.FREEZER),
        )
        val viewModel = viewModel()

        viewModel.setFilter(Location.FREEZER)

        assertEquals(Location.FREEZER, viewModel.uiState.value.filter)
        assertEquals(listOf("Hrášek"), viewModel.names())
    }

    @Test
    fun clearingFilterShowsEverything() = runTest {
        inventory.batches.value = listOf(
            batch(1, "Mléko", days = 3, location = Location.FRIDGE),
            batch(2, "Hrášek", days = 90, location = Location.FREEZER),
        )
        val viewModel = viewModel()
        viewModel.setFilter(Location.FREEZER)

        viewModel.setFilter(null)

        assertEquals(listOf("Mléko", "Hrášek"), viewModel.names())
    }

    @Test
    fun emptyPlaceIsNotAnEmptyInventory() = runTest {
        inventory.batches.value = listOf(batch(1, "Mléko", days = 3, location = Location.FRIDGE))
        val viewModel = viewModel()

        viewModel.setFilter(Location.PANTRY)

        val state = viewModel.uiState.value
        assertEquals(Location.PANTRY, state.filter)
        assertTrue(state.items.isEmpty())
        assertFalse(state.isInventoryEmpty)
    }

    @Test
    fun emptyInventoryIsReported() = runTest {
        val state = viewModel().uiState.value

        assertFalse(state.isLoading)
        assertTrue(state.isInventoryEmpty)
    }

    @Test
    fun filterIsRestoredAfterProcessDeath() = runTest {
        inventory.batches.value = listOf(batch(1, "Hrášek", days = 90, location = Location.FREEZER))
        val savedState = SavedStateHandle()
        viewModel(savedState).setFilter(Location.FREEZER)

        val restored = viewModel(savedState)

        assertEquals(Location.FREEZER, restored.uiState.value.filter)
    }

    /** Puts batches into the inventory and their products into the catalogue. */
    private fun stock(vararg batches: Batch) {
        inventory.batches.value = batches.toList()
        products.products += batches.map { it.product }.distinct()
    }

    private val yogurtOffer = RestockOffer(productId = 1, productName = "Jogurt")
    private val milkOffer = RestockOffer(productId = 2, productName = "Mléko")

    @Test
    fun eatingOnePieceLeavesTheRest() = runTest {
        val yogurt = batch(1, "Jogurt", days = 3, count = 2)
        stock(yogurt)
        val vm = viewModel()

        vm.consumeOne(yogurt, ConsumptionKind.EATEN)

        assertEquals(listOf(Consumed(1, 1, ConsumptionKind.EATEN)), inventory.consumed)
        assertEquals(1, vm.uiState.value.items.single().batch.count)
        assertNull(vm.uiState.value.restockOffer)
    }

    @Test
    fun throwingAwayIsRecordedAsThrown() = runTest {
        val yogurt = batch(1, "Jogurt", days = 3, count = 2)
        stock(yogurt)

        viewModel().consumeOne(yogurt, ConsumptionKind.THROWN)

        assertEquals(listOf(Consumed(1, 1, ConsumptionKind.THROWN)), inventory.consumed)
    }

    @Test
    fun lastPieceOffersShoppingList() = runTest {
        val yogurt = batch(1, "Jogurt", days = 3)
        stock(yogurt)
        val vm = viewModel()

        vm.consumeOne(yogurt, ConsumptionKind.EATEN)

        assertTrue(vm.uiState.value.isInventoryEmpty)
        assertEquals(yogurtOffer, vm.uiState.value.restockOffer)
    }

    @Test
    fun secondTapOnGoneBatchOffersNothingMore() = runTest {
        val yogurt = batch(1, "Jogurt", days = 3)
        stock(yogurt)
        val vm = viewModel()

        repeat(2) { vm.consumeOne(yogurt, ConsumptionKind.EATEN) }
        assertEquals(yogurtOffer, vm.uiState.value.restockOffer)
        vm.dismissRestock(yogurtOffer)

        assertNull(vm.uiState.value.restockOffer)
    }

    @Test
    fun productWaitingOnShoppingListIsNotOffered() = runTest {
        val yogurt = batch(1, "Jogurt", days = 3)
        val milk = batch(2, "Mléko", days = 3)
        stock(yogurt, milk)
        shopping.items.value = listOf(ShoppingItem(1, productId = 1, name = "Jogurt", checked = false))
        val vm = viewModel()

        vm.consumeOne(yogurt, ConsumptionKind.EATEN)
        vm.consumeOne(milk, ConsumptionKind.EATEN)

        assertEquals(milkOffer, vm.uiState.value.restockOffer)
    }

    @Test
    fun boughtProductIsOfferedAgain() = runTest {
        val yogurt = batch(1, "Jogurt", days = 3)
        stock(yogurt)
        shopping.items.value = listOf(ShoppingItem(1, productId = 1, name = "Jogurt", checked = true))
        val vm = viewModel()

        vm.consumeOne(yogurt, ConsumptionKind.EATEN)

        assertEquals(yogurtOffer, vm.uiState.value.restockOffer)
    }

    @Test
    fun acceptedOfferGoesToShoppingListAndDisappears() = runTest {
        val yogurt = batch(1, "Jogurt", days = 3)
        stock(yogurt)
        val vm = viewModel()
        vm.consumeOne(yogurt, ConsumptionKind.EATEN)

        vm.acceptRestock(yogurtOffer)

        assertEquals(listOf(ShoppingItem(1, productId = 1, name = "Jogurt", checked = false)), shopping.items.value)
        assertNull(vm.uiState.value.restockOffer)
    }

    @Test
    fun twoUsedUpProductsAreOfferedOneAfterAnother() = runTest {
        val yogurt = batch(1, "Jogurt", days = 3)
        val milk = batch(2, "Mléko", days = 3)
        stock(yogurt, milk)
        val vm = viewModel()
        vm.consumeOne(yogurt, ConsumptionKind.EATEN)
        vm.consumeOne(milk, ConsumptionKind.THROWN)
        assertEquals(yogurtOffer, vm.uiState.value.restockOffer)

        vm.dismissRestock(yogurtOffer)

        assertEquals(milkOffer, vm.uiState.value.restockOffer)
        assertTrue(shopping.items.value.isEmpty())
    }

    @Test
    fun twoBatchesOfOneProductGiveOneOffer() = runTest {
        val fridge = batch(1, "Jogurt", days = 3)
        val pantry = batch(7, "Jogurt", days = 5, location = Location.PANTRY, product = fridge.product)
        stock(fridge, pantry)
        val vm = viewModel()
        vm.consumeOne(fridge, ConsumptionKind.EATEN)
        vm.consumeOne(pantry, ConsumptionKind.EATEN)
        assertEquals(yogurtOffer, vm.uiState.value.restockOffer)

        vm.dismissRestock(yogurtOffer)

        assertNull(vm.uiState.value.restockOffer)
    }

    @Test
    fun productUsedUpOnDetailIsOfferedToo() = runTest {
        products.products += batch(1, "Jogurt", days = 3).product
        val vm = viewModel()

        vm.onUsedUp(productId = 1)

        assertEquals(yogurtOffer, vm.uiState.value.restockOffer)
    }
}
