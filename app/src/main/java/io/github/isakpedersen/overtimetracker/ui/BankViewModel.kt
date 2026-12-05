package io.github.isakpedersen.overtimetracker.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.isakpedersen.overtimetracker.OvertidApplication
import io.github.isakpedersen.overtimetracker.data.Bank
import io.github.isakpedersen.overtimetracker.data.OvertidDao
import io.github.isakpedersen.overtimetracker.data.Withdrawal
import io.github.isakpedersen.overtimetracker.data.buildBank
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BankViewModel(private val dao: OvertidDao) : ViewModel() {
    /** Null until the first database read, so the balance doesn't flash as zero. */
    val uiState: StateFlow<Bank?> =
        combine(dao.observeAllSessions(), dao.observeWithdrawals(), ::buildBank)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun addWithdrawal(withdrawal: Withdrawal) {
        viewModelScope.launch { dao.insertWithdrawal(withdrawal) }
    }

    fun updateWithdrawal(withdrawal: Withdrawal) {
        viewModelScope.launch { dao.updateWithdrawal(withdrawal) }
    }

    fun deleteWithdrawal(withdrawal: Withdrawal) {
        viewModelScope.launch { dao.deleteWithdrawal(withdrawal) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as OvertidApplication
                BankViewModel(app.database.dao())
            }
        }
    }
}
