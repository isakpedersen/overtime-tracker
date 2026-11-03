package io.github.isakpedersen.overtimetracker

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import io.github.isakpedersen.overtimetracker.timer.TimerNotificationService
import io.github.isakpedersen.overtimetracker.ui.OvertidApp
import io.github.isakpedersen.overtimetracker.ui.theme.OvertidTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The app is always dark, so keep light system bar icons whatever the device theme is.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            OvertidTheme {
                OvertidApp()
            }
        }
        showNotificationWhileTimerRuns()
    }

    /**
     * Restarts each time the app resumes. That shows the notification straight after the permission
     * dialog closes, and brings it back if the app was force-stopped or updated.
     */
    private fun showNotificationWhileTimerRuns() {
        val dao = (application as OvertidApplication).database.dao()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                dao.observeActiveTimer().collect { timer ->
                    timer?.let { TimerNotificationService.start(this@MainActivity, it.start) }
                }
            }
        }
    }
}
