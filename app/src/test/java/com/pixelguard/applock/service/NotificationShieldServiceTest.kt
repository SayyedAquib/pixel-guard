package com.pixelguard.applock.service

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.os.UserHandle
import android.service.notification.StatusBarNotification
import com.google.common.truth.Truth.assertThat
import com.pixelguard.applock.AppLockApplication
import com.pixelguard.applock.domain.usecase.SessionManager
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NotificationShieldServiceTest {

    private lateinit var controller: ServiceController<NotificationShieldService>
    private lateinit var service: NotificationShieldService
    private val lockedPkg = "com.example.chat"

    @Before
    fun setUp() {
        SessionManager.clearAllSessions()
        SessionManager.resumeProtection()
        runBlocking {
            val repo = AppLockApplication.instance.repository
            repo.setAppLocked(lockedPkg, true)
            repo.updatePreferences { it.copy(isNotificationShieldEnabled = true) }
        }
        val app = RuntimeEnvironment.getApplication()
        val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        shadowOf(nm).setNotificationsEnabled(true)

        controller = Robolectric.buildService(NotificationShieldService::class.java)
        service = controller.create().get()
    }

    @After
    fun tearDown() {
        runBlocking {
            AppLockApplication.instance.repository.setAppLocked(lockedPkg, false)
        }
        SessionManager.clearAllSessions()
        controller.destroy()
    }

    @Test
    fun onNotificationPosted_selfCancellationDoesNotRemoveMaskedNotification() {
        val notif = Notification.Builder(service, AppLockApplication.CHANNEL_ID_MASKED)
            .setContentTitle("Secret")
            .setContentText("Private message")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .build()

        val sbn = StatusBarNotification(
            lockedPkg,
            lockedPkg,
            42,
            null,
            1000,
            0,
            0,
            notif,
            UserHandle.getUserHandleForUid(1000),
            System.currentTimeMillis()
        )

        service.onNotificationPosted(sbn)

        val nm = service.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadowNm = shadowOf(nm)
        val maskedTag = "${NotificationShieldService.MASKED_TAG_PREFIX}$lockedPkg"
        assertThat(shadowNm.getNotification(maskedTag, 42)).isNotNull()

        // Simulate asynchronous OS callback from Pixel Guard's own cancelNotification(sbn.key)
        service.onNotificationRemoved(sbn)

        // Masked placeholder must still be present
        assertThat(shadowNm.getNotification(maskedTag, 42)).isNotNull()

        // Subsequent external removal (e.g. source app dismissal) cancels the masked notification
        service.onNotificationRemoved(sbn)
        assertThat(shadowNm.getNotification(maskedTag, 42)).isNull()
    }
}
