package app.kese.feature.inbox

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.kese.capture.PendingMapper
import app.kese.core.data.AccountEntity
import app.kese.core.data.CategoryEntity
import app.kese.core.data.CategoryKind
import app.kese.core.data.KeseRepository
import app.kese.core.data.PendingWithDetails
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class InboxViewModel(private val repository: KeseRepository) : ViewModel() {

    val pending: StateFlow<List<PendingWithDetails>> = repository.observePending()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val pendingCount: StateFlow<Int> = repository.observePendingCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val accounts: StateFlow<List<AccountEntity>> = repository.observeAccounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val expenseCategories: StateFlow<List<CategoryEntity>> = repository.observeCategories(CategoryKind.EXPENSE)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val incomeCategories: StateFlow<List<CategoryEntity>> = repository.observeCategories(CategoryKind.INCOME)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Önerilenlerle tek dokunuş onay. */
    fun approveSuggested(item: PendingWithDetails) {
        val p = item.pending
        val accountId = p.suggestedAccountId ?: return
        approve(item, accountId, p.suggestedCategoryId, p.amountMinor, rememberCategory = false, rememberCard = false)
    }

    fun approve(
        item: PendingWithDetails,
        accountId: Long,
        categoryId: Long?,
        amountMinor: Long,
        rememberCategory: Boolean,
        rememberCard: Boolean,
    ) {
        val p = item.pending
        viewModelScope.launch {
            runCatching {
                repository.approvePending(
                    pendingId = p.id,
                    accountId = accountId,
                    categoryId = categoryId,
                    amountMinor = amountMinor,
                    merchantDisplay = PendingMapper.displayName(p.merchant),
                    rememberMerchantKey = if (rememberCategory) PendingMapper.merchantKey(p.merchant) else null,
                    rememberCard = rememberCard,
                )
            }
        }
    }

    fun approveAllReady() {
        pending.value.filter { it.isReady }.forEach(::approveSuggested)
    }

    fun undoApprove(pendingId: Long) {
        viewModelScope.launch { repository.undoApprove(pendingId) }
    }

    fun ignore(pendingId: Long) {
        viewModelScope.launch { repository.ignorePending(pendingId) }
    }

    fun restore(pendingId: Long) {
        viewModelScope.launch { repository.restorePending(pendingId) }
    }
}
