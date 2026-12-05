package cz.ap7mt.eatit.ui.inventory

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import cz.ap7mt.eatit.MainActivity
import cz.ap7mt.eatit.R
import cz.ap7mt.eatit.domain.model.Location
import cz.ap7mt.eatit.domain.repository.InventoryRepository
import cz.ap7mt.eatit.domain.repository.ProductRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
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

    @Before
    fun inject() {
        hiltRule.inject()
    }

    private fun str(@StringRes id: Int): String = composeRule.activity.getString(id)

    /** Puts a batch straight into the (in-memory) database. */
    private fun add(name: String, location: Location, days: Long?) = runBlocking {
        val product = products.createManual(name, barcode = null)
        inventory.addBatch(product.id, location, count = 1, expiryDate = days?.let { LocalDate.now().plusDays(it) })
    }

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
}
