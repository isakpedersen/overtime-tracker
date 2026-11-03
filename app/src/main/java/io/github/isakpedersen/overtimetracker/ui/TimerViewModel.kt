package io.github.isakpedersen.overtimetracker.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.isakpedersen.overtimetracker.OvertidApplication
import io.github.isakpedersen.overtimetracker.data.ActiveTimer
import io.github.isakpedersen.overtimetracker.data.OvertidDao
import io.github.isakpedersen.overtimetracker.data.Session
import io.github.isakpedersen.overtimetracker.data.minutes
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

data class TimerUiState(
    val today: LocalDate,
    val elapsedSeconds: Long,
    /** Null when the timer isn't running. */
    val runningSince: LocalTime?,
    val registeredTodayMinutes: Long,
) {
    val isRunning: Boolean get() = runningSince != null
}

/** The running session counts towards today only if it started today, like any other session. */
fun timerUiState(
    now: Instant,
    zone: ZoneId,
    activeStart: Instant?,
    todaySessions: List<Session>,
): TimerUiState {
    val today = now.atZone(zone).toLocalDate()
    val elapsed = activeStart?.let { Duration.between(it, now).coerceAtLeast(Duration.ZERO) }
        ?: Duration.ZERO
    val runningMinutes = activeStart
        ?.takeIf { it.atZone(zone).toLocalDate() == today }
        ?.let { Session(start = it, end = now).minutes.coerceAtLeast(0) }
        ?: 0
    return TimerUiState(
        today = today,
        elapsedSeconds = elapsed.seconds,
        runningSince = activeStart?.atZone(zone)?.toLocalTime(),
        registeredTodayMinutes = todaySessions.sumOf { it.minutes } + runningMinutes,
    )
}

class TimerViewModel(private val dao: OvertidDao) : ViewModel() {
    /** Null until the first database read, so a running timer doesn't flash as stopped. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<TimerUiState?> = run {
        val ticks = flow {
            while (true) {
                val now = Instant.now()
                emit(now)
                delay(1000 - now.toEpochMilli() % 1000)
            }
        }
        val todaySessions = ticks
            .map { LocalDate.ofInstant(it, ZoneId.systemDefault()) }
            .distinctUntilChanged()
            .flatMapLatest { today ->
                val zone = ZoneId.systemDefault()
                dao.observeSessionsStartedBetween(
                    from = today.atStartOfDay(zone).toInstant(),
                    to = today.plusDays(1).atStartOfDay(zone).toInstant(),
                )
            }
        combine(ticks, dao.observeActiveTimer(), todaySessions) { now, timer, sessions ->
            timerUiState(now, ZoneId.systemDefault(), timer?.start, sessions)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    }

    fun start() {
        // Whole seconds keep the display in step with the once-a-second ticks above.
        val start = Instant.now().truncatedTo(ChronoUnit.SECONDS)
        viewModelScope.launch { dao.startTimer(ActiveTimer(start = start)) }
    }

    fun stop() {
        val end = Instant.now()
        viewModelScope.launch { dao.stopTimer(end) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as OvertidApplication
                TimerViewModel(app.database.dao())
            }
        }
    }
}
