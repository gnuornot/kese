package app.kese.core.data

import androidx.room.withTransaction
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

    // ---- v2: Onay Kutusu ----

    fun observePending(): Flow<List<PendingWithDetails>> = db.pendingDao().observePending()

    fun observePendingCount(): Flow<Int> = db.pendingDao().observePendingCount()

    suspend fun getPending(id: Long): PendingTransactionEntity? = db.pendingDao().get(id)

    /**
     * Yakalanan işlemi Onay Kutusu'na ekler. Tekrarsa null döner.
     * Kart son 4 hanesinden hesap, işyeri kuralından (yoksa [fallbackCategoryName]) kategori önerir.
     */
    suspend fun addPendingIfNew(
        pending: PendingTransactionEntity,
        merchantKey: String?,
        fallbackCategoryName: String?,
        dedupeWindowMillis: Long = 3 * 60_000L,
    ): PendingTransactionEntity? = db.withTransaction {
        val similar = db.pendingDao().countSimilar(
            pending.amountMinor,
            pending.cardLast4,
            pending.postedAt - dedupeWindowMillis,
            pending.postedAt + dedupeWindowMillis,
        )
        if (similar > 0) return@withTransaction null

        val kind = if (pending.type == TransactionType.INCOME) CategoryKind.INCOME else CategoryKind.EXPENSE
        val accountId = pending.cardLast4?.let { db.accountDao().findByCard(it)?.id }
        val categoryId = merchantKey?.let { db.merchantRuleDao().findCategoryId(it) }
            ?: fallbackCategoryName?.let { db.categoryDao().findIdByName(it, kind) }

        val toInsert = pending.copy(suggestedAccountId = accountId, suggestedCategoryId = categoryId)
        toInsert.copy(id = db.pendingDao().insert(toInsert))
    }

    /**
     * Onaylar: gerçek işlemi oluşturur, isteğe bağlı olarak işyeri→kategori kuralını ve kart→hesap eşlemesini kaydeder.
     * @return oluşturulan işlemin id'si
     */
    suspend fun approvePending(
        pendingId: Long,
        accountId: Long,
        categoryId: Long?,
        amountMinor: Long,
        merchantDisplay: String?,
        rememberMerchantKey: String?,
        rememberCard: Boolean,
    ): Long = db.withTransaction {
        val p = requireNotNull(db.pendingDao().get(pendingId)) { "Bekleyen işlem bulunamadı" }
        check(p.status == PendingStatus.PENDING) { "İşlem zaten sonuçlanmış" }
        val txId = addTransaction(
            type = p.type,
            amountMinor = amountMinor,
            accountId = accountId,
            occurredAt = p.postedAt,
            categoryId = categoryId,
            merchant = merchantDisplay,
            note = p.installments?.let { "$it taksit" },
            source = TransactionSource.NOTIFICATION,
        )
        db.pendingDao().setStatus(pendingId, PendingStatus.APPROVED, txId)
        if (rememberMerchantKey != null && categoryId != null) {
            db.merchantRuleDao().upsert(MerchantRuleEntity(rememberMerchantKey, categoryId))
        }
        val card = p.cardLast4
        if (rememberCard && card != null) {
            db.accountDao().clearCard(card)
            db.accountDao().setCard(accountId, card)
        }
        txId
    }

    suspend fun undoApprove(pendingId: Long) = db.withTransaction {
        val p = db.pendingDao().get(pendingId) ?: return@withTransaction
        p.approvedTransactionId?.let { db.transactionDao().delete(it) }
        db.pendingDao().setStatus(pendingId, PendingStatus.PENDING, null)
    }

    suspend fun ignorePending(pendingId: Long) = db.pendingDao().setStatus(pendingId, PendingStatus.IGNORED, null)

    suspend fun restorePending(pendingId: Long) = db.pendingDao().setStatus(pendingId, PendingStatus.PENDING, null)
}
