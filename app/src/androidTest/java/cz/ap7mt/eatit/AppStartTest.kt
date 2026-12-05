package cz.ap7mt.eatit

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test

@HiltAndroidTest
class AppStartTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun str(@StringRes id: Int): String = composeRule.activity.getString(id)

    @Test
    fun emptyInventoryIsShownOnStart() {
        composeRule.onNodeWithText(str(R.string.inventory_empty_title)).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(str(R.string.action_settings)).assertIsDisplayed()
    }
}
