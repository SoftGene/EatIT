package cz.ap7mt.eatit

import android.content.pm.ActivityInfo
import androidx.annotation.StringRes
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import cz.ap7mt.eatit.domain.model.Location
import cz.ap7mt.eatit.domain.repository.InventoryRepository
import cz.ap7mt.eatit.domain.repository.ProductRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import javax.inject.Inject

@HiltAndroidTest
class NavigationTest {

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

    private fun str(@StringRes id: Int, vararg args: Any): String =
        composeRule.activity.getString(id, *args)

    /** A bottom-bar tab: the only selectable node with this label. */
    private fun tab(@StringRes labelRes: Int): SemanticsNodeInteraction =
        composeRule.onNode(hasText(str(labelRes)) and isSelectable())

    @Test
    fun appStartsOnInventoryTab() {
        tab(R.string.tab_inventory).assertIsSelected()
    }

    @Test
    fun clickingShoppingTabSelectsIt() {
        tab(R.string.tab_shopping).performClick()

        tab(R.string.tab_shopping).assertIsSelected()
        tab(R.string.tab_inventory).assertIsNotSelected()
    }

    @Test
    fun clickingStatsTabSelectsIt() {
        tab(R.string.tab_stats).performClick()

        tab(R.string.tab_stats).assertIsSelected()
    }

    @Test
    fun settingsOpensWithoutBottomBarAndBackReturns() {
        composeRule.onNodeWithContentDescription(str(R.string.action_settings)).performClick()

        composeRule.onNodeWithText(str(R.string.screen_settings)).assertIsDisplayed()
        tab(R.string.tab_inventory).assertDoesNotExist()

        composeRule.onNodeWithContentDescription(str(R.string.action_back)).performClick()

        tab(R.string.tab_inventory).assertIsSelected()
    }

    /** A phone on its side is low: tabs under the list would leave room for one row. */
    @Test
    fun tabsAreAtTheSideInLandscape() {
        composeRule.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        composeRule.waitUntil(10_000) { composeRule.activity.resources.configuration.screenHeightDp < 480 }
        composeRule.waitForIdle()

        val inventory = tab(R.string.tab_inventory).fetchSemanticsNode().boundsInRoot
        val stats = tab(R.string.tab_stats).fetchSemanticsNode().boundsInRoot
        assertEquals("one above the other", inventory.center.x, stats.center.x, 1f)

        val statusBar = ViewCompat.getRootWindowInsets(composeRule.activity.window.decorView)!!
            .getInsets(WindowInsetsCompat.Type.statusBars()).top
        val settings = composeRule.onNodeWithContentDescription(str(R.string.action_settings)).fetchSemanticsNode()
        assertTrue("the status bar covers the top bar", settings.boundsInRoot.top >= statusBar)

        tab(R.string.tab_stats).performClick()
        tab(R.string.tab_stats).assertIsSelected()
    }

    @Test
    fun clickingRowOpensDetailOfThatBatch() {
        runBlocking {
            for (name in listOf("Jogurt", "Kefír")) {
                val product = products.createManual(name, barcode = null)
                inventory.addBatch(product.id, Location.FRIDGE, count = 1, expiryDate = null)
            }
        }

        composeRule.onNodeWithText("Kefír").performClick()

        composeRule.onNodeWithText(str(R.string.screen_batch_detail)).assertIsDisplayed()
        composeRule.onNodeWithText("Kefír").assertIsDisplayed()
        composeRule.onNodeWithText("Jogurt").assertDoesNotExist()
    }
}
