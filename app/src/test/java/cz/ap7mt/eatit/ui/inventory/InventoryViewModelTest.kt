package cz.ap7mt.eatit.ui.inventory

import androidx.lifecycle.SavedStateHandle
import cz.ap7mt.eatit.domain.model.ExpiryStatus
import cz.ap7mt.eatit.domain.model.Location
import cz.ap7mt.eatit.domain.model.Settings
import cz.ap7mt.eatit.testing.FakeInventoryRepository
import cz.ap7mt.eatit.testing.FakeSettingsRepository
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
    private val settings = FakeSettingsRepository()

    /** Creates the ViewModel and keeps its uiState collected, as a screen would. */
    private fun TestScope.viewModel(savedState: SavedStateHandle = SavedStateHandle()): InventoryViewModel {
        val viewModel = InventoryViewModel(inventory, settings, TEST_CLOCK, savedState)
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
}
