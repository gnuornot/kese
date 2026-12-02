package app.kese.core.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {

    @Query("SELECT * FROM accounts WHERE archived = 0 ORDER BY sortOrder, id")
    fun observeActive(): Flow<List<AccountEntity>>

    /**
     * Bakiye = açılış bakiyesi + gelirler − giderler − giden transferler + gelen transferler.
     * Onay bekleyen (bildirimden gelen, onaylanmamış) işlemler bu tabloda değildir, toplama girmez.
     */
    @Query(
        """
        SELECT a.*,
            a.initialBalanceMinor
            + COALESCE((
                SELECT SUM(CASE WHEN t.type = 'INCOME' THEN t.amountMinor ELSE -t.amountMinor END)
                FROM transactions t WHERE t.accountId = a.id
            ), 0)
            + COALESCE((
                SELECT SUM(t.amountMinor)
                FROM transactions t WHERE t.toAccountId = a.id AND t.type = 'TRANSFER'
            ), 0) AS balanceMinor
        FROM accounts a
        WHERE a.archived = 0
        ORDER BY a.sortOrder, a.id
        """,
    )
    fun observeWithBalances(): Flow<List<AccountWithBalance>>

    @Insert
    suspend fun insert(account: AccountEntity): Long

    @Query("SELECT * FROM accounts WHERE cardLast4 = :last4 AND archived = 0 ORDER BY id LIMIT 1")
    suspend fun findByCard(last4: String): AccountEntity?

    @Query("UPDATE accounts SET cardLast4 = NULL WHERE cardLast4 = :last4")
    suspend fun clearCard(last4: String)

    @Query("UPDATE accounts SET cardLast4 = :last4 WHERE id = :id")
    suspend fun setCard(id: Long, last4: String)
}

@Dao
interface CategoryDao {

    @Query("SELECT * FROM categories WHERE kind = :kind ORDER BY sortOrder, id")
    fun observeByKind(kind: CategoryKind): Flow<List<CategoryEntity>>

    @Query("SELECT id FROM categories WHERE name = :name AND kind = :kind LIMIT 1")
    suspend fun findIdByName(name: String, kind: CategoryKind): Long?
}

@Dao
interface TransactionDao {

    @Query(
        """
        SELECT t.*,
            c.name AS categoryName,
            c.emoji AS categoryEmoji,
            a.name AS accountName,
            ta.name AS toAccountName
        FROM transactions t
        JOIN accounts a ON a.id = t.accountId
        LEFT JOIN accounts ta ON ta.id = t.toAccountId
        LEFT JOIN categories c ON c.id = t.categoryId
        WHERE t.occurredAt >= :fromMillis AND t.occurredAt < :toMillis
        ORDER BY t.occurredAt DESC, t.id DESC
        """,
    )
    fun observeBetween(fromMillis: Long, toMillis: Long): Flow<List<TransactionWithDetails>>

    @Insert
    suspend fun insert(tx: TransactionEntity): Long

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface PendingDao {

    @Query(
        """
        SELECT p.*,
            a.name AS accountName,
            c.name AS categoryName,
            c.emoji AS categoryEmoji
        FROM pending_transactions p
        LEFT JOIN accounts a ON a.id = p.suggestedAccountId AND a.archived = 0
        LEFT JOIN categories c ON c.id = p.suggestedCategoryId
        WHERE p.status = 'PENDING'
        ORDER BY p.postedAt DESC, p.id DESC
        """,
    )
    fun observePending(): Flow<List<PendingWithDetails>>

    @Query("SELECT COUNT(*) FROM pending_transactions WHERE status = 'PENDING'")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT * FROM pending_transactions WHERE id = :id")
    suspend fun get(id: Long): PendingTransactionEntity?

    /** Tekrar engeli: aynı tutar, zaman penceresi içinde, kart bilinmiyorsa ya da aynıysa. */
    @Query(
        """
        SELECT COUNT(*) FROM pending_transactions
        WHERE amountMinor = :amountMinor
          AND postedAt BETWEEN :fromMillis AND :toMillis
          AND (cardLast4 IS NULL OR :cardLast4 IS NULL OR cardLast4 = :cardLast4)
        """,
    )
    suspend fun countSimilar(amountMinor: Long, cardLast4: String?, fromMillis: Long, toMillis: Long): Int

    @Insert
    suspend fun insert(pending: PendingTransactionEntity): Long

    @Query("UPDATE pending_transactions SET status = :status, approvedTransactionId = :transactionId WHERE id = :id")
    suspend fun setStatus(id: Long, status: PendingStatus, transactionId: Long?)
}

@Dao
interface MerchantRuleDao {

    @Query("SELECT categoryId FROM merchant_rules WHERE merchantKey = :key")
    suspend fun findCategoryId(key: String): Long?

    @Upsert
    suspend fun upsert(rule: MerchantRuleEntity)
}
