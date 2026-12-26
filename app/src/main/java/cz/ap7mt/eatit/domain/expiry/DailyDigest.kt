package cz.ap7mt.eatit.domain.expiry

import cz.ap7mt.eatit.domain.model.Batch
import cz.ap7mt.eatit.domain.model.Settings
import java.time.LocalDate

/** Shows the daily digest to the user. The domain does not know that it is an Android notification. */
interface DigestNotifier {

    /** False when the user has blocked notifications of the app in Android. */
    fun isAllowed(): Boolean

    /** Returns true only if the digest was really shown: the user can block notifications in Android. */
    fun show(digest: Digest): Boolean
}

/**
 * What to show on [today], or null to skip the day: the digest is turned off,
 * today's was already shown, or nothing ends within the threshold.
 */
fun digestToShow(settings: Settings, batches: List<Batch>, today: LocalDate): Digest? = when {
    !settings.notificationsEnabled -> null
    settings.lastDigestDay == today -> null
    else -> DigestBuilder.build(batches, today, settings.thresholdDays)
}
