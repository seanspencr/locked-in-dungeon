package com.example.lockedindungeon.services

import android.accessibilityservice.AccessibilityService
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.provider.Settings
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import androidx.core.app.NotificationCompat
import com.example.lockedindungeon.R
import com.example.lockedindungeon.data.local.repositories.AppDatastoreRepository
import com.example.lockedindungeon.usecase.AppBlockerUseCase
import com.example.lockedindungeon.usecase.AppNotificationChannelsUseCase
import dagger.hilt.EntryPoints
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch


/**
 * Feeds accessibility events to [AppBlockerUseCase], which owns the blocking rules and the block screen.
 *
 * The service only does what an AccessibilityService alone can do: receive events and notice when it
 * gets unbound. Which packages wake it up is configured in `res/xml/accessibilityservice.xml`.
 */
class ScreenDetectionAccesibilityService : AccessibilityService() {

    private lateinit var stateRepository : AppDatastoreRepository
    private lateinit var appBlockerUseCase : AppBlockerUseCase
    private lateinit var appNotificationChannelsUseCase : AppNotificationChannelsUseCase
    private lateinit var serviceScope : CoroutineScope

//    IDK WHAT IS THIS tapi katanya karena accessibility service ga ngikut lifecycle yg bisa diurus sm hilt jadi gabisa
    @dagger.hilt.EntryPoint
    @dagger.hilt.InstallIn(dagger.hilt.components.SingletonComponent::class)
    interface AppBlockServiceEntryPoint {
        fun getStateRepository() : AppDatastoreRepository
        fun getAppBlockerUseCase() : AppBlockerUseCase
        fun getAppNotificationChannelsUseCase() : AppNotificationChannelsUseCase
    }

    companion object {
        val tag : String = "AppBlockService"

        /** Event types worth evaluating, everything else is noise for the blocker. */
        private val WATCHED_EVENTS = intArrayOf(
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED,
            AccessibilityEvent.TYPE_WINDOWS_CHANGED,
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
        )
    }

    override fun onCreate() {
        val entryPoint = EntryPoints.get(
            applicationContext,
            AppBlockServiceEntryPoint::class.java
        )
        stateRepository = entryPoint.getStateRepository()
        appBlockerUseCase = entryPoint.getAppBlockerUseCase()
        appNotificationChannelsUseCase = entryPoint.getAppNotificationChannelsUseCase()
        serviceScope = CoroutineScope(Dispatchers.IO)
        super.onCreate()
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.d(tag, "Service started")
        // the service is back, the "turn it back on" warning is obsolete
        cancelServiceDownNotification()
    }

    override fun onAccessibilityEvent(event : AccessibilityEvent?) {
        val ev = event ?: return

        // cheap checks first, the blocking decision itself runs off the main thread
        if (!appBlockerUseCase.isBlockingActive.value) return
        if (ev.packageName == applicationContext.packageName) return
        if (ev.eventType !in WATCHED_EVENTS) return

        val packageName = ev.packageName?.toString() ?: return
        val source = ev.source

        serviceScope.launch {
            appBlockerUseCase.onScreenChanged(packageName, source)
        }
    }

    override fun onInterrupt() {
        Log.d(tag, "Service interrupted, blocking stays active and the streak restarts")
        serviceScope.launch {
            stateRepository.resetStreak()
        }
        notifyServiceDown()
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onUnbind(intent : Intent?) : Boolean {
        // blocking stays on: the user did not ask to unblock, the service just got unbound. The
        // streak has to restart though, an interrupted service must not keep counting days.
        serviceScope.launch {
            stateRepository.resetStreak()
        }
        notifyServiceDown()
        return super.onUnbind(intent)
    }

    /**
     * Blocking is not running anymore while this notification is up, so it has to be loud and it has
     * to lead straight to the accessibility settings page.
     */
    private fun notifyServiceDown() {
        val notificationManager = getSystemService(NotificationManager::class.java) ?: return

        val openSettings = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            openSettings,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val message = "The blocking service got turned off, so nothing is being blocked right now. " +
            "Tap here to enable the accessibility service again."

        val notification = NotificationCompat.Builder(
            this,
            appNotificationChannelsUseCase.accessibilityDownNotificationId()
        )
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Blocking service is down")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ERROR)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        notificationManager.notify(AppNotificationChannelsUseCase.ACCESSIBILITY_DOWN_NOTIFICATION_ID, notification)
    }

    private fun cancelServiceDownNotification() {
        getSystemService(NotificationManager::class.java)
            ?.cancel(AppNotificationChannelsUseCase.ACCESSIBILITY_DOWN_NOTIFICATION_ID)
    }
}
