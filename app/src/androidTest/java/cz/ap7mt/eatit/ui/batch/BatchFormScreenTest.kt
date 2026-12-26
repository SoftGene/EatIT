package cz.ap7mt.eatit.ui.batch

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
import androidx.compose.ui.test.performTextInput
import cz.ap7mt.eatit.MainActivity
import cz.ap7mt.eatit.R
import cz.ap7mt.eatit.domain.repository.ProductRepository
import cz.ap7mt.eatit.domain.repository.ShoppingRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import javax.inject.Inject

@HiltAndroidTest
class BatchFormScreenTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var products: ProductRepository

    @Inject
    lateinit var shopping: ShoppingRepository

    @Before
    fun openForm() {
        hiltRule.inject()
        composeRule.onNodeWithContentDescription(str(R.string.screen_add_batch)).performClick()
        composeRule.onNodeWithText(str(R.string.add_manually)).performClick()
    }

    private fun str(@StringRes id: Int, vararg args: Any): String = composeRule.activity.getString(id, *args)

    private fun typeName(name: String) = composeRule.onNode(hasSetTextAction()).performTextInput(name)

    private fun save() = composeRule.onNodeWithText(str(R.string.action_save)).performClick()

    /** Saving runs in the background; wait until the inventory list shows [text]. */
    private fun waitForText(text: String) = composeRule.waitUntil(5_000) {
        composeRule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()
    }

    @Test
    fun saveIsDisabledUntilNameIsTyped() {
        composeRule.onNodeWithText(str(R.string.action_save)).assertIsNotEnabled()

        typeName("Jogurt")

        composeRule.onNodeWithText(str(R.string.action_save)).assertIsEnabled()
    }

    @Test
    fun savedBatchAppearsInInventory() {
        typeName("Jogurt")
        composeRule.onNodeWithContentDescription(str(R.string.form_increase)).performClick()

        save()

        waitForText("Jogurt")
        composeRule.onNodeWithText(str(R.string.batch_count, 2)).assertIsDisplayed()
    }

    @Test
    fun chosenPlaceIsSaved() {
        typeName("Hrášek")
        composeRule.onNodeWithText(str(R.string.location_freezer)).performClick()

        save()

        val details = str(R.string.inventory_row_details, str(R.string.location_freezer), str(R.string.status_no_date))
        waitForText(details)
    }

    @Test
    fun savedBatchChecksItsProductOffTheShoppingList() {
        val milk = runBlocking {
            products.createManual("Mléko", barcode = null).also { shopping.addProduct(it.id, it.name) }
        }

        typeName("Mléko")
        save()

        waitForText(str(R.string.inventory_row_details, str(R.string.location_fridge), str(R.string.status_no_date)))
        assertFalse(runBlocking { shopping.hasUnchecked(milk.id) })
    }

    @Test
    fun pickedSuggestionReusesProduct() {
        runBlocking { products.createManual("Mléko polotučné", barcode = "8594001") }

        typeName("Mlé")
        composeRule.onNodeWithText("Mléko polotučné").performClick()
        save()

        waitForText("Mléko polotučné")
        assertEquals(1, runBlocking { products.search("Mléko") }.size)
    }
}
