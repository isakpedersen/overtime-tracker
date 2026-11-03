package io.github.isakpedersen.overtimetracker.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.isakpedersen.overtimetracker.R
import io.github.isakpedersen.overtimetracker.ui.theme.ClockIdle
import io.github.isakpedersen.overtimetracker.ui.theme.Muted
import io.github.isakpedersen.overtimetracker.ui.theme.OnBackground
import io.github.isakpedersen.overtimetracker.ui.theme.OvertidText
import io.github.isakpedersen.overtimetracker.ui.theme.Subtle

@Composable
fun TimerScreen(viewModel: TimerViewModel = viewModel(factory = TimerViewModel.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // The timer works either way, so the answer doesn't need handling here.
    val notificationPermission = rememberLauncherForActivityResult(RequestPermission()) {}
    state?.let {
        TimerContent(
            state = it,
            onStart = {
                val permission = Manifest.permission.POST_NOTIFICATIONS
                if (context.checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
                    notificationPermission.launch(permission)
                }
                viewModel.start()
            },
            onStop = viewModel::stop,
        )
    }
}

@Composable
private fun TimerContent(state: TimerUiState, onStart: () -> Unit, onStop: () -> Unit) {
    // Scrolls only when the content doesn't fit, such as on small screens or in landscape.
    BoxWithConstraints {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .fillMaxWidth()
                .heightIn(min = maxHeight),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                Modifier.padding(start = 28.dp, end = 28.dp, top = headerTopPadding(56.dp)),
            ) {
                Text(stringResource(R.string.timer_overline), style = OvertidText.Overline, color = Muted)
                Text(formatDate(state.today), style = OvertidText.DateHeading, color = OnBackground)
            }

            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(56.dp),
            ) {
                ClockBlock(state)
                TimerButton(state.isRunning, onToggle = if (state.isRunning) onStop else onStart)
                RegisteredToday(state.registeredTodayMinutes)
            }

            // With SpaceBetween, this empty last child centres the block above in the free space.
            Spacer(Modifier.height(0.dp))
        }
    }
}

@Composable
private fun ClockBlock(state: TimerUiState) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = formatClock(state.elapsedSeconds),
            style = OvertidText.Clock,
            color = if (state.isRunning) OnBackground else ClockIdle,
        )
        Text(
            text = state.runningSince?.let {
                stringResource(R.string.timer_status_running, formatTime(it))
            } ?: stringResource(R.string.timer_status_idle),
            style = OvertidText.Body,
            color = Muted,
        )
    }
}

@Composable
private fun RegisteredToday(totalMinutes: Long) {
    val label = stringResource(R.string.timer_registered_today)
    Text(
        text = buildAnnotatedString {
            append(label)
            append(' ')
            withStyle(SpanStyle(color = OnBackground, fontWeight = FontWeight.Medium)) {
                append(formatDuration(totalMinutes))
            }
        },
        style = OvertidText.Body,
        color = Subtle,
    )
}
