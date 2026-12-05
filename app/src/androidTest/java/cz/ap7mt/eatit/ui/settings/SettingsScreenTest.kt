package cz.ap7mt.eatit.ui.settings

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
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
class SettingsScreenTest {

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

    private fun days(count: Int): String =
        composeRule.activity.resources.getQuantityString(R.plurals.settings_days, count, count)

    private fun openSettings() =
        composeRule.onNodeWithContentDescription(str(R.string.action_settings)).performClick()

    @Test
    fun defaultThresholdIsSelectedAndSourceIsShown() {
        openSettings()

        composeRule.onNodeWithText(days(2)).assertIsSelected()
        composeRule.onNodeWithText(str(R.string.settings_data_source)).assertIsDisplayed()
    }

    @Test
    fun longerThresholdMarksBatchAsSoon() {
        runBlocking {
            val cheese = products.createManual("Sýr", barcode = null)
            inventory.addBatch(cheese.id, Location.FRIDGE, count = 1, expiryDate = LocalDate.now().plusDays(4))
        }
        val inFourDays = composeRule.activity.resources.getQuantityString(R.plurals.status_in_days, 4, 4)
        composeRule.onNodeWithText("Sýr").assertIsDisplayed()
        composeRule.onNodeWithText(inFourDays, substring = true).assertDoesNotExist()

        openSettings()
        composeRule.onNodeWithText(days(5)).performClick()
        composeRule.onNodeWithContentDescription(str(R.string.action_back)).performClick()

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodes(hasText(inFourDays, substring = true)).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
