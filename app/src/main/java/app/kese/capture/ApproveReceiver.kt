package app.kese.capture

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.kese.KeseApplication
import app.kese.core.data.PendingStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Kese bildirimindeki "Onayla" düğmesi: önerilen hesap ve kategoriyle onaylar. */
class ApproveReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(CaptureNotifier.EXTRA_PENDING_ID, -1L)
        if (id < 0) return
        val repository = (context.applicationContext as KeseApplication).repository
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val p = repository.getPending(id)
                val accountId = p?.suggestedAccountId
                if (p != null && p.status == PendingStatus.PENDING && accountId != null && p.currency == "TRY") {
                    repository.approvePending(
                        pendingId = id,
                        accountId = accountId,
                        categoryId = p.suggestedCategoryId,
                        amountMinor = p.amountMinor,
                        merchantDisplay = PendingMapper.displayName(p.merchant),
                        rememberMerchantKey = null,
                        rememberCard = false,
                    )
                }
                CaptureNotifier.cancel(context, id)
            } finally {
                result.finish()
            }
        }
    }
}
