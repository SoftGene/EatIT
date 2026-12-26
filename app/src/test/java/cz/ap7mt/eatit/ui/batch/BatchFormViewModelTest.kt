package cz.ap7mt.eatit.ui.batch

import androidx.lifecycle.SavedStateHandle
import cz.ap7mt.eatit.domain.model.Location
import cz.ap7mt.eatit.domain.model.ProductLookup
import cz.ap7mt.eatit.domain.model.ProductSource
import cz.ap7mt.eatit.testing.FakeInventoryRepository
import cz.ap7mt.eatit.testing.FakeInventoryRepository.AddedBatch
import cz.ap7mt.eatit.testing.FakeProductRepository
import cz.ap7mt.eatit.testing.MainDispatcherRule
import cz.ap7mt.eatit.testing.TODAY
import cz.ap7mt.eatit.testing.batch
import cz.ap7mt.eatit.testing.product
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class BatchFormViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val products = FakeProductRepository()
    private val inventory = FakeInventoryRepository()

    // The form keeps its own MutableStateFlow, so uiState.value is current without a collector.
    private fun viewModel(savedState: SavedStateHandle = SavedStateHandle()) =
        BatchFormViewModel(products, inventory, savedState)

    /** Route arguments arrive in SavedStateHandle under the names of the route's properties. */
    private fun addRoute(barcode: String) = SavedStateHandle(mapOf("barcode" to barcode))

    private fun editRoute(batchId: Long) = SavedStateHandle(mapOf("batchId" to batchId))

    @Test
    fun newFormHasDefaultsAndCannotBeSaved() {
        val state = viewModel().uiState.value

        assertEquals("", state.name)
        assertEquals(Location.FRIDGE, state.location)
        assertEquals(1, state.count)
        assertNull(state.expiryDate)
        assertFalse(state.isEdit)
        assertFalse(state.canSave)
    }

    @Test
    fun nameOfSpacesIsNotEnough() {
        val vm = viewModel()

        vm.onNameChange("   ")
        assertFalse(vm.uiState.value.canSave)

        vm.onNameChange("Jogurt")
        assertTrue(vm.uiState.value.canSave)
    }

    @Test
    fun pastedLongNameIsCut() {
        val vm = viewModel()

        vm.onNameChange("A".repeat(5_000))

        assertEquals("A".repeat(150), vm.uiState.value.name)
    }

    @Test
    fun countStaysBetweenOneAndNinetyNine() {
        val vm = viewModel()

        vm.decrement()
        assertEquals(1, vm.uiState.value.count)

        repeat(120) { vm.increment() }
        assertEquals(99, vm.uiState.value.count)
    }

    @Test
    fun savingNewNameCreatesProductAndBatch() {
        val vm = viewModel()
        vm.onNameChange("  Jogurt  ")
        vm.setLocation(Location.PANTRY)
        vm.increment()
        vm.setExpiryDate(TODAY)

        vm.save()

        val created = products.products.single()
        assertEquals("Jogurt", created.name)
        assertNull(created.barcode)
        assertEquals(listOf(AddedBatch(created.id, Location.PANTRY, 2, TODAY)), inventory.added)
        assertTrue(vm.uiState.value.isDone)
    }

    @Test
    fun savingReusesHandMadeProductWithSameName() {
        products.products += product(id = 7, name = "Jogurt")
        val vm = viewModel()
        vm.onNameChange("jogurt")

        vm.save()

        assertEquals(1, products.products.size)
        assertEquals(7L, inventory.added.single().productId)
    }

    @Test
    fun pickedSuggestionLinksExistingProduct() {
        val milk = product(id = 3, name = "Mléko polotučné", barcode = "8594001")
        products.products += milk
        val vm = viewModel()

        vm.onNameChange("mlé")
        assertEquals(listOf(milk), vm.uiState.value.suggestions)

        vm.pickSuggestion(milk)
        assertEquals("Mléko polotučné", vm.uiState.value.name)
        assertTrue(vm.uiState.value.suggestions.isEmpty())

        vm.save()
        assertEquals(3L, inventory.added.single().productId)
    }

    @Test
    fun typingAfterPickingUnlinksProduct() {
        val milk = product(id = 3, name = "Mléko polotučné", barcode = "8594001")
        products.products += milk
        val vm = viewModel()
        vm.pickSuggestion(milk)

        vm.onNameChange("Mléko")
        vm.save()

        val created = products.products.last()
        assertEquals("Mléko", created.name)
        assertEquals(created.id, inventory.added.single().productId)
    }

    @Test
    fun knownBarcodeLocksProduct() {
        products.products += product(id = 5, name = "Kefír", barcode = "8590001")

        val vm = viewModel(addRoute("8590001"))

        assertEquals("Kefír", vm.uiState.value.product?.name)
        assertTrue(vm.uiState.value.canSave)
        vm.save()
        assertEquals(5L, inventory.added.single().productId)
    }

    @Test
    fun unknownBarcodeIsKeptWithNewProduct() {
        val vm = viewModel(addRoute("123456"))
        assertNull(vm.uiState.value.product)

        vm.onNameChange("Sýr")
        vm.save()

        assertEquals("123456", products.products.single().barcode)
    }

    @Test
    fun barcodeFoundOnOpenFoodFactsFillsProduct() {
        val juice = product(id = 7, name = "Pomerančová šťáva", barcode = "8590014818781", brand = "Hello",
            source = ProductSource.OPEN_FOOD_FACTS)
        products.remote["8590014818781"] = ProductLookup.Found(juice)

        val state = viewModel(addRoute("8590014818781")).uiState.value

        assertEquals(listOf("8590014818781"), products.lookedUp)
        assertEquals(juice, state.product)
        assertNull(state.lookupError)
        assertFalse(state.isLoading)
    }

    @Test
    fun unknownBarcodeSaysNotFoundAndKeepsBarcode() {
        val state = viewModel(addRoute("123456")).uiState.value

        assertNull(state.product)
        assertEquals(LookupError.NOT_FOUND, state.lookupError)
        assertEquals("123456", state.barcode)
    }

    @Test
    fun lookupFailuresHaveTheirMessages() {
        val cases = mapOf(
            ProductLookup.NoConnection to LookupError.NO_CONNECTION,
            ProductLookup.RateLimited to LookupError.RATE_LIMITED,
            ProductLookup.ServerError to LookupError.OTHER,
            ProductLookup.ParseError to LookupError.OTHER,
        )
        cases.forEach { (answer, expected) ->
            products.remote["111"] = answer

            val state = viewModel(addRoute("111")).uiState.value

            assertEquals("for $answer", expected, state.lookupError)
            assertNull(state.product)
        }
    }

    @Test
    fun shownLookupErrorIsCleared() {
        val vm = viewModel(addRoute("123456"))

        vm.lookupErrorShown()

        assertNull(vm.uiState.value.lookupError)
    }

    @Test
    fun formWithoutBarcodeDoesNotLookUp() {
        val state = viewModel().uiState.value

        assertTrue(products.lookedUp.isEmpty())
        assertNull(state.barcode)
        assertNull(state.lookupError)
    }

    @Test
    fun restoredDraftDoesNotLookUpAgain() {
        // After process death the draft is in SavedStateHandle next to the route argument.
        val vm = viewModel(SavedStateHandle(mapOf("barcode" to "123456", "form_count" to 3, "form_name" to "Sýr")))

        assertTrue(products.lookedUp.isEmpty())
        assertEquals("Sýr", vm.uiState.value.name)
        assertEquals(3, vm.uiState.value.count)
    }

    @Test
    fun changeProductSwitchesToTyping() {
        products.products += product(id = 5, name = "Kefír", barcode = "8590001")
        val vm = viewModel(addRoute("8590001"))

        vm.changeProduct()
        assertNull(vm.uiState.value.product)
        assertFalse(vm.uiState.value.canSave)

        vm.onNameChange("Jiný kefír")
        vm.save()
        val created = products.products.last()
        assertEquals("Jiný kefír", created.name)
        assertNull(created.barcode)
    }

    @Test
    fun editLoadsBatchAndSavesChanges() {
        inventory.batches.value = listOf(batch(5, "Jogurt", days = 3, count = 2, location = Location.FREEZER))
        val vm = viewModel(editRoute(5))

        val loaded = vm.uiState.value
        assertTrue(loaded.isEdit)
        assertEquals("Jogurt", loaded.product?.name)
        assertEquals(Location.FREEZER, loaded.location)
        assertEquals(2, loaded.count)
        assertEquals(TODAY.plusDays(3), loaded.expiryDate)

        vm.increment()
        vm.setExpiryDate(null)
        vm.save()

        val saved = inventory.batches.value.single()
        assertEquals(3, saved.count)
        assertNull(saved.expiryDate)
        assertTrue(inventory.added.isEmpty())
        assertTrue(vm.uiState.value.isDone)
    }

    @Test
    fun editOfMissingBatchClosesForm() {
        val vm = viewModel(editRoute(42))

        assertTrue(vm.uiState.value.isDone)
    }

    @Test
    fun draftSurvivesRecreation() {
        val savedState = SavedStateHandle()
        viewModel(savedState).apply {
            onNameChange("Tvaroh")
            setLocation(Location.FREEZER)
            increment()
            setExpiryDate(TODAY)
        }

        val restored = viewModel(savedState).uiState.value

        assertEquals("Tvaroh", restored.name)
        assertEquals(Location.FREEZER, restored.location)
        assertEquals(2, restored.count)
        assertEquals(TODAY, restored.expiryDate)
    }

    @Test
    fun scannedDateIsSavedWithBatch() {
        val vm = viewModel()
        vm.onNameChange("Jogurt")

        vm.onDateScanned(TODAY.plusDays(30))

        assertEquals(TODAY.plusDays(30), vm.uiState.value.expiryDate)
        vm.save()
        assertEquals(TODAY.plusDays(30), inventory.added.single().expiryDate)
    }

    @Test
    fun scannedDateSurvivesRecreation() {
        val savedState = SavedStateHandle()
        viewModel(savedState).onDateScanned(TODAY.plusDays(30))

        assertEquals(TODAY.plusDays(30), viewModel(savedState).uiState.value.expiryDate)
    }

    @Test
    fun dateScannedBeforeDraftIsRestoredDoesNotDamageDraft() {
        // The process was killed while the scanner was open: the form is created again
        // and gets the date at once, while the product of its draft is still being read.
        products.products += product(id = 5, name = "Kefír", barcode = "8590001")
        val gate = CompletableDeferred<Unit>()
        products.getByIdGate = gate
        val vm = viewModel(
            SavedStateHandle(
                mapOf(
                    "barcode" to "8590001",
                    "form_product_id" to 5L,
                    "form_location" to "PANTRY",
                    "form_count" to 4,
                    "form_expiry" to TODAY.toEpochDay(),
                )
            )
        )

        vm.onDateScanned(TODAY.plusDays(30))
        gate.complete(Unit)

        val state = vm.uiState.value
        assertEquals("Kefír", state.product?.name)
        assertEquals(Location.PANTRY, state.location)
        assertEquals(4, state.count)
        assertEquals(TODAY.plusDays(30), state.expiryDate)
    }
}
