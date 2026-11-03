package io.github.isakpedersen.overtimetracker.timer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.isakpedersen.overtimetracker.OvertidApplication
import io.github.isakpedersen.overtimetracker.data.OvertidDao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.Instant

/** The notification's STOPP button. The notification goes away once the timer is stopped. */
class StopTimerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val end = Instant.now()
        runInBackground(context) { dao -> dao.stopTimer(end) }
    }
}

/** Brings the notification back after a restart, as a timer keeps running through one. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        runInBackground(context) { dao ->
            dao.activeTimer()?.let { TimerNotificationService.start(context, it.start) }
        }
    }
}

private fun BroadcastReceiver.runInBackground(context: Context, work: suspend (OvertidDao) -> Unit) {
    val pending = goAsync()
    val dao = (context.applicationContext as OvertidApplication).database.dao()
    CoroutineScope(Dispatchers.Default).launch {
        try {
            work(dao)
        } finally {
            pending.finish()
        }
    }
}
