package cz.ap7mt.eatit.ui.components

import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import cz.ap7mt.eatit.R
import cz.ap7mt.eatit.domain.model.ExpiryStatus
import cz.ap7mt.eatit.domain.model.Location
import cz.ap7mt.eatit.ui.theme.StatusSoon
import cz.ap7mt.eatit.ui.theme.StatusToday
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

// How domain values look on screen. The domain has English enum names;
// the text the user sees comes from strings.xml in the app's language.

@StringRes
fun Location.labelRes(): Int = when (this) {
    Location.FRIDGE -> R.string.location_fridge
    Location.FREEZER -> R.string.location_freezer
    Location.PANTRY -> R.string.location_pantry
}

/** A date in the app's language: "12. 3. 2027" in Czech, "Mar 12, 2027" in English. */
@Composable
fun formatDate(date: LocalDate): String {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    }
    return formatter.format(date)
}

/** 0.25 as "25 %" in Czech and "25%" in English. */
@Composable
fun formatPercent(share: Double): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale) { NumberFormat.getPercentInstance(locale) }.format(share)
}

/** "Prošlé", "Dnes", "Zítra", "Za 3 dny", "do 12. 3. 2027" or "Bez data". */
@Composable
fun expiryLabel(status: ExpiryStatus, daysLeft: Long?, expiryDate: LocalDate?): String = when (status) {
    ExpiryStatus.EXPIRED -> stringResource(R.string.status_expired)
    ExpiryStatus.TODAY -> stringResource(R.string.status_today)
    ExpiryStatus.SOON -> {
        val days = (daysLeft ?: 1L).toInt()
        if (days == 1) {
            stringResource(R.string.status_tomorrow)
        } else {
            pluralStringResource(R.plurals.status_in_days, days, days)
        }
    }
    ExpiryStatus.OK -> stringResource(R.string.expiry_until, expiryDate?.let { formatDate(it) }.orEmpty())
    ExpiryStatus.NO_DATE -> stringResource(R.string.status_no_date)
}

/** Colour of the status marker. Text always says the status too, so colour is not the only signal. */
@Composable
fun statusColor(status: ExpiryStatus): Color = when (status) {
    ExpiryStatus.EXPIRED -> MaterialTheme.colorScheme.error
    ExpiryStatus.TODAY -> StatusToday
    ExpiryStatus.SOON -> StatusSoon
    ExpiryStatus.OK, ExpiryStatus.NO_DATE -> MaterialTheme.colorScheme.outlineVariant
}
