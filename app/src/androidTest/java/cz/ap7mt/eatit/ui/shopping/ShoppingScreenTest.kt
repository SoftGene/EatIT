package cz.ap7mt.eatit.ui.shopping

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import cz.ap7mt.eatit.MainActivity
import cz.ap7mt.eatit.R
import cz.ap7mt.eatit.domain.repository.ProductRepository
import cz.ap7mt.eatit.domain.repository.ShoppingRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import javax.inject.Inject

@HiltAndroidTest
class ShoppingScreenTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var products: ProductRepository

    @Inject
    lateinit var shopping: ShoppingRepository

    @Before
    fun openShoppingList() {
        hiltRule.inject()
        composeRule.onNode(hasText(str(R.string.tab_shopping)) and isSelectable()).performClick()
    }

    private fun str(@StringRes id: Int, vararg args: Any): String = composeRule.activity.getString(id, *args)

    private fun type(text: String) = composeRule.onNode(hasSetTextAction()).performTextInput(text)

    private fun addButton() = composeRule.onNodeWithContentDescription(str(R.string.action_add))

    /** A line of the list: the whole row is one checkbox. */
    private fun row(name: String) = composeRule.onNode(hasText(name) and isToggleable())

    private fun waitForRow(name: String) = composeRule.waitUntil(5_000) {
        composeRule.onAllNodes(hasText(name) and isToggleable()).fetchSemanticsNodes().isNotEmpty()
    }

    private fun waitUntilGone(text: String) = composeRule.waitUntil(5_000) {
        composeRule.onAllNodes(hasText(text)).fetchSemanticsNodes().isEmpty()
    }

    @Test
    fun emptyListSaysSo() {
        composeRule.onNodeWithText(str(R.string.shopping_empty_title)).assertIsDisplayed()
        addButton().assertIsNotEnabled()
        composeRule.onNodeWithText(str(R.string.shopping_delete_bought)).assertDoesNotExist()
    }

    @Test
    fun typedItemIsAddedAndFieldIsReadyForTheNext() {
        type("Svíčky")
        addButton().performClick()
        waitForRow("Svíčky")
        composeRule.onNodeWithText(str(R.string.shopping_empty_title)).assertDoesNotExist()

        type("Chléb")
        composeRule.onNode(hasSetTextAction()).performImeAction()

        waitForRow("Chléb")
        row("Svíčky").assertIsOff()
        row("Chléb").assertIsOff()
        composeRule.onNode(hasSetTextAction()).assertTextContains("")
    }

    @Test
    fun suggestionAddsProductFromCatalogue() {
        val milk = runBlocking { products.createManual("Mléko polotučné", barcode = "8594001") }
        type("Mlé")
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodes(hasText("Mléko polotučné")).fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Mléko polotučné").performClick()

        waitForRow("Mléko polotučné")
        composeRule.waitUntil(5_000) { runBlocking { shopping.hasUnchecked(milk.id) } }
    }

    @Test
    fun boughtItemsAreDeletedTogether() {
        runBlocking {
            shopping.addText("Svíčky")
            shopping.addText("Chléb")
        }
        waitForRow("Svíčky")

        row("Svíčky").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodes(hasText(str(R.string.shopping_delete_bought))).fetchSemanticsNodes().isNotEmpty()
        }
        row("Svíčky").assertIsOn()
        composeRule.onNodeWithText(str(R.string.shopping_delete_bought)).performClick()

        waitUntilGone("Svíčky")
        row("Chléb").assertIsOff()
        composeRule.onNodeWithText(str(R.string.shopping_delete_bought)).assertDoesNotExist()
    }
}
