package cz.ap7mt.eatit.ui.scanner

import android.os.Build
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType

/**
 * One short vibration: "the code is read". Touch feedback needs no VIBRATE permission
 * and respects the user's system setting. Android 10 and older have no "confirm" effect.
 */
fun HapticFeedback.confirmScan() = performHapticFeedback(
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackType.Confirm
    else HapticFeedbackType.LongPress
)
