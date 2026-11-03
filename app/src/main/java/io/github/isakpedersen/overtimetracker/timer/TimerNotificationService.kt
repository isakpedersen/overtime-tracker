package io.github.isakpedersen.overtimetracker.timer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.os.IBinder
import androidx.compose.ui.graphics.toArgb
import io.github.isakpedersen.overtimetracker.OvertidApplication
import io.github.isakpedersen.overtimetracker.R
import io.github.isakpedersen.overtimetracker.ui.formatTime
import io.github.isakpedersen.overtimetracker.ui.theme.Accent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId

/**
 * Shows the running timer the way the system clock app shows a stopwatch: a silent notification
 * with the system counting up the time, and a button to stop it. Android 14 and up let the user
 * swipe it away on an unlocked phone, which leaves the timer running.
 *
 * It has no timer of its own. It runs for as long as the database says a timer is running, so it
 * ends however the timer was stopped.
 */
class TimerNotificationService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.timer_notification_channel),
            NotificationManager.IMPORTANCE_LOW,
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)

        val dao = (application as OvertidApplication).database.dao()
        scope.launch {
            dao.observeActiveTimer().takeWhile { it != null }.collect()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val startMillis = intent?.getLongExtra(EXTRA_START_MILLIS, NO_START) ?: NO_START
        if (startMillis == NO_START) {
            stopSelf(startId)
            return START_NOT_STICKY
        }
        startForeground(
            NOTIFICATION_ID,
            buildNotification(Instant.ofEpochMilli(startMillis)),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
        )
        return START_REDELIVER_INTENT
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildNotification(start: Instant): Notification {
        val startTime = formatTime(start.atZone(ZoneId.systemDefault()).toLocalTime())
        val stopAction = Notification.Action.Builder(
            Icon.createWithResource(this, R.drawable.ic_stopwatch),
            getString(R.string.timer_stop),
            PendingIntent.getBroadcast(
                this,
                0,
                Intent(this, StopTimerReceiver::class.java),
                PendingIntent.FLAG_IMMUTABLE,
            ),
        ).build()
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stopwatch)
            .setColor(Accent.toArgb())
            .setContentTitle(getString(R.string.timer_notification_title))
            .setContentText(getString(R.string.timer_status_running, startTime))
            .setContentIntent(openAppIntent())
            .setCategory(Notification.CATEGORY_STOPWATCH)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            // The system counts up from this time, so the app doesn't have to keep updating it.
            .setWhen(start.toEpochMilli())
            .setShowWhen(true)
            .setUsesChronometer(true)
            // Without this, Android may hold the notification back for the first 10 seconds.
            .setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(stopAction)
            .build()
    }

    private fun openAppIntent(): PendingIntent = PendingIntent.getActivity(
        this,
        0,
        packageManager.getLaunchIntentForPackage(packageName),
        PendingIntent.FLAG_IMMUTABLE,
    )

    companion object {
        private const val CHANNEL_ID = "timer"
        private const val NOTIFICATION_ID = 1
        private const val EXTRA_START_MILLIS = "start_millis"
        private const val NO_START = -1L

        /** Safe to call repeatedly, as it only shows the same notification again. */
        fun start(context: Context, timerStart: Instant) {
            val intent = Intent(context, TimerNotificationService::class.java)
                .putExtra(EXTRA_START_MILLIS, timerStart.toEpochMilli())
            try {
                context.startForegroundService(intent)
            } catch (_: IllegalStateException) {
                // Android doesn't allow this from the background. The timer is safe in the
                // database, and the notification comes back the next time the app is opened.
            }
        }
    }
}
