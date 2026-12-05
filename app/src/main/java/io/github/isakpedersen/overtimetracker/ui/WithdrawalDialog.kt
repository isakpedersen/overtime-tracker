package io.github.isakpedersen.overtimetracker.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.isakpedersen.overtimetracker.R
import io.github.isakpedersen.overtimetracker.data.Bank
import io.github.isakpedersen.overtimetracker.data.Withdrawal
import io.github.isakpedersen.overtimetracker.data.WithdrawalType
import io.github.isakpedersen.overtimetracker.data.parseLength
import io.github.isakpedersen.overtimetracker.ui.theme.Accent
import io.github.isakpedersen.overtimetracker.ui.theme.AccentContainer
import io.github.isakpedersen.overtimetracker.ui.theme.Muted
import io.github.isakpedersen.overtimetracker.ui.theme.OnBackground
import io.github.isakpedersen.overtimetracker.ui.theme.OvertidText
import io.github.isakpedersen.overtimetracker.ui.theme.Stop
import io.github.isakpedersen.overtimetracker.ui.theme.Surface

@get:StringRes
internal val WithdrawalType.label: Int
    get() = when (this) {
        WithdrawalType.TimeOff -> R.string.withdrawal_time_off
        WithdrawalType.Payout -> R.string.withdrawal_payout
    }

/** Takes hours out of the bank, or edits an earlier withdrawal. One with id 0 is only a suggestion. */
@Composable
fun WithdrawalDialog(
    withdrawal: Withdrawal,
    bank: Bank,
    onDismiss: () -> Unit,
    onSave: (Withdrawal) -> Unit,
) {
    var type by remember { mutableStateOf(withdrawal.type) }
    var date by remember { mutableStateOf(withdrawal.date) }
    var hours by remember { mutableStateOf((withdrawal.minutes / 60).toString()) }
    var minutes by remember { mutableStateOf((withdrawal.minutes % 60).toString().padStart(2, '0')) }
    var pickingDate by remember { mutableStateOf(false) }

    val edited = parseLength(hours, minutes)?.let { withdrawal.copy(type = type, date = date, minutes = it) }
    val balanceAfter = edited?.let(bank::balanceAfter)
    val isOverdrawn = balanceAfter != null && balanceAfter < 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(if (withdrawal.id == 0L) R.string.bank_withdraw else R.string.withdrawal_edit),
                style = OvertidText.MonthName,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TypePicker(type, onPicked = { type = it })
                Column {
                    Text(stringResource(R.string.session_date), style = OvertidText.Body, color = Muted)
                    TextButton(onClick = { pickingDate = true }) {
                        Text(formatDateWithYear(date), style = OvertidText.BodyStrong)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NumberField(
                        label = stringResource(R.string.withdrawal_hours),
                        value = hours,
                        maxDigits = 4,
                        onChange = { hours = it },
                        modifier = Modifier.weight(1f),
                    )
                    NumberField(
                        label = stringResource(R.string.withdrawal_minutes),
                        value = minutes,
                        maxDigits = 2,
                        onChange = { minutes = it },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (balanceAfter == null) {
                    Text(stringResource(R.string.withdrawal_invalid_length), style = OvertidText.Body, color = Stop)
                } else {
                    Text(
                        text = stringResource(R.string.withdrawal_balance_after, formatDuration(balanceAfter)),
                        style = OvertidText.Body,
                        color = if (isOverdrawn) Stop else OnBackground,
                    )
                }
                if (isOverdrawn) {
                    Text(
                        text = stringResource(R.string.withdrawal_overdrawn_warning),
                        style = OvertidText.Body,
                        color = Stop,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { edited?.let(onSave) }, enabled = edited != null) {
                if (isOverdrawn) {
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

    if (pickingDate) {
        DateDialog(
            selected = date,
            onPicked = {
                date = it
                pickingDate = false
            },
            onDismiss = { pickingDate = false },
        )
    }
}

@Composable
private fun TypePicker(selected: WithdrawalType, onPicked: (WithdrawalType) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        WithdrawalType.entries.forEachIndexed { index, type ->
            SegmentedButton(
                selected = type == selected,
                onClick = { onPicked(type) },
                shape = SegmentedButtonDefaults.itemShape(index, WithdrawalType.entries.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = AccentContainer,
                    activeContentColor = Accent,
                    inactiveContainerColor = Surface,
                    inactiveContentColor = Muted,
                ),
                // The colours show the choice, and a tick would leave too little room for the text.
                icon = {},
            ) {
                Text(stringResource(type.label), style = OvertidText.TabLabel, maxLines = 1)
            }
        }
    }
}

@Composable
private fun NumberField(
    label: String,
    value: String,
    maxDigits: Int,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    TextField(
        value = value,
        onValueChange = { text -> onChange(text.filter { it in '0'..'9' }.take(maxDigits)) },
        label = { Text(label) },
        singleLine = true,
        textStyle = OvertidText.MonthTotal,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier,
    )
}
