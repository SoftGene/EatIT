package cz.ap7mt.eatit

import androidx.annotation.StringRes
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import cz.ap7mt.eatit.domain.model.ConsumptionKind
import cz.ap7mt.eatit.domain.model.Location
import cz.ap7mt.eatit.domain.repository.InventoryRepository
import cz.ap7mt.eatit.domain.repository.ProductRepository
import cz.ap7mt.eatit.domain.repository.ShoppingRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import javax.inject.Inject

/** Every control of every screen can be hit with a finger (48 dp) and says what it is. */
@HiltAndroidTest
class AccessibilityTest {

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
    fun fillEveryScreen() {
        hiltRule.inject()
        runBlocking {
            val yogurt = products.createManual("Jogurt", barcode = null)
            inventory.addBatch(yogurt.id, Location.FRIDGE, count = 2, expiryDate = LocalDate.now())
            val kefir = products.createManual("Kefír", barcode = null)
            inventory.addBatch(kefir.id, Location.FRIDGE, count = 1, expiryDate = null)
            val batch = inventory.addBatch(kefir.id, Location.PANTRY, count = 2, expiryDate = null)
            inventory.consume(batch, count = 1, kind = ConsumptionKind.THROWN)
            shopping.addProduct(kefir.id, "Kefír")
        }
        waitForText("Jogurt")
    }

    private fun str(@StringRes id: Int): String = composeRule.activity.getString(id)

    private fun waitForText(text: String) = composeRule.waitUntil(5_000) {
        composeRule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()
    }

    private fun openTab(@StringRes labelRes: Int) =
        composeRule.onNode(hasText(str(labelRes)) and isSelectable()).performClick()

    private fun SemanticsNode.label(): String {
        val description = config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
        val text = config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
        // The label of a text field is not its text: the field is typed in, not "clicked".
        val isField = SemanticsActions.SetText in config
        return (description + text).joinToString().ifBlank { if (isField) "field" else "" }
    }

    private fun assertControlsAreReachable(screen: String) {
        composeRule.waitForIdle()
        val minSize = 48 * composeRule.activity.resources.displayMetrics.density - 1
        val controls = composeRule.onAllNodes(hasClickAction()).fetchSemanticsNodes()
        assertTrue("$screen has controls", controls.isNotEmpty())

        val problems = controls.mapNotNull { node ->
            val area = node.touchBoundsInRoot
            when {
                node.label().isEmpty() -> "without a label at $area"
                area.width < minSize || area.height < minSize -> "${node.label()} is only ${area.size}"
                else -> null
            }
        }
        assertEquals("$screen: controls that are small or silent", emptyList<String>(), problems)
    }

    @Test
    fun tabsHaveReachableControls() {
        assertControlsAreReachable("inventory")

        openTab(R.string.tab_shopping)
        waitForText(str(R.string.shopping_add_label))
        assertControlsAreReachable("shopping")

        openTab(R.string.tab_stats)
        waitForText(str(R.string.stats_top_thrown))
        assertControlsAreReachable("stats")
    }

    @Test
    fun nestedScreensHaveReachableControls() {
        composeRule.onNodeWithText("Jogurt").performClick()
        waitForText(str(R.string.action_edit))
        assertControlsAreReachable("detail")

        composeRule.onNodeWithText(str(R.string.action_edit)).performClick()
        waitForText(str(R.string.action_save))
        assertControlsAreReachable("form")

        repeat(2) { composeRule.onNodeWithContentDescription(str(R.string.action_back)).performClick() }
        composeRule.onNodeWithContentDescription(str(R.string.action_settings)).performClick()
        waitForText(str(R.string.settings_threshold_title))
        assertControlsAreReachable("settings")
    }
}
