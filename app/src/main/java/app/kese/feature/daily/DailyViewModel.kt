package app.kese.feature.daily

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.kese.core.data.KeseRepository
import app.kese.core.data.TransactionType
import app.kese.core.data.TransactionWithDetails
import app.kese.ui.Formatters
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class DailyUiState(
    val date: LocalDate,
    val transactions: List<TransactionWithDetails> = emptyList(),
    val incomeMinor: Long = 0,
    val expenseMinor: Long = 0,
    val loading: Boolean = true,
)

class DailyViewModel(private val repository: KeseRepository) : ViewModel() {

    private val _date = MutableStateFlow(LocalDate.now())
    val date: StateFlow<LocalDate> = _date.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<DailyUiState> = _date
        .flatMapLatest { date ->
            val (from, to) = Formatters.dayBounds(date)
            repository.observeTransactions(from, to).map { list -> summarize(date, list) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DailyUiState(LocalDate.now()))

    fun previousDay() = _date.update { it.minusDays(1) }
    fun nextDay() = _date.update { it.plusDays(1) }
    fun goToToday() = _date.update { LocalDate.now() }

    fun delete(id: Long) {
        viewModelScope.launch { repository.deleteTransaction(id) }
    }

    companion object {
        /** Transferler gelir/gider toplamına girmez. */
        fun summarize(date: LocalDate, list: List<TransactionWithDetails>) = DailyUiState(
            date = date,
            transactions = list,
            incomeMinor = list.filter { it.tx.type == TransactionType.INCOME }.sumOf { it.tx.amountMinor },
            expenseMinor = list.filter { it.tx.type == TransactionType.EXPENSE }.sumOf { it.tx.amountMinor },
            loading = false,
        )
    }
}
