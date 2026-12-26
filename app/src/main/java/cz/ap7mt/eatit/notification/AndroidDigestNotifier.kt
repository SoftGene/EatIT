package cz.ap7mt.eatit.notification

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import cz.ap7mt.eatit.MainActivity
import cz.ap7mt.eatit.R
import cz.ap7mt.eatit.domain.expiry.Digest
import cz.ap7mt.eatit.domain.expiry.DigestNotifier
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Shows the digest as an Android notification in the channel "Expirace". */
class AndroidDigestNotifier @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : DigestNotifier {

    private val manager = NotificationManagerCompat.from(context)

    // Lint wants a direct check of POST_NOTIFICATIONS; isAllowed() covers it on every Android version.
    @SuppressLint("MissingPermission")
    override fun show(digest: Digest): Boolean {
        createChannel()
        if (!isAllowed()) return false

        val lines = textLines(digest)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_inventory)
            .setContentTitle(context.getString(R.string.digest_title))
            // Collapsed: the most urgent line. Expanded: everything.
            .setContentText(lines.first())
            .setStyle(NotificationCompat.BigTextStyle().bigText(lines.joinToString("\n")))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(openInventory())
            .setAutoCancel(true)
            .build()
        // Always the same id: a new digest replaces the old one.
        manager.notify(NOTIFICATION_ID, notification)
        return true
    }

    /** The user can block the whole app or only this channel; notify() would then silently do nothing. */
    override fun isAllowed(): Boolean {
        val channel = manager.getNotificationChannelCompat(CHANNEL_ID)
        return manager.areNotificationsEnabled() &&
            channel?.importance != NotificationManagerCompat.IMPORTANCE_NONE
    }

    /** Creating a channel that already exists only updates its name (after a change of language). */
    private fun createChannel() {
        manager.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                .setName(context.getString(R.string.digest_channel))
                .build()
        )
    }

    private fun textLines(digest: Digest): List<String> = buildList {
        if (digest.endingToday.isNotEmpty()) {
            add(context.getString(R.string.digest_today, digest.endingToday.joinToString()))
        }
        if (digest.endingSoon.isNotEmpty()) {
            add(context.getString(R.string.digest_soon, digest.endingSoon.joinToString()))
        }
        if (digest.moreCount > 0) {
            add(context.getString(R.string.digest_more, digest.moreCount))
        }
    }

    /**
     * Zásoby is the start screen, so the app is opened from scratch: CLEAR_TASK closes
     * whatever screen was open before. IMMUTABLE: the system cannot change the intent.
     */
    private fun openInventory(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        return PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
    }

    private companion object {
        const val CHANNEL_ID = "expiry"
        const val NOTIFICATION_ID = 1
    }
}
