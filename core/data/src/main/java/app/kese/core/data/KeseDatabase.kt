package app.kese.core.data

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        AccountEntity::class,
        CategoryEntity::class,
        TransactionEntity::class,
        PendingTransactionEntity::class,
        MerchantRuleEntity::class,
    ],
    version = 2,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
abstract class KeseDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun pendingDao(): PendingDao
    abstract fun merchantRuleDao(): MerchantRuleDao

    companion object {
        fun build(context: Context): KeseDatabase =
            Room.databaseBuilder(context.applicationContext, KeseDatabase::class.java, "kese.db")
                .addCallback(SeedCallback)
                .build()
    }
}

/** İlk kurulumda varsayılan kategoriler ve bir "Nakit" hesabı. */
internal object SeedCallback : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        DefaultData.categories.forEachIndexed { index, c ->
            db.execSQL(
                "INSERT INTO categories (name, kind, emoji, sortOrder) VALUES (?, ?, ?, ?)",
                arrayOf<Any>(c.name, c.kind.name, c.emoji, index),
            )
        }
        db.execSQL(
            "INSERT INTO accounts (name, type, initialBalanceMinor, cardLast4, sortOrder, archived) " +
                "VALUES ('Nakit', 'CASH', 0, NULL, 0, 0)",
        )
    }
}

object DefaultData {
    data class Category(val name: String, val kind: CategoryKind, val emoji: String)

    val categories = listOf(
        Category("Market", CategoryKind.EXPENSE, "🛒"),
        Category("Yemek", CategoryKind.EXPENSE, "🍽️"),
        Category("Ulaşım", CategoryKind.EXPENSE, "🚌"),
        Category("Akaryakıt", CategoryKind.EXPENSE, "⛽"),
        Category("Faturalar", CategoryKind.EXPENSE, "💡"),
        Category("Kira", CategoryKind.EXPENSE, "🏠"),
        Category("Alışveriş", CategoryKind.EXPENSE, "🛍️"),
        Category("Giyim", CategoryKind.EXPENSE, "👕"),
        Category("Sağlık", CategoryKind.EXPENSE, "💊"),
        Category("Eğlence", CategoryKind.EXPENSE, "🎬"),
        Category("Abonelik", CategoryKind.EXPENSE, "🔁"),
        Category("Eğitim", CategoryKind.EXPENSE, "📚"),
        Category("Diğer", CategoryKind.EXPENSE, "📦"),
        Category("Maaş", CategoryKind.INCOME, "💼"),
        Category("Ek gelir", CategoryKind.INCOME, "💰"),
        Category("İade", CategoryKind.INCOME, "↩️"),
        Category("Diğer gelir", CategoryKind.INCOME, "➕"),
    )
}
