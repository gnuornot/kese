package app.kese.core.data

import kotlinx.coroutines.flow.Flow

class KeseRepository(private val db: KeseDatabase) {

    fun observeTransactions(fromMillis: Long, toMillis: Long): Flow<List<TransactionWithDetails>> =
        db.transactionDao().observeBetween(fromMillis, toMillis)

    fun observeAccounts(): Flow<List<AccountEntity>> = db.accountDao().observeActive()

    fun observeAccountsWithBalance(): Flow<List<AccountWithBalance>> = db.accountDao().observeWithBalances()

    fun observeCategories(kind: CategoryKind): Flow<List<CategoryEntity>> = db.categoryDao().observeByKind(kind)

    suspend fun addTransaction(
        type: TransactionType,
        amountMinor: Long,
        accountId: Long,
        occurredAt: Long,
        toAccountId: Long? = null,
        categoryId: Long? = null,
        merchant: String? = null,
        note: String? = null,
        source: TransactionSource = TransactionSource.MANUAL,
    ): Long {
        require(amountMinor > 0) { "Tutar pozitif olmalı" }
        if (type == TransactionType.TRANSFER) {
            require(toAccountId != null && toAccountId != accountId) { "Transfer için farklı bir hedef hesap gerekli" }
        }
        return db.transactionDao().insert(
            TransactionEntity(
                type = type,
                amountMinor = amountMinor,
                accountId = accountId,
                toAccountId = if (type == TransactionType.TRANSFER) toAccountId else null,
                categoryId = if (type == TransactionType.TRANSFER) null else categoryId,
                merchant = merchant?.trim()?.ifEmpty { null },
                note = note?.trim()?.ifEmpty { null },
                occurredAt = occurredAt,
                source = source,
            ),
        )
    }

    suspend fun deleteTransaction(id: Long) = db.transactionDao().delete(id)

    suspend fun addAccount(name: String, type: AccountType, initialBalanceMinor: Long, cardLast4: String? = null): Long {
        require(name.isNotBlank()) { "Hesap adı boş olamaz" }
        return db.accountDao().insert(
            AccountEntity(
                name = name.trim(),
                type = type,
                initialBalanceMinor = initialBalanceMinor,
                cardLast4 = cardLast4?.takeIf { it.length == 4 && it.all(Char::isDigit) },
            ),
        )
    }
}
