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
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

enum class DailyMode(val label: String) { DAY("Gün"), CALENDAR("Takvim"), MONTH("Ay") }

data class DailyUiState(
    val date: LocalDate,
    val transactions: List<TransactionWithDetails> = emptyList(),
    val incomeMinor: Long = 0,
    val expenseMinor: Long = 0,
    val loading: Boolean = true,
)

data class DaySummary(val incomeMinor: Long = 0, val expenseMinor: Long = 0)

data class MonthUiState(
    val month: YearMonth,
    /** Yalnızca işlem olan günler. */
    val days: Map<LocalDate, DaySummary> = emptyMap(),
    /** Yeniden eskiye, gün gün gruplanmış işlemler. */
    val groups: List<Pair<LocalDate, List<TransactionWithDetails>>> = emptyList(),
    val incomeMinor: Long = 0,
    val expenseMinor: Long = 0,
    val loading: Boolean = true,
)

class DailyViewModel(private val repository: KeseRepository) : ViewModel() {

    private val _date = MutableStateFlow(LocalDate.now())
    val date: StateFlow<LocalDate> = _date.asStateFlow()

    private val _month = MutableStateFlow(YearMonth.now())

    private val _mode = MutableStateFlow(DailyMode.DAY)
    val mode: StateFlow<DailyMode> = _mode.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<DailyUiState> = _date
        .flatMapLatest { date ->
            val (from, to) = Formatters.dayBounds(date)
            repository.observeTransactions(from, to).map { list -> summarize(date, list) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DailyUiState(LocalDate.now()))

    @OptIn(ExperimentalCoroutinesApi::class)
    val monthState: StateFlow<MonthUiState> = _month
        .flatMapLatest { month ->
            val zone = ZoneId.systemDefault()
            val from = month.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
            val to = month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
            repository.observeTransactions(from, to).map { list -> summarizeMonth(month, list, zone) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MonthUiState(YearMonth.now()))

    fun setMode(mode: DailyMode) {
        if (mode != DailyMode.DAY) _month.value = YearMonth.from(_date.value)
        _mode.value = mode
    }

    fun previous() = when (_mode.value) {
        DailyMode.DAY -> _date.update { it.minusDays(1) }
        else -> _month.update { it.minusMonths(1) }
    }

    fun next() = when (_mode.value) {
        DailyMode.DAY -> _date.update { it.plusDays(1) }
        else -> _month.update { it.plusMonths(1) }
    }

    fun goToToday() {
        _date.value = LocalDate.now()
        _month.value = YearMonth.now()
    }

    /** Takvimde bir güne dokununca o günün listesine geçer. */
    fun openDay(date: LocalDate) {
        _date.value = date
        _mode.value = DailyMode.DAY
    }

    fun delete(id: Long) {
        viewModelScope.launch { repository.deleteTransaction(id) }
    }

    companion object {
        /** Transferler gelir/gider toplamına girmez. */
        fun summarize(date: LocalDate, list: List<TransactionWithDetails>) = DailyUiState(
            date = date,
            transactions = list,
            incomeMinor = list.sumOfType(TransactionType.INCOME),
            expenseMinor = list.sumOfType(TransactionType.EXPENSE),
            loading = false,
        )

        fun summarizeMonth(month: YearMonth, list: List<TransactionWithDetails>, zone: ZoneId): MonthUiState {
            val byDay = list.groupBy { Instant.ofEpochMilli(it.tx.occurredAt).atZone(zone).toLocalDate() }
            return MonthUiState(
                month = month,
                days = byDay.mapValues { (_, txs) ->
                    DaySummary(txs.sumOfType(TransactionType.INCOME), txs.sumOfType(TransactionType.EXPENSE))
                },
                groups = byDay.entries.sortedByDescending { it.key }.map { it.key to it.value },
                incomeMinor = list.sumOfType(TransactionType.INCOME),
                expenseMinor = list.sumOfType(TransactionType.EXPENSE),
                loading = false,
            )
        }

        private fun List<TransactionWithDetails>.sumOfType(type: TransactionType) =
            filter { it.tx.type == type }.sumOf { it.tx.amountMinor }
    }
}
