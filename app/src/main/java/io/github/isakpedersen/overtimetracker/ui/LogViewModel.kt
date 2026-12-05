package io.github.isakpedersen.overtimetracker.ui

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.isakpedersen.overtimetracker.OvertidApplication
import io.github.isakpedersen.overtimetracker.data.CsvEntries
import io.github.isakpedersen.overtimetracker.data.MonthLog
import io.github.isakpedersen.overtimetracker.data.OvertidDao
import io.github.isakpedersen.overtimetracker.data.Session
import io.github.isakpedersen.overtimetracker.data.buildMonthLog
import io.github.isakpedersen.overtimetracker.data.defaultAddDate
import io.github.isakpedersen.overtimetracker.data.entriesToCsv
import io.github.isakpedersen.overtimetracker.data.parseCsv
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

data class CsvImport(val added: Int, val alreadySaved: Int)

class LogViewModel(private val dao: OvertidDao) : ViewModel() {
    private val month = MutableStateFlow(YearMonth.now())

    private val _openDay = MutableStateFlow<LocalDate?>(null)

    /** The day whose sessions are being shown in the overview, if any. */
    val openDay: StateFlow<LocalDate?> = _openDay

    private val _addingToDay = MutableStateFlow<LocalDate?>(null)

    /** The day a session is being added to by hand, if any. */
    val addingToDay: StateFlow<LocalDate?> = _addingToDay

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<MonthLog> = month
        .flatMapLatest { month ->
            val zone = ZoneId.systemDefault()
            dao.observeSessionsStartedBetween(
                from = month.atDay(1).atStartOfDay(zone).toInstant(),
                to = month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant(),
            ).map { sessions -> buildMonthLog(month, sessions, zone) }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            buildMonthLog(month.value, emptyList(), ZoneId.systemDefault()),
        )

    fun previousMonth() = month.update { it.minusMonths(1) }

    fun nextMonth() = month.update { it.plusMonths(1) }

    fun openDay(date: LocalDate) {
        _openDay.value = date
    }

    fun closeDay() {
        _openDay.value = null
    }

    fun startAdding() {
        _addingToDay.value = defaultAddDate(month.value, LocalDate.now())
    }

    fun changeAddDate(date: LocalDate) {
        _addingToDay.value = date
    }

    fun stopAdding() {
        _addingToDay.value = null
    }

    fun addSession(session: Session) {
        viewModelScope.launch { dao.insertSession(session) }
    }

    fun updateSession(session: Session) {
        viewModelScope.launch { dao.updateSession(session) }
    }

    fun deleteSession(session: Session) {
        viewModelScope.launch { dao.deleteSession(session) }
    }

    /** Writes every saved session and withdrawal to the file at [uri], and returns whether that worked. */
    suspend fun exportCsv(uri: Uri, resolver: ContentResolver): Boolean {
        val csv = entriesToCsv(
            CsvEntries(dao.allSessions(), dao.allWithdrawals()),
            ZoneId.systemDefault(),
        )
        return withContext(Dispatchers.IO) {
            try {
                val stream = resolver.openOutputStream(uri, "wt") ?: return@withContext false
                stream.use { it.write(csv.toByteArray()) }
                true
            } catch (_: IOException) {
                false
            } catch (_: SecurityException) {
                false
            }
        }
    }

    /** Adds the sessions and withdrawals from the file at [uri], or returns null if it can't be read as one. */
    suspend fun importCsv(uri: Uri, resolver: ContentResolver): CsvImport? {
        val csv = withContext(Dispatchers.IO) {
            try {
                resolver.openInputStream(uri)?.use { it.bufferedReader().readText() }
            } catch (_: IOException) {
                null
            } catch (_: SecurityException) {
                null
            }
        } ?: return null
        val entries = parseCsv(csv, ZoneId.systemDefault()) ?: return null
        val added = dao.importEntries(entries)
        return CsvImport(added = added, alreadySaved = entries.size - added)
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as OvertidApplication
                LogViewModel(app.database.dao())
            }
        }
    }
}
