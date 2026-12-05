package io.github.isakpedersen.overtimetracker.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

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
        val today = LocalDate.now()
        DateDialog(
            selected = day.date,
            isSelectable = { canAddSessionOn(it, month, today) },
            isYearSelectable = { it == month.year },
            onPicked = {
                onDateChange(it)
                pickingDate = false
            },
            onDismiss = { pickingDate = false },
        )
    }
}
