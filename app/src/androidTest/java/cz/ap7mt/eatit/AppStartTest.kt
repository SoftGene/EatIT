package cz.ap7mt.eatit

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppStartTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun str(@StringRes id: Int): String = composeRule.activity.getString(id)

    @Test
    fun inventoryScreenIsShownOnStart() {
        composeRule.onNodeWithText(str(R.string.placeholder_coming_soon)).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(str(R.string.action_settings)).assertIsDisplayed()
    }
}