package cz.ap7mt.eatit.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.then
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import cz.ap7mt.eatit.ui.theme.EatITTheme
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class SegmentedPickerTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var selected by mutableIntStateOf(2)
    private val options = listOf(1, 2, 3, 5)

    /** On a narrow phone with the largest text "2 days" does not fit on one line, "1 day" does. */
    @Before
    fun showWithLargeText() = composeRule.setContent {
        DeviceConfigurationOverride(
            DeviceConfigurationOverride.ForcedSize(DpSize(360.dp, 640.dp)) then
                DeviceConfigurationOverride.FontScale(2f)
        ) {
            EatITTheme {
                SegmentedPicker(
                    options = options,
                    selected = selected,
                    onSelect = { selected = it },
                    label = { if (it == 1) "1 day" else "$it days" },
                )
            }
        }
    }

    @Test
    fun allOptionsAreEquallyHigh() {
        val heights = options.map { days ->
            composeRule.onNodeWithText(if (days == 1) "1 day" else "$days days").fetchSemanticsNode().size.height
        }

        assertEquals("$heights", 1, heights.distinct().size)
    }

    @Test
    fun clickSelectsOption() {
        composeRule.onNodeWithText("5 days").performClick()

        composeRule.onNodeWithText("5 days").assertIsSelected()
        assertEquals(5, selected)
    }
}
