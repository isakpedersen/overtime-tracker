package io.github.isakpedersen.overtimetracker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.isakpedersen.overtimetracker.R
import io.github.isakpedersen.overtimetracker.data.LogDay
import io.github.isakpedersen.overtimetracker.data.Session
import io.github.isakpedersen.overtimetracker.data.edited
import io.github.isakpedersen.overtimetracker.data.minutes
import io.github.isakpedersen.overtimetracker.data.overlapping
import io.github.isakpedersen.overtimetracker.ui.theme.Accent
import io.github.isakpedersen.overtimetracker.ui.theme.DividerColor
import io.github.isakpedersen.overtimetracker.ui.theme.Muted
import io.github.isakpedersen.overtimetracker.ui.theme.OnBackground
import io.github.isakpedersen.overtimetracker.ui.theme.OvertidText
import io.github.isakpedersen.overtimetracker.ui.theme.Stop
import java.time.LocalTime
import java.time.ZoneId

/** Lists one day's sessions, each of which can be edited or deleted. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayOverviewSheet(
    day: LogDay,
    monthSessions: List<Session>,
    onDismiss: () -> Unit,
    onUpdate: (Session) -> Unit,
    onDelete: (Session) -> Unit,
) {
    val zone = ZoneId.systemDefault()
    var editing by remember { mutableStateOf<Session?>(null) }
    var deleting by remember { mutableStateOf<Session?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp)) {
            Text(formatDate(day.date), style = OvertidText.MonthName, color = OnBackground)
            Text(
                text = stringResource(R.string.day_total, formatDuration(day.minutes ?: 0L)),
                style = OvertidText.Body,
                color = Accent,
            )
        }
        HorizontalDivider(thickness = 1.dp, color = DividerColor)
        LazyColumn {
            items(day.sessions, key = { it.id }) { session ->
                SessionRow(
                    session = session,
                    zone = zone,
                    onEdit = { editing = session },
                    onDelete = { deleting = session },
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    editing?.let { session ->
        SessionDialog(
            title = stringResource(R.string.session_edit),
            session = session,
            isNew = false,
            otherSessions = monthSessions,
            zone = zone,
            onDismiss = { editing = null },
            onSave = {
                onUpdate(it)
                editing = null
            },
        )
    }
    deleting?.let { session ->
        DeleteSessionDialog(
            session = session,
            zone = zone,
            onDismiss = { deleting = null },
            onConfirm = {
                onDelete(session)
                deleting = null
            },
        )
    }
}

@Composable
private fun SessionRow(session: Session, zone: ZoneId, onEdit: () -> Unit, onDelete: () -> Unit) {
    Column(Modifier.padding(start = 20.dp, end = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(formatSessionRange(session, zone), style = OvertidText.Numeric, color = OnBackground)
                Text(
                    text = formatDuration(session.minutes),
                    style = OvertidText.Year,
                    color = Muted,
                )
            }
            IconButton(onClick = onEdit) {
                Icon(
                    painter = painterResource(R.drawable.ic_edit),
                    contentDescription = stringResource(R.string.session_edit),
                    tint = OnBackground,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    painter = painterResource(R.drawable.ic_delete),
                    contentDescription = stringResource(R.string.session_delete),
                    tint = Stop,
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = DividerColor)
    }
}

/** Edits a session's times. With [isNew], [session] is only a suggestion that hasn't been saved. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionDialog(
    title: String,
    session: Session,
    isNew: Boolean,
    otherSessions: List<Session>,
    zone: ZoneId,
    header: @Composable () -> Unit = {},
    onDismiss: () -> Unit,
    onSave: (Session) -> Unit,
) {
    val oldStart = session.start.atZone(zone).toLocalTime()
    val oldEnd = session.end.atZone(zone).toLocalTime()
    val startState = rememberTimePickerState(oldStart.hour, oldStart.minute, is24Hour = true)
    val endState = rememberTimePickerState(oldEnd.hour, oldEnd.minute, is24Hour = true)

    val startTime = LocalTime.of(startState.hour, startState.minute)
    val endTime = LocalTime.of(endState.hour, endState.minute)
    val edited = session.edited(startTime, endTime, zone)
    val isUnchanged = !isNew && edited == session
    val canSave = isUnchanged || edited.minutes > 0
    // An end before the start is saved as the next day, which is easy to do by mistake.
    val endsBeforeStart = !isUnchanged && endTime < startTime
    // Overlapping sessions both count in full, which would inflate the totals.
    val overlaps = if (isUnchanged) emptyList() else edited.overlapping(otherSessions)
    val needsConfirmation = endsBeforeStart || overlaps.isNotEmpty()
    val endsLaterDay =
        edited.end.atZone(zone).toLocalDate() != edited.start.atZone(zone).toLocalDate()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = OvertidText.MonthName) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                header()
                Text(stringResource(R.string.session_start), style = OvertidText.Body, color = Muted)
                TimeInput(startState)
                Text(stringResource(R.string.session_end), style = OvertidText.Body, color = Muted)
                TimeInput(endState)
                if (canSave) {
                    val duration = stringResource(
                        if (endsLaterDay) R.string.session_duration_next_day else R.string.session_duration,
                        formatDuration(edited.minutes),
                    )
                    if (needsConfirmation) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_warning),
                                contentDescription = null,
                                tint = Stop,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(duration, style = OvertidText.BodyStrong, color = Stop)
                        }
                        if (endsBeforeStart) {
                            Text(
                                text = stringResource(R.string.session_end_before_start_warning),
                                style = OvertidText.Body,
                                color = Stop,
                            )
                        }
                        if (overlaps.isNotEmpty()) {
                            Text(
                                text = stringResource(
                                    R.string.session_overlap_warning,
                                    overlaps.joinToString { formatSessionRange(it, zone) },
                                ),
                                style = OvertidText.Body,
                                color = Stop,
                            )
                        }
                        Text(
                            text = stringResource(R.string.session_confirm_question),
                            style = OvertidText.Body,
                            color = Stop,
                        )
                    } else {
                        Text(duration, style = OvertidText.Body, color = OnBackground)
                    }
                } else {
                    Text(stringResource(R.string.session_times_equal), style = OvertidText.Body, color = Stop)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(edited) }, enabled = canSave) {
                if (needsConfirmation) {
                    Text(stringResource(R.string.action_save_anyway), color = Stop)
                } else {
                    Text(stringResource(R.string.action_save))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Composable
private fun DeleteSessionDialog(
    session: Session,
    zone: ZoneId,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.session_delete_title), style = OvertidText.MonthName) },
        text = {
            Text(
                text = stringResource(
                    R.string.session_delete_message,
                    formatSessionRange(session, zone),
                    formatDuration(session.minutes),
                ),
                style = OvertidText.Body,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.action_delete), color = Stop)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}
