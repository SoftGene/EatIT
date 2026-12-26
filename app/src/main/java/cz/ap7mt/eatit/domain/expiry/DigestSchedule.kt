package cz.ap7mt.eatit.domain.expiry

import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime

/** Local time of the daily digest. */
val DIGEST_TIME: LocalTime = LocalTime.of(8, 0)

/**
 * Time left until the nearest [DIGEST_TIME]; zero when it is exactly now.
 *
 * [now] has a time zone, so in the night when the clocks change the result is an hour
 * shorter or longer and the digest still comes at eight.
 */
fun delayUntilDigest(now: ZonedDateTime): Duration {
    val today = now.with(DIGEST_TIME)
    val next = if (today.isBefore(now)) today.plusDays(1) else today
    return Duration.between(now, next)
}
