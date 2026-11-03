package io.github.isakpedersen.overtimetracker.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import io.github.isakpedersen.overtimetracker.R
import io.github.isakpedersen.overtimetracker.data.LogDay
import io.github.isakpedersen.overtimetracker.data.Session
import io.github.isakpedersen.overtimetracker.data.canAddSessionOn
import io.github.isakpedersen.overtimetracker.data.newSessionDraft
import io.github.isakpedersen.overtimetracker.ui.theme.Muted
import io.github.isakpedersen.overtimetracker.ui.theme.OvertidText
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset

/** The edit dialog with a date field added, for logging a session by hand. */
@Composable
fun AddSessionDialog(
    day: LogDay,
    month: YearMonth,
    monthSessions: List<Session>,
    onDateChange: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    onSave: (Session) -> Unit,
) {
    val zone = ZoneId.systemDefault()
    var pickingDate by remember { mutableStateOf(false) }
    // Fixed for each date, so the suggested times don't move while the dialog is in use.
    val draft = remember(day.date) { newSessionDraft(day.date, day.sessions, zone) }

    SessionDialog(
        title = stringResource(R.string.session_add),
        session = draft,
        isNew = true,
        otherSessions = monthSessions,
        zone = zone,
        header = {
            Column {
                Text(stringResource(R.string.session_date), style = OvertidText.Body, color = Muted)
                TextButton(onClick = { pickingDate = true }) {
                    Text(formatDate(day.date), style = OvertidText.BodyStrong)
                }
            }
        },
        onDismiss = onDismiss,
        onSave = onSave,
    )

    if (pickingDate) {
        SessionDatePicker(
            selected = day.date,
            month = month,
            onPicked = {
                onDateChange(it)
                pickingDate = false
            },
            onDismiss = { pickingDate = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SessionDatePicker(
    selected: LocalDate,
    month: YearMonth,
    onPicked: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    // The date picker works in UTC milliseconds, whatever the device's time zone is.
    val today = LocalDate.now()
    val state = rememberDatePickerState(
        initialSelectedDateMillis = selected.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                val date = Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate()
                return canAddSessionOn(date, month, today)
            }

            override fun isSelectableYear(year: Int): Boolean = year == month.year
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedDateMillis?.let { millis ->
                        onPicked(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                },
                enabled = state.selectedDateMillis != null,
            ) {
                Text(stringResource(R.string.action_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    ) {
        DatePicker(state)
    }
}
