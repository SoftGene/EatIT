package cz.ap7mt.eatit.ui.inventory

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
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
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import javax.inject.Inject

@HiltAndroidTest
class InventoryScreenTest {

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

    @Before
    fun inject() {
        hiltRule.inject()
    }

    private fun str(@StringRes id: Int, vararg args: Any): String = composeRule.activity.getString(id, *args)

    /** Puts a batch straight into the (in-memory) database. Returns the product id. */
    private fun add(name: String, location: Location, days: Long?, count: Int = 1): Long = runBlocking {
        val product = products.createManual(name, barcode = null)
        inventory.addBatch(product.id, location, count, expiryDate = days?.let { LocalDate.now().plusDays(it) })
        product.id
    }

    /** "−1 snědeno" or "−1 vyhozeno" in the row of the product [name]. */
    private fun oneButton(@StringRes labelRes: Int, name: String) =
        composeRule.onNodeWithContentDescription(str(R.string.action_for_product, str(labelRes), name))

    private fun isShown(text: String): Boolean =
        composeRule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()

    private fun waitForText(text: String) = composeRule.waitUntil(5_000) { isShown(text) }

    private fun isOnShoppingList(productId: Long): Boolean = runBlocking { shopping.hasUnchecked(productId) }

    /** A filter chip: selectable, unlike the rows that also mention the place. */
    private fun chip(@StringRes labelRes: Int) = composeRule.onNode(hasText(str(labelRes)) and isSelectable())

    @Test
    fun emptyInventoryShowsHint() {
        composeRule.onNodeWithText(str(R.string.inventory_empty_hint)).assertIsDisplayed()
    }

    @Test
    fun addedBatchAppearsInList() {
        add("Jogurt", Location.FRIDGE, days = 10)

        composeRule.onNodeWithText("Jogurt").assertIsDisplayed()
    }

    @Test
    fun expiredBatchSaysSo() {
        add("Kečup", Location.PANTRY, days = -1)

        composeRule.onNodeWithText(str(R.string.status_expired), substring = true).assertIsDisplayed()
    }

    @Test
    fun detailOfExpiredBatchTellsWhenItExpired() {
        add("Kečup", Location.PANTRY, days = -40)

        composeRule.onNodeWithText("Kečup").performClick()

        val locale = composeRule.activity.resources.configuration.locales[0]
        val date = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
            .format(LocalDate.now().minusDays(40))
        waitForText(date)
        composeRule.onNodeWithText(str(R.string.status_expired)).assertIsDisplayed()
    }

    @Test
    fun chipShowsOnlyThatPlace() {
        add("Mléko", Location.FRIDGE, days = 3)
        add("Hrášek", Location.FREEZER, days = 90)
        composeRule.onNodeWithText("Mléko").assertIsDisplayed()

        chip(R.string.location_freezer).performClick()

        composeRule.onNodeWithText("Hrášek").assertIsDisplayed()
        composeRule.onNodeWithText("Mléko").assertDoesNotExist()
    }

    @Test
    fun emptyPlaceHasItsOwnMessage() {
        add("Mléko", Location.FRIDGE, days = 3)
        composeRule.onNodeWithText("Mléko").assertIsDisplayed()

        chip(R.string.location_pantry).performClick()

        composeRule.onNodeWithText(str(R.string.inventory_empty_pantry)).assertIsDisplayed()
    }

    @Test
    fun eatingOneFromListLowersCount() {
        add("Jogurt", Location.FRIDGE, days = 10, count = 2)

        oneButton(R.string.action_eat_one, "Jogurt").performClick()

        waitForText(str(R.string.batch_count, 1))
        composeRule.onNodeWithText(str(R.string.restock_offer, "Jogurt")).assertDoesNotExist()
    }

    @Test
    fun lastPieceCanBeAddedToShoppingList() {
        val yogurt = add("Jogurt", Location.FRIDGE, days = 10)

        oneButton(R.string.action_throw_one, "Jogurt").performClick()
        waitForText(str(R.string.restock_offer, "Jogurt"))
        composeRule.onNodeWithText(str(R.string.inventory_empty_title)).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.action_add)).performClick()

        composeRule.waitUntil(5_000) { isOnShoppingList(yogurt) }
        composeRule.waitUntil(5_000) { !isShown(str(R.string.restock_offer, "Jogurt")) }
    }

    @Test
    fun offerSurvivesRotationButDoesNotComeBackOnceDismissed() {
        val yogurt = add("Jogurt", Location.FRIDGE, days = 10)
        oneButton(R.string.action_eat_one, "Jogurt").performClick()
        waitForText(str(R.string.restock_offer, "Jogurt"))

        composeRule.activityRule.scenario.recreate()
        waitForText(str(R.string.restock_offer, "Jogurt"))

        composeRule.onNodeWithContentDescription(str(androidx.compose.material3.R.string.m3c_snackbar_dismiss))
            .performClick()
        composeRule.waitUntil(5_000) { !isShown(str(R.string.restock_offer, "Jogurt")) }
        composeRule.activityRule.scenario.recreate()
        waitForText(str(R.string.inventory_empty_title))
        composeRule.onNodeWithText(str(R.string.restock_offer, "Jogurt")).assertDoesNotExist()
        assertFalse(isOnShoppingList(yogurt))
    }
}
