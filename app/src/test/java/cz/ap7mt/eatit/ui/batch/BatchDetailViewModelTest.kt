package cz.ap7mt.eatit.ui.batch

import androidx.lifecycle.SavedStateHandle
import cz.ap7mt.eatit.domain.model.ConsumptionKind
import cz.ap7mt.eatit.domain.model.ExpiryStatus
import cz.ap7mt.eatit.domain.model.ShoppingItem
import cz.ap7mt.eatit.testing.FakeInventoryRepository
import cz.ap7mt.eatit.testing.FakeInventoryRepository.Consumed
import cz.ap7mt.eatit.testing.FakeSettingsRepository
import cz.ap7mt.eatit.testing.FakeShoppingRepository
import cz.ap7mt.eatit.testing.MainDispatcherRule
import cz.ap7mt.eatit.testing.TEST_CLOCK
import cz.ap7mt.eatit.testing.batch
import kotlinx.coroutines.CompletableDeferred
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
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BatchDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val inventory = FakeInventoryRepository()
    private val shopping = FakeShoppingRepository()
    private val settings = FakeSettingsRepository()

    @Before
    fun addYogurt() {
        // Three yogurts that expire tomorrow.
        inventory.batches.value = listOf(batch(5, "Jogurt", days = 1, count = 3))
    }

    /** Creates the ViewModel for [batchId] and keeps its uiState collected, as the screen would. */
    private fun TestScope.viewModel(batchId: Long = 5): BatchDetailViewModel {
        val viewModel = BatchDetailViewModel(
            inventory, shopping, settings, TEST_CLOCK, SavedStateHandle(mapOf("batchId" to batchId)),
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
        return viewModel
    }

    @Test
    fun showsBatchWithItsStatus() = runTest {
        val state = viewModel().uiState.value

        assertFalse(state.isLoading)
        assertEquals("Jogurt", state.batch?.product?.name)
        assertEquals(3, state.batch?.count)
        assertEquals(ExpiryStatus.SOON, state.status)
        assertEquals(1L, state.daysLeft)
        assertFalse(state.isGone)
    }

    @Test
    fun missingBatchIsGone() = runTest {
        assertTrue(viewModel(batchId = 42).uiState.value.isGone)
    }

    @Test
    fun eatingSomeLeavesTheRest() = runTest {
        val vm = viewModel()

        vm.consume(2, ConsumptionKind.EATEN)

        assertEquals(1, vm.uiState.value.batch?.count)
        assertEquals(listOf(Consumed(5, 2, ConsumptionKind.EATEN)), inventory.consumed)
    }

    @Test
    fun throwingAwayIsRecordedAsThrown() = runTest {
        val vm = viewModel()

        vm.consume(1, ConsumptionKind.THROWN)

        assertEquals(listOf(Consumed(5, 1, ConsumptionKind.THROWN)), inventory.consumed)
    }

    @Test
    fun usingUpEverythingClosesDetail() = runTest {
        val vm = viewModel()

        vm.consume(3, ConsumptionKind.EATEN)

        assertTrue(vm.uiState.value.isGone)
        assertEquals(5L, vm.uiState.value.usedUpProductId)
    }

    @Test
    fun detailWaitsForUsedUpProductBeforeClosing() = runTest {
        // Room may report the deleted batch before consume() returns.
        val gate = CompletableDeferred<Unit>()
        inventory.consumeGate = gate
        val vm = viewModel()

        vm.consume(3, ConsumptionKind.EATEN)
        assertFalse(vm.uiState.value.isGone)

        gate.complete(Unit)
        assertTrue(vm.uiState.value.isGone)
        assertEquals(5L, vm.uiState.value.usedUpProductId)
    }

    @Test
    fun productIsAddedToShoppingListOnce() = runTest {
        val vm = viewModel()

        vm.addToShoppingList()
        assertEquals(ShoppingMessage.ADDED, vm.uiState.value.shoppingMessage)
        vm.addToShoppingList()
        assertEquals(ShoppingMessage.ALREADY_THERE, vm.uiState.value.shoppingMessage)

        assertEquals(listOf(ShoppingItem(1, productId = 5, name = "Jogurt", checked = false)), shopping.items.value)
    }

    @Test
    fun shownMessageDoesNotComeBack() = runTest {
        val vm = viewModel()
        vm.addToShoppingList()
        assertEquals(ShoppingMessage.ADDED, vm.uiState.value.shoppingMessage)

        vm.shoppingMessageShown()

        assertNull(vm.uiState.value.shoppingMessage)
    }

    @Test
    fun deleteClosesDetailWithoutHistory() = runTest {
        val vm = viewModel()

        vm.delete()

        assertTrue(vm.uiState.value.isGone)
        assertNull(vm.uiState.value.usedUpProductId)
        assertTrue(inventory.consumed.isEmpty())
    }
}
