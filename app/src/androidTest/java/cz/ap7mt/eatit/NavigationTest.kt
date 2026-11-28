package cz.ap7mt.eatit

import androidx.annotation.StringRes
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NavigationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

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
        composeRule.onAllNodes(isSelectable()).assertCountEquals(0)

        composeRule.onNodeWithContentDescription(str(R.string.action_back)).performClick()

        tab(R.string.tab_inventory).assertIsSelected()
    }

    @Test
    fun detailReceivesBatchIdFromRoute() {
        composeRule.onNodeWithText(str(R.string.debug_open_sample_batch)).performClick()

        composeRule.onNodeWithText(str(R.string.placeholder_batch_id, 1L)).assertIsDisplayed()
    }
}