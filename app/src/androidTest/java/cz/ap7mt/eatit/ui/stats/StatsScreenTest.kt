package cz.ap7mt.eatit.ui.stats

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import cz.ap7mt.eatit.MainActivity
import cz.ap7mt.eatit.R
import cz.ap7mt.eatit.data.local.BatchDao
import cz.ap7mt.eatit.data.local.entity.ConsumptionEventEntity
import cz.ap7mt.eatit.domain.model.ConsumptionKind
import cz.ap7mt.eatit.domain.model.ConsumptionKind.EATEN
import cz.ap7mt.eatit.domain.model.ConsumptionKind.THROWN
import cz.ap7mt.eatit.domain.repository.ProductRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.text.NumberFormat
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

@HiltAndroidTest
class StatsScreenTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var products: ProductRepository

    /** Writes history rows with any date; the repository always uses "now". */
    @Inject
    lateinit var batches: BatchDao

    @Before
    fun openStats() {
        hiltRule.inject()
        composeRule.onNode(hasText(str(R.string.tab_stats)) and isSelectable()).performClick()
    }

    private fun str(@StringRes id: Int, vararg args: Any): String = composeRule.activity.getString(id, *args)

    private fun pieces(count: Int): String =
        composeRule.activity.resources.getQuantityString(R.plurals.stats_pieces, count, count)

    /** "25 %" in Czech, "25%" in English. */
    private fun percent(share: Double): String =
        NumberFormat.getPercentInstance(composeRule.activity.resources.configuration.locales[0]).format(share)

    private fun consumed(name: String, kind: ConsumptionKind, count: Int, daysAgo: Long = 0) = runBlocking {
        val product = products.findManualByName(name) ?: products.createManual(name, barcode = null)
        val at = Instant.now().minus(Duration.ofDays(daysAgo))
        batches.insertEvent(ConsumptionEventEntity(productId = product.id, kind = kind, count = count, at = at))
    }

    private fun waitForText(text: String) = composeRule.waitUntil(5_000) {
        composeRule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()
    }

    @Test
    fun emptyHistorySaysSoAndHasNoShare() {
        waitForText(str(R.string.stats_empty))

        composeRule.onNodeWithText(str(R.string.stats_thrown_share)).assertDoesNotExist()
    }

    @Test
    fun showsPiecesShareAndTopProducts() {
        consumed("Mléko", EATEN, 6)
        consumed("Jogurt", THROWN, 2)

        waitForText(pieces(6))
        composeRule.onNodeWithText(pieces(2)).assertIsDisplayed()
        composeRule.onNodeWithText(percent(0.25)).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.stats_top_thrown)).assertIsDisplayed()
        composeRule.onNodeWithText("Jogurt").assertIsDisplayed()
        composeRule.onNodeWithText("Mléko").assertDoesNotExist()
    }

    @Test
    fun nothingThrownHasNoTopList() {
        consumed("Mléko", EATEN, 6)

        waitForText(percent(0.0))
        composeRule.onNodeWithText(str(R.string.stats_top_thrown)).assertDoesNotExist()
    }

    @Test
    fun olderHistoryIsOnlyInAll() {
        consumed("Mléko", EATEN, 1)
        consumed("Jogurt", THROWN, 3, daysAgo = 31)
        waitForText(pieces(1))
        composeRule.onNodeWithText("Jogurt").assertDoesNotExist()

        composeRule.onNodeWithText(str(R.string.filter_all)).performClick()

        waitForText("Jogurt")
        composeRule.onNodeWithText(pieces(3)).assertIsDisplayed()
    }
}
