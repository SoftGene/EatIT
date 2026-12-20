package cz.ap7mt.eatit.ui.inventory

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import cz.ap7mt.eatit.MainActivity
import cz.ap7mt.eatit.R
import cz.ap7mt.eatit.data.remote.dto.ProductDto
import cz.ap7mt.eatit.di.FakeOpenFoodFactsApi
import cz.ap7mt.eatit.domain.repository.ProductRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import javax.inject.Inject

/** "+" → "Zadat čárový kód" → lookup → the form, with OFF replaced by a fake. */
@HiltAndroidTest
class AddByBarcodeTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var openFoodFacts: FakeOpenFoodFactsApi

    @Inject
    lateinit var products: ProductRepository

    @Before
    fun inject() {
        hiltRule.inject()
    }

    private fun str(@StringRes id: Int, vararg args: Any): String = composeRule.activity.getString(id, *args)

    private fun openMenu() = composeRule.onNodeWithContentDescription(str(R.string.screen_add_batch)).performClick()

    private fun enterBarcode(code: String) {
        openMenu()
        composeRule.onNodeWithText(str(R.string.add_enter_barcode)).performClick()
        composeRule.onNode(hasSetTextAction()).performTextInput(code)
        composeRule.onNodeWithText(str(R.string.action_find)).performClick()
    }

    private fun waitForText(text: String) = composeRule.waitUntil(5_000) {
        composeRule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()
    }

    @Test
    fun plusOffersBarcodeAndManualEntry() {
        openMenu()

        composeRule.onNodeWithText(str(R.string.add_enter_barcode)).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.add_manually)).assertIsDisplayed()
    }

    @Test
    fun findIsEnabledOnlyForWholeBarcode() {
        openMenu()
        composeRule.onNodeWithText(str(R.string.add_enter_barcode)).performClick()
        composeRule.onNodeWithText(str(R.string.action_find)).assertIsNotEnabled()

        composeRule.onNode(hasSetTextAction()).performTextInput("9638507")
        composeRule.onNodeWithText(str(R.string.action_find)).assertIsNotEnabled()

        composeRule.onNode(hasSetTextAction()).performTextInput("4")
        composeRule.onNodeWithText(str(R.string.action_find)).assertIsEnabled()
    }

    @Test
    fun productFromOpenFoodFactsFillsForm() {
        openFoodFacts.products["8590014818781"] =
            ProductDto(productName = "100% pomerančová šťáva", productNameCs = "100% pomerančová šťáva", brands = "Hello, Linea Nivnice")

        enterBarcode("8590014818781")

        waitForText("100% pomerančová šťáva")
        composeRule.onNodeWithText("Hello").assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.form_change_product)).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.action_save)).performScrollTo().performClick()
        waitForText(str(R.string.filter_all))
        composeRule.onNodeWithText("100% pomerančová šťáva").assertIsDisplayed()
    }

    @Test
    fun unknownBarcodeSaysSoAndKeepsCodeWithTypedProduct() {
        enterBarcode("1234567890128")

        waitForText(str(R.string.lookup_not_found))
        composeRule.onNodeWithText(str(R.string.form_barcode, "1234567890128")).assertIsDisplayed()
        composeRule.onNode(hasSetTextAction()).performTextInput("Domácí sýr")
        // With the keyboard open the button is below the visible part of the form.
        composeRule.onNodeWithText(str(R.string.action_save)).performScrollTo().performClick()

        waitForText(str(R.string.filter_all))
        assertEquals("Domácí sýr", runBlocking { products.findByBarcode("1234567890128") }?.name)
    }

    @Test
    fun offlineLookupAsksToTypeProduct() {
        openFoodFacts.failure = IOException("offline")

        enterBarcode("8590014818781")

        waitForText(str(R.string.lookup_no_connection))
        composeRule.onNode(hasSetTextAction()).assertIsDisplayed()
    }
}
