package app.kese.core.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class AccountType { CASH, BANK, CREDIT_CARD }

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: AccountType,
    /** Kuruş. Kredi kartında mevcut borç negatif girilir. */
    val initialBalanceMinor: Long = 0,
    /** Bildirimden gelen işlemi bu hesaba eşlemek için (v0.2). */
    val cardLast4: String? = null,
    val sortOrder: Int = 0,
    val archived: Boolean = false,
)

enum class CategoryKind { EXPENSE, INCOME }

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val kind: CategoryKind,
    val emoji: String,
    val sortOrder: Int = 0,
)

enum class TransactionType { EXPENSE, INCOME, TRANSFER }

enum class TransactionSource { MANUAL, NOTIFICATION }

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["toAccountId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("accountId"), Index("toAccountId"), Index("categoryId"), Index("occurredAt")],
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: TransactionType,
    /** Her zaman pozitif, kuruş. Yönü [type] belirler. */
    val amountMinor: Long,
    val accountId: Long,
    /** Yalnızca TRANSFER için hedef hesap. */
    val toAccountId: Long? = null,
    val categoryId: Long? = null,
    val merchant: String? = null,
    val note: String? = null,
    /** Epoch milisaniye. */
    val occurredAt: Long,
    val source: TransactionSource = TransactionSource.MANUAL,
    val createdAt: Long = System.currentTimeMillis(),
)

/** Liste ekranları için işlem + kategori/hesap adları. */
data class TransactionWithDetails(
    @Embedded val tx: TransactionEntity,
    val categoryName: String?,
    val categoryEmoji: String?,
    val accountName: String,
    val toAccountName: String?,
)

data class AccountWithBalance(
    @Embedded val account: AccountEntity,
    val balanceMinor: Long,
)

// ---- v2: otomatik yakalama ----

enum class PendingStatus { PENDING, APPROVED, IGNORED }

/** Banka bildiriminden yakalanan, onay bekleyen işlem. Onaylanana kadar bakiye ve toplamlara GİRMEZ. */
@Entity(tableName = "pending_transactions", indices = [Index("status"), Index("postedAt")])
data class PendingTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: TransactionType,
    val amountMinor: Long,
    val currency: String = "TRY",
    /** Ayrıştırıcının çıkardığı ham işyeri adı (ör. "MIGROS"). */
    val merchant: String?,
    val cardLast4: String?,
    val installments: Int? = null,
    val bankName: String?,
    val sourcePackage: String,
    val postedAt: Long,
    val suggestedAccountId: Long? = null,
    val suggestedCategoryId: Long? = null,
    val confidence: String,
    val status: PendingStatus = PendingStatus.PENDING,
    val approvedTransactionId: Long? = null,
)

/** "MIGROS" → Market gibi öğrenilmiş eşleme. */
@Entity(tableName = "merchant_rules")
data class MerchantRuleEntity(
    @PrimaryKey val merchantKey: String,
    val categoryId: Long,
    val updatedAt: Long = System.currentTimeMillis(),
)

data class PendingWithDetails(
    @Embedded val pending: PendingTransactionEntity,
    val accountName: String?,
    val categoryName: String?,
    val categoryEmoji: String?,
) {
    /** Tek dokunuşla onaylanabilir mi? Hesap belli ve tutar TL olmalı. */
    val isReady: Boolean get() = pending.suggestedAccountId != null && accountName != null && pending.currency == "TRY"
}
