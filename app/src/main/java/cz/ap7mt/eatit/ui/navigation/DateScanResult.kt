package cz.ap7mt.eatit.ui.navigation

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate

/**
 * What the date scanner leaves for the form that opened it. [handle] belongs to the form's
 * back stack entry, so the result survives rotation and process death until the form takes it.
 */
class DateScanResult(private val handle: SavedStateHandle) {

    /** The scanned date as an epoch day; null when there is nothing new. */
    val scannedEpochDay: StateFlow<Long?> = handle.getStateFlow(KEY_EPOCH_DAY, null)

    /** The user chose "Zadat ručně" in the scanner: the form opens its calendar. */
    val openCalendar: StateFlow<Boolean> = handle.getStateFlow(KEY_OPEN_CALENDAR, false)

    fun setDate(date: LocalDate) {
        handle[KEY_EPOCH_DAY] = date.toEpochDay()
    }

    fun askForCalendar() {
        handle[KEY_OPEN_CALENDAR] = true
    }

    /** The form has taken the result: it must not come back after a rotation. */
    fun clear() {
        handle[KEY_EPOCH_DAY] = null
        handle[KEY_OPEN_CALENDAR] = false
    }

    private companion object {
        const val KEY_EPOCH_DAY = "scanned_expiry_epoch_day"
        const val KEY_OPEN_CALENDAR = "open_expiry_calendar"
    }
}
