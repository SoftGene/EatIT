package cz.ap7mt.eatit.ui.batch

import androidx.annotation.StringRes
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import cz.ap7mt.eatit.MainActivity
import cz.ap7mt.eatit.R
import cz.ap7mt.eatit.domain.model.Location
import cz.ap7mt.eatit.domain.repository.InventoryRepository
import cz.ap7mt.eatit.domain.repository.ProductRepository
import cz.ap7mt.eatit.domain.repository.ShoppingRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import javax.inject.Inject

@HiltAndroidTest
class BatchDetailScreenTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var products: ProductRepository

    @Inject
    lateinit var inventory: InventoryRepository

    @Inject
    lateinit var shopping: ShoppingRepository

    /** Three yogurts in the fridge; the test starts on their detail. */
    @Before
    fun openYogurtDetail() {
        hiltRule.inject()
        runBlocking {
            val yogurt = products.createManual("Jogurt", barcode = null)
            inventory.addBatch(yogurt.id, Location.FRIDGE, count = 3, expiryDate = null)
        }
        composeRule.onNodeWithText("Jogurt").performClick()
        composeRule.onNodeWithText(str(R.string.screen_batch_detail)).assertIsDisplayed()
    }

    private fun str(@StringRes id: Int, vararg args: Any): String = composeRule.activity.getString(id, *args)

    /** A button inside the open dialog (the screen behind it may have a button with the same text). */
    private fun dialogButton(@StringRes id: Int): SemanticsNodeInteraction =
        composeRule.onNode(hasText(str(id)) and hasAnyAncestor(isDialog()))

    private fun waitForText(text: String) = composeRule.waitUntil(5_000) {
        composeRule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()
    }

    @Test
    fun showsCountAndPlace() {
        composeRule.onNodeWithText(str(R.string.batch_count, 3)).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.location_fridge)).assertIsDisplayed()
    }

    @Test
    fun eatingTwoLeavesOne() {
        composeRule.onNodeWithText(str(R.string.action_eaten)).performClick()
        composeRule.onNodeWithContentDescription(str(R.string.form_increase)).performClick()
        dialogButton(R.string.action_eaten).performClick()

        waitForText(str(R.string.batch_count, 1))
    }

    @Test
    fun throwingAwayEverythingReturnsToEmptyInventory() {
        composeRule.onNodeWithText(str(R.string.action_thrown)).performClick()
        repeat(2) { composeRule.onNodeWithContentDescription(str(R.string.form_increase)).performClick() }
        dialogButton(R.string.action_thrown).performClick()

        waitForText(str(R.string.inventory_empty_title))
    }

    @Test
    fun usingUpEverythingOffersShoppingListInInventory() {
        composeRule.onNodeWithText(str(R.string.action_eaten)).performClick()
        repeat(2) { composeRule.onNodeWithContentDescription(str(R.string.form_increase)).performClick() }
        dialogButton(R.string.action_eaten).performClick()

        waitForText(str(R.string.restock_offer, "Jogurt"))
        composeRule.onNodeWithText(str(R.string.inventory_empty_title)).assertIsDisplayed()
    }

    @Test
    fun productGoesToShoppingListOnlyOnce() {
        composeRule.onNodeWithText(str(R.string.action_to_shopping_list)).performClick()
        waitForText(str(R.string.shopping_added))

        composeRule.onNodeWithText(str(R.string.action_to_shopping_list)).performClick()
        waitForText(str(R.string.shopping_already_there))

        assertEquals(listOf("Jogurt"), runBlocking { shopping.observeItems().first() }.map { it.name })
    }

    @Test
    fun deleteAsksFirstThenReturnsToInventory() {
        composeRule.onNodeWithText(str(R.string.action_delete)).performClick()
        composeRule.onNodeWithText(str(R.string.delete_title)).assertIsDisplayed()

        dialogButton(R.string.action_delete).performClick()

        waitForText(str(R.string.inventory_empty_title))
        composeRule.onNodeWithText(str(R.string.restock_offer, "Jogurt")).assertDoesNotExist()
    }

    @Test
    fun editChangesCountAndComesBack() {
        composeRule.onNodeWithText(str(R.string.action_edit)).performClick()
        composeRule.onNodeWithText(str(R.string.screen_edit_batch)).assertIsDisplayed()

        composeRule.onNodeWithContentDescription(str(R.string.form_increase)).performClick()
        composeRule.onNodeWithText(str(R.string.action_save)).performClick()

        waitForText(str(R.string.batch_count, 4))
        composeRule.onNodeWithText(str(R.string.screen_batch_detail)).assertIsDisplayed()
    }
}
