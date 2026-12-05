package io.github.isakpedersen.overtimetracker.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.isakpedersen.overtimetracker.R
import io.github.isakpedersen.overtimetracker.data.Bank
import io.github.isakpedersen.overtimetracker.data.Withdrawal
import io.github.isakpedersen.overtimetracker.data.WithdrawalType
import io.github.isakpedersen.overtimetracker.ui.theme.Accent
import io.github.isakpedersen.overtimetracker.ui.theme.DividerColor
import io.github.isakpedersen.overtimetracker.ui.theme.Muted
import io.github.isakpedersen.overtimetracker.ui.theme.OnBackground
import io.github.isakpedersen.overtimetracker.ui.theme.OvertidText
import io.github.isakpedersen.overtimetracker.ui.theme.Stop
import java.time.LocalDate

private val ScreenPadding = 28.dp

/** A normal Norwegian working day, 7.5 hours. */
private const val WORKDAY_MINUTES = 450L

@Composable
fun BankScreen(viewModel: BankViewModel = viewModel(factory = BankViewModel.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val bank = state ?: return
    // A withdrawal that hasn't been saved yet has id 0.
    var editing by remember { mutableStateOf<Withdrawal?>(null) }
    var deleting by remember { mutableStateOf<Withdrawal?>(null) }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            BankHeader(
                bank = bank,
                onWithdraw = {
                    editing = Withdrawal(
                        date = LocalDate.now(),
                        minutes = WORKDAY_MINUTES,
                        type = WithdrawalType.TimeOff,
                    )
                },
            )
        }
        if (bank.withdrawals.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.bank_empty),
                    style = OvertidText.Body,
                    color = Muted,
                    modifier = Modifier.padding(horizontal = ScreenPadding, vertical = 8.dp),
                )
            }
        }
        items(bank.withdrawals, key = { it.id }) { withdrawal ->
            WithdrawalRow(
                withdrawal = withdrawal,
                onEdit = { editing = withdrawal },
                onDelete = { deleting = withdrawal },
            )
        }
    }

    editing?.let { withdrawal ->
        WithdrawalDialog(
            withdrawal = withdrawal,
            bank = bank,
            onDismiss = { editing = null },
            onSave = {
                if (it.id == 0L) viewModel.addWithdrawal(it) else viewModel.updateWithdrawal(it)
                editing = null
            },
        )
    }
    deleting?.let { withdrawal ->
        DeleteWithdrawalDialog(
            withdrawal = withdrawal,
            onDismiss = { deleting = null },
            onConfirm = {
                viewModel.deleteWithdrawal(withdrawal)
                deleting = null
            },
        )
    }
}

@Composable
private fun BankHeader(bank: Bank, onWithdraw: () -> Unit) {
    Column(
        Modifier.padding(
            start = ScreenPadding,
            end = ScreenPadding,
            top = headerTopPadding(56.dp),
            bottom = 8.dp,
        ),
    ) {
        Text(stringResource(R.string.bank_overline), style = OvertidText.Overline, color = Muted)
        Text(
            text = formatDuration(bank.balanceMinutes),
            style = OvertidText.Balance,
            color = if (bank.balanceMinutes < 0) Stop else Accent,
        )
        Text(
            text = stringResource(
                R.string.bank_summary,
                formatDuration(bank.earnedMinutes),
                formatDuration(bank.withdrawnMinutes),
            ),
            style = OvertidText.Body,
            color = Muted,
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onWithdraw, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text(stringResource(R.string.bank_withdraw), style = OvertidText.BodyStrong)
        }
        Spacer(Modifier.height(32.dp))
        Text(stringResource(R.string.bank_withdrawals), style = OvertidText.ColumnTitle, color = Muted)
    }
}

@Composable
private fun WithdrawalRow(withdrawal: Withdrawal, onEdit: () -> Unit, onDelete: () -> Unit) {
    Column(Modifier.padding(start = ScreenPadding, end = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(withdrawal.type.label), style = OvertidText.Body, color = OnBackground)
                Text(formatDateWithYear(withdrawal.date), style = OvertidText.Year, color = Muted)
            }
            Text(formatDuration(withdrawal.minutes), style = OvertidText.Numeric, color = OnBackground)
            IconButton(onClick = onEdit) {
                Icon(
                    painter = painterResource(R.drawable.ic_edit),
                    contentDescription = stringResource(R.string.withdrawal_edit),
                    tint = OnBackground,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    painter = painterResource(R.drawable.ic_delete),
                    contentDescription = stringResource(R.string.withdrawal_delete),
                    tint = Stop,
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = DividerColor)
    }
}

@Composable
private fun DeleteWithdrawalDialog(withdrawal: Withdrawal, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.withdrawal_delete_title), style = OvertidText.MonthName) },
        text = {
            Text(
                text = stringResource(R.string.withdrawal_delete_message, formatDuration(withdrawal.minutes)),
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
