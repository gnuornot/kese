package app.kese.core.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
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
}

@Dao
interface CategoryDao {

    @Query("SELECT * FROM categories WHERE kind = :kind ORDER BY sortOrder, id")
    fun observeByKind(kind: CategoryKind): Flow<List<CategoryEntity>>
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
