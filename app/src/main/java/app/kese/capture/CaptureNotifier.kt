package app.kese.capture

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.os.Build
import app.kese.MainActivity
import app.kese.R
import app.kese.core.data.PendingTransactionEntity
import app.kese.core.data.TransactionType
import app.kese.core.designsystem.MoneyFormat

object CaptureNotifier {
    private const val CHANNEL_ID = "captured"
    const val EXTRA_PENDING_ID = "pending_id"

    fun createChannel(context: Context) {
        val channel = NotificationChannel(CHANNEL_ID, "Yakalanan işlemler", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "Banka bildiriminden yakalanıp Onay Kutusu'na eklenen işlemler"
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun notifyCaptured(context: Context, p: PendingTransactionEntity) {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val name = PendingMapper.displayName(p.merchant) ?: p.bankName ?: "İşlem"
        val amount = if (p.currency == "TRY") {
            MoneyFormat.format(p.amountMinor, signed = true, isIncome = p.type == TransactionType.INCOME)
        } else {
            MoneyFormat.format(p.amountMinor).replace("₺", p.currency)
        }
        val ready = p.suggestedAccountId != null && p.currency == "TRY"

        val open = PendingIntent.getActivity(
            context,
            p.id.toInt(),
            Intent(context, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_OPEN_INBOX, true)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val builder = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_kese)
            .setColor(0xFF245C49.toInt())
            .setContentTitle("$name · $amount")
            .setContentText(if (ready) "Onay Kutusu'na eklendi" else "Onay Kutusu'nda hesap seçmeni bekliyor")
            .setContentIntent(open)
            .setAutoCancel(true)

        if (ready) {
            val approve = PendingIntent.getBroadcast(
                context,
                p.id.toInt(),
                Intent(context, ApproveReceiver::class.java).putExtra(EXTRA_PENDING_ID, p.id),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            builder.addAction(Notification.Action.Builder(null as Icon?, "Onayla", approve).build())
        }

        context.getSystemService(NotificationManager::class.java).notify(notificationId(p.id), builder.build())
    }

    fun cancel(context: Context, pendingId: Long) {
        context.getSystemService(NotificationManager::class.java).cancel(notificationId(pendingId))
    }

    private fun notificationId(pendingId: Long) = 10_000 + (pendingId % 1_000_000).toInt()
}
