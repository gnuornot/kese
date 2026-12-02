package app.kese.capture

import android.content.Context
import app.kese.core.data.KeseRepository
import app.kese.core.data.PendingTransactionEntity
import app.kese.parser.BankNotification
import app.kese.parser.NotificationParser
import app.kese.parser.ParseResult

/** Bildirim → ayrıştır → tekrar kontrolü → Onay Kutusu → Kese bildirimi. */
class CaptureProcessor(
    private val context: Context,
    private val repository: KeseRepository,
    private val parser: NotificationParser,
) {
    suspend fun handle(packageName: String, title: String?, text: String, postedAt: Long): PendingTransactionEntity? {
        val notification = BankNotification(packageName, title, text, postedAt)
        val parsed = (parser.parse(notification) as? ParseResult.Parsed)?.transaction ?: return null

        val pending = PendingMapper.toPending(notification, parsed)
        val saved = repository.addPendingIfNew(
            pending = pending,
            merchantKey = PendingMapper.merchantKey(pending.merchant),
            fallbackCategoryName = PendingMapper.fallbackCategory(parsed.type),
        ) ?: return null

        CaptureNotifier.notifyCaptured(context, saved)
        return saved
    }
}
