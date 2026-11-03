package io.github.isakpedersen.overtimetracker.ui

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.isakpedersen.overtimetracker.R
import io.github.isakpedersen.overtimetracker.data.LogDay
import io.github.isakpedersen.overtimetracker.data.MonthLog
import io.github.isakpedersen.overtimetracker.ui.theme.Accent
import io.github.isakpedersen.overtimetracker.ui.theme.DividerColor
import io.github.isakpedersen.overtimetracker.ui.theme.Muted
import io.github.isakpedersen.overtimetracker.ui.theme.OnBackground
import io.github.isakpedersen.overtimetracker.ui.theme.Outline
import io.github.isakpedersen.overtimetracker.ui.theme.OvertidText
import io.github.isakpedersen.overtimetracker.ui.theme.Surface
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

private val ScreenPadding = 20.dp

@Composable
fun LogScreen(viewModel: LogViewModel = viewModel(factory = LogViewModel.Factory)) {
    val log by viewModel.uiState.collectAsStateWithLifecycle()
    val openDate by viewModel.openDay.collectAsStateWithLifecycle()
    val addingDate by viewModel.addingToDay.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val exportFile = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        // No file means the user backed out of choosing where to save it.
        if (uri != null) {
            scope.launch {
                val saved = viewModel.exportCsv(uri, context.contentResolver)
                val message = if (saved) R.string.log_export_done else R.string.log_export_failed
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val importFile = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = viewModel.importCsv(uri, context.contentResolver)
                Toast.makeText(context, importMessage(context, result), Toast.LENGTH_LONG).show()
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        LogHeader(log, onPrevious = viewModel::previousMonth, onNext = viewModel::nextMonth)
        DayList(
            log,
            onOpenDay = viewModel::openDay,
            onAddManually = viewModel::startAdding,
            onExport = { exportFile.launch("overtid-${LocalDate.now()}.csv") },
            onImport = { importFile.launch(arrayOf("text/*", "application/vnd.ms-excel")) },
        )
    }

    log.days.find { it.date == addingDate }?.let { day ->
        AddSessionDialog(
            day = day,
            month = log.month,
            monthSessions = log.days.flatMap { it.sessions },
            onDateChange = viewModel::changeAddDate,
            onDismiss = viewModel::stopAdding,
            onSave = {
                viewModel.addSession(it)
                viewModel.stopAdding()
            },
        )
    }

    val openDay = log.days.find { it.date == openDate }
    if (openDay != null) {
        // Close once the day's last session is deleted, as there is nothing left to show.
        LaunchedEffect(openDay.sessions.isEmpty()) {
            if (openDay.sessions.isEmpty()) viewModel.closeDay()
        }
        DayOverviewSheet(
            day = openDay,
            monthSessions = log.days.flatMap { it.sessions },
            onDismiss = viewModel::closeDay,
            onUpdate = viewModel::updateSession,
            onDelete = viewModel::deleteSession,
        )
    }
}

private fun importMessage(context: Context, result: CsvImport?): String {
    if (result == null) return context.getString(R.string.log_import_failed)
    val added = context.resources.getQuantityString(R.plurals.log_import_added, result.added, result.added)
    return if (result.alreadySaved == 0) {
        added
    } else {
        context.getString(R.string.log_import_already_saved, added, result.alreadySaved)
    }
}

@Composable
private fun LogHeader(log: MonthLog, onPrevious: () -> Unit, onNext: () -> Unit) {
    Column(
        Modifier.padding(
            start = ScreenPadding,
            end = ScreenPadding,
            top = headerTopPadding(48.dp),
            bottom = 16.dp,
        ),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            MonthArrow(R.drawable.ic_chevron_left, stringResource(R.string.log_previous_month), onPrevious)
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(formatMonthName(log.month), style = OvertidText.MonthName, color = OnBackground)
                Text(log.month.year.toString(), style = OvertidText.Year, color = Muted)
            }
            MonthArrow(R.drawable.ic_chevron_right, stringResource(R.string.log_next_month), onNext)
        }
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Surface, RoundedCornerShape(14.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = pluralStringResource(R.plurals.log_total_days, log.registeredDays, log.registeredDays),
                style = OvertidText.Body,
                color = Muted,
            )
            Text(formatDuration(log.totalMinutes), style = OvertidText.MonthTotal, color = Accent)
        }
    }
    HorizontalDivider(thickness = 1.dp, color = Outline)
}

@Composable
private fun MonthArrow(@DrawableRes icon: Int, description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Surface)
            .border(1.dp, Outline, CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), contentDescription = description, tint = OnBackground)
    }
}

@Composable
private fun DayList(
    log: MonthLog,
    onOpenDay: (LocalDate) -> Unit,
    onAddManually: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
) {
    val weekdays = stringArrayResource(R.array.weekdays_short)
    val listState = rememberLazyListState()
    LaunchedEffect(log.month) { listState.scrollToItem(0) }

    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = ScreenPadding, end = ScreenPadding, top = 16.dp, bottom = 8.dp),
    ) {
        Text(stringResource(R.string.log_column_day), style = OvertidText.ColumnTitle, color = Muted)
        Text(
            text = stringResource(R.string.log_column_logged),
            style = OvertidText.ColumnTitle,
            color = Muted,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
    LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
        items(log.days, key = { it.date.toEpochDay() }) { day ->
            DayRow(day, weekdays[day.date.dayOfWeek.value - 1], onOpen = { onOpenDay(day.date) })
        }
        // A future month has no days that can be logged yet.
        if (!log.month.isAfter(YearMonth.now())) {
            item { ListFooterButton(stringResource(R.string.log_add_manually), onAddManually) }
        }
        item { ListFooterButton(stringResource(R.string.log_export_csv), onExport) }
        item { ListFooterButton(stringResource(R.string.log_import_csv), onImport) }
    }
}

@Composable
private fun ListFooterButton(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        TextButton(
            onClick = onClick,
            colors = ButtonDefaults.textButtonColors(contentColor = Muted),
        ) {
            Text(text, style = OvertidText.Body)
        }
    }
}

@Composable
private fun DayRow(day: LogDay, weekday: String, onOpen: () -> Unit) {
    val isWeekend = day.date.dayOfWeek == DayOfWeek.SATURDAY || day.date.dayOfWeek == DayOfWeek.SUNDAY
    Column(Modifier.padding(horizontal = ScreenPadding)) {
        Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = formatDayNumber(day.date.dayOfMonth),
                style = OvertidText.Numeric,
                color = if (isWeekend) Muted else OnBackground,
                modifier = Modifier.width(44.dp),
            )
            Text(
                text = weekday,
                style = OvertidText.Weekday,
                color = Muted,
                modifier = Modifier.width(56.dp),
            )
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                day.minutes?.let { TimeButton(formatDuration(it), onOpen) }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = DividerColor)
    }
}

/** A 32 dp pill that can be tapped anywhere in the row's full 40 dp height. */
@Composable
private fun TimeButton(text: String, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = Modifier
            .height(40.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClickLabel = stringResource(R.string.log_open_day),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .height(32.dp)
                .clip(shape)
                .background(Surface)
                .border(1.dp, Outline, shape)
                .indication(interactionSource, ripple())
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text, style = OvertidText.Numeric, color = OnBackground)
        }
    }
}
