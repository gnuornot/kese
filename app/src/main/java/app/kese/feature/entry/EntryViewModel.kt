package app.kese.feature.entry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.kese.core.data.AccountEntity
import app.kese.core.data.CategoryEntity
import app.kese.core.data.CategoryKind
import app.kese.core.data.KeseRepository
import app.kese.core.data.TransactionType
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class EntryViewModel(private val repository: KeseRepository) : ViewModel() {

    val accounts: StateFlow<List<AccountEntity>> = repository.observeAccounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val expenseCategories: StateFlow<List<CategoryEntity>> = repository.observeCategories(CategoryKind.EXPENSE)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val incomeCategories: StateFlow<List<CategoryEntity>> = repository.observeCategories(CategoryKind.INCOME)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun save(
        type: TransactionType,
        amountMinor: Long,
        accountId: Long,
        toAccountId: Long?,
        categoryId: Long?,
        note: String?,
        occurredAt: Long,
    ) {
        viewModelScope.launch {
            repository.addTransaction(
                type = type,
                amountMinor = amountMinor,
                accountId = accountId,
                toAccountId = toAccountId,
                categoryId = categoryId,
                note = note,
                occurredAt = occurredAt,
            )
        }
    }
}
