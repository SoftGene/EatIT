package cz.ap7mt.eatit.notification

import android.Manifest
import android.app.ActivityOptions
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.SystemClock
import android.service.notification.StatusBarNotification
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.rule.GrantPermissionRule
import cz.ap7mt.eatit.MainActivity
import cz.ap7mt.eatit.R
import cz.ap7mt.eatit.domain.expiry.Digest
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.util.Locale

/** Posts real notifications and reads them back from the system. */
@HiltAndroidTest
class AndroidDigestNotifierTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    // Android 12 and lower have no such permission: notifications are allowed there from the start.
    @get:Rule(order = 1)
    val permissionRule: GrantPermissionRule =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            GrantPermissionRule.grant(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            GrantPermissionRule.grant()
        }

    @get:Rule(order = 2)
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val manager = context.getSystemService(NotificationManager::class.java)

    @Before
    @After
    fun removeNotifications() {
        manager.cancelAll()
        waitUntil { manager.activeNotifications.isEmpty() }
    }

    private fun waitUntil(condition: () -> Boolean) {
        val end = SystemClock.uptimeMillis() + 5_000
        while (!condition() && SystemClock.uptimeMillis() < end) SystemClock.sleep(50)
    }

    /** The app in the given language, whatever the language of the device. */
    private fun contextIn(language: String): Context = context.createConfigurationContext(
        Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag(language)) }
    )

    private fun show(digest: Digest, language: String = "cs"): StatusBarNotification {
        assertTrue(AndroidDigestNotifier(contextIn(language)).show(digest))
        waitUntil { manager.activeNotifications.isNotEmpty() }
        return manager.activeNotifications.single()
    }

    private fun StatusBarNotification.text(key: String): String? =
        notification.extras.getCharSequence(key)?.toString()

    @Test
    fun digestIsShownInCzech() {
        val shown = show(Digest(listOf("Mléko", "Jogurt ×3"), listOf("Sýr"), moreCount = 2))

        assertEquals("Spotřebuj brzy", shown.text(Notification.EXTRA_TITLE))
        assertEquals("Dnes končí: Mléko, Jogurt ×3", shown.text(Notification.EXTRA_TEXT))
        assertEquals(
            "Dnes končí: Mléko, Jogurt ×3\nBrzy končí: Sýr\n+2 další",
            shown.text(Notification.EXTRA_BIG_TEXT),
        )
    }

    @Test
    fun emptyPartsAreLeftOut() {
        val shown = show(Digest(emptyList(), listOf("Sýr"), moreCount = 0))

        assertEquals("Brzy končí: Sýr", shown.text(Notification.EXTRA_TEXT))
        assertEquals("Brzy končí: Sýr", shown.text(Notification.EXTRA_BIG_TEXT))
    }

    @Test
    fun digestIsShownInEnglish() {
        val shown = show(Digest(listOf("Milk"), listOf("Cheese"), moreCount = 1), language = "en")

        assertEquals("Use it soon", shown.text(Notification.EXTRA_TITLE))
        assertEquals("Ends today: Milk\nEnds soon: Cheese\n+1 more", shown.text(Notification.EXTRA_BIG_TEXT))
    }

    @Test
    fun digestHasItsOwnChannel() {
        val shown = show(Digest(listOf("Mléko"), emptyList(), moreCount = 0))

        assertEquals("expiry", shown.notification.channelId)
        assertEquals("Expirace", manager.getNotificationChannel("expiry").name)
    }

    @Test
    fun nextDigestReplacesTheOldOne() {
        show(Digest(listOf("Mléko"), emptyList(), moreCount = 0))
        AndroidDigestNotifier(contextIn("cs")).show(Digest(listOf("Kefír"), emptyList(), moreCount = 0))

        waitUntil { manager.activeNotifications.single().text(Notification.EXTRA_TEXT) == "Dnes končí: Kefír" }
        assertEquals("Dnes končí: Kefír", manager.activeNotifications.single().text(Notification.EXTRA_TEXT))
    }

    @Test
    fun tapOpensInventoryFromAnotherScreen() {
        val inventoryTab = hasText(context.getString(R.string.tab_inventory)) and isSelectable() and isSelected()
        composeRule.onNodeWithContentDescription(context.getString(R.string.action_settings)).performClick()
        composeRule.onNodeWithText(context.getString(R.string.screen_settings)).assertIsDisplayed()
        composeRule.onNode(inventoryTab).assertDoesNotExist()

        val tap: PendingIntent? = show(Digest(listOf("Mléko"), emptyList(), moreCount = 0)).notification.contentIntent
        assertNotNull(tap)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) assertTrue(tap!!.isImmutable)
        tap!!.sendLikeSystemUi()

        composeRule.waitUntil(10_000) { composeRule.onAllNodes(inventoryTab).fetchSemanticsNodes().isNotEmpty() }
        composeRule.onNode(inventoryTab).assertIsDisplayed()
    }

    /** Whoever sends a PendingIntent must allow it to open an activity; the notification shade does. */
    private fun PendingIntent.sendLikeSystemUi() {
        val options = ActivityOptions.makeBasic()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            @Suppress("DEPRECATION")
            options.setPendingIntentBackgroundActivityStartMode(
                ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
            )
        }
        send(context, 0, null, null, null, null, options.toBundle())
    }
}
