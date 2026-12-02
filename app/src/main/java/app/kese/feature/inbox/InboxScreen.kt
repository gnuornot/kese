@file:OptIn(ExperimentalMaterial3Api::class)

package app.kese.feature.inbox

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kese.BuildConfig
import app.kese.KeseApplication
import app.kese.capture.NotificationAccess
import app.kese.capture.PendingMapper
import app.kese.core.data.PendingWithDetails
import app.kese.core.data.TransactionType
import app.kese.core.designsystem.AmountTextStyle
import app.kese.core.designsystem.Kese
import app.kese.core.designsystem.MoneyFormat
import app.kese.ui.Formatters
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun InboxScreen(viewModel: InboxViewModel, snackbar: SnackbarHostState, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val items by viewModel.pending.collectAsStateWithLifecycle()
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val expenseCategories by viewModel.expenseCategories.collectAsStateWithLifecycle()
    val incomeCategories by viewModel.incomeCategories.collectAsStateWithLifecycle()

    var granted by remember { mutableStateOf(NotificationAccess.isGranted(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { granted = NotificationAccess.isGranted(context) }

    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        NotificationAccess.openSettings(context)
    }
    val enableCapture = {
        val needsPostPermission = Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsPostPermission) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS) else NotificationAccess.openSettings(context)
    }

    var editing by remember { mutableStateOf<PendingWithDetails?>(null) }

    fun approveWithUndo(item: PendingWithDetails, approve: () -> Unit) {
        approve()
        scope.launch {
            val name = PendingMapper.displayName(item.pending.merchant) ?: "İşlem"
            val r = snackbar.showSnackbar("$name onaylandı", actionLabel = "Geri al", duration = SnackbarDuration.Short)
            if (r == SnackbarResult.ActionPerformed) viewModel.undoApprove(item.pending.id)
        }
    }

    fun ignoreWithUndo(item: PendingWithDetails) {
        viewModel.ignore(item.pending.id)
        scope.launch {
            val r = snackbar.showSnackbar("Yok sayıldı", actionLabel = "Geri al", duration = SnackbarDuration.Short)
            if (r == SnackbarResult.ActionPerformed) viewModel.restore(item.pending.id)
        }
    }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Onay Kutusu", style = MaterialTheme.typography.headlineSmall)
                Text("Bankalardan otomatik yakalandı", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (items.count { it.isReady } > 1) {
                FilledTonalButton(onClick = viewModel::approveAllReady) { Text("Tümünü onayla") }
            }
        }

        if (!granted) DisclosureCard(onAccept = enableCapture)

        if (BuildConfig.DEBUG) {
            OutlinedButton(
                onClick = {
                    val app = context.applicationContext as KeseApplication
                    scope.launch { app.capture.handle("com.android.shell", "Test", DebugSamples.next(), System.currentTimeMillis()) }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Test bildirimi ekle (yalnızca test sürümü)") }
        }

        if (granted && items.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Onay bekleyen işlem yok", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Bir sonraki banka harcaman burada görünecek.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        items.forEach { item ->
            key(item.pending.id) {
                SwipeablePendingCard(
                    item = item,
                    onApprove = {
                        if (item.isReady) approveWithUndo(item) { viewModel.approveSuggested(item) } else editing = item
                    },
                    onEdit = { editing = item },
                    onIgnore = { ignoreWithUndo(item) },
                )
            }
        }

        if (items.isNotEmpty()) {
            Text(
                "→ sağa kaydır: onayla · ← sola kaydır: yok say",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(24.dp))
    }

    editing?.let { item ->
        PendingEditSheet(
            item = item,
            accounts = accounts,
            categories = if (item.pending.type == TransactionType.INCOME) incomeCategories else expenseCategories,
            onDismiss = { editing = null },
            onSave = { accountId, categoryId, amountMinor, rememberCategory, rememberCard ->
                editing = null
                approveWithUndo(item) {
                    viewModel.approve(item, accountId, categoryId, amountMinor, rememberCategory, rememberCard)
                }
            },
        )
    }
}

@Composable
private fun SwipeablePendingCard(
    item: PendingWithDetails,
    onApprove: () -> Unit,
    onEdit: () -> Unit,
    onIgnore: () -> Unit,
) {
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> { onApprove(); item.isReady }
                SwipeToDismissBoxValue.EndToStart -> { onIgnore(); true }
                SwipeToDismissBoxValue.Settled -> false
            }
        },
    )
    SwipeToDismissBox(
        state = state,
        backgroundContent = {
            val toApprove = state.dismissDirection == SwipeToDismissBoxValue.StartToEnd
            val bg = if (toApprove) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
            Box(
                Modifier.fillMaxSize().clip(MaterialTheme.shapes.medium).background(bg).padding(horizontal = 20.dp),
                contentAlignment = if (toApprove) Alignment.CenterStart else Alignment.CenterEnd,
            ) {
                Text(if (toApprove) "Onayla" else "Yok say", fontWeight = FontWeight.SemiBold)
            }
        },
    ) {
        PendingCard(item, onApprove, onEdit, onIgnore)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PendingCard(item: PendingWithDetails, onApprove: () -> Unit, onEdit: () -> Unit, onIgnore: () -> Unit) {
    val p = item.pending
    val name = PendingMapper.displayName(p.merchant)
    val zone = ZoneId.systemDefault()
    val postedDate = Instant.ofEpochMilli(p.postedAt).atZone(zone).toLocalDate()
    val whenText = if (postedDate == LocalDate.now()) Formatters.time(p.postedAt) else "${Formatters.relativeDay(postedDate)} ${Formatters.time(p.postedAt)}"
    val amountText = if (p.currency == "TRY") {
        MoneyFormat.format(p.amountMinor, signed = true, isIncome = p.type == TransactionType.INCOME)
    } else {
        MoneyFormat.format(p.amountMinor).replace("₺", p.currency)
    }

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(item.categoryEmoji ?: name?.take(2) ?: "?", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        name ?: "İşyeri bilinmiyor",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "${p.bankName ?: "Banka"} bildirimi · $whenText",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    amountText,
                    style = AmountTextStyle,
                    color = if (p.type == TransactionType.INCOME) Kese.colors.income else MaterialTheme.colorScheme.onSurface,
                )
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                when {
                    item.accountName != null -> Chip(item.accountName + (p.cardLast4?.let { " ••$it" } ?: ""))
                    p.cardLast4 != null -> Chip("••${p.cardLast4} tanınmadı", ChipKind.Need)
                    else -> Chip("Hesap seçilmedi", ChipKind.Need)
                }
                if (item.categoryName != null) Chip("${item.categoryName} önerildi", ChipKind.Suggested) else Chip("Kategori yok")
                p.installments?.let { Chip("$it taksit") }
                if (p.currency != "TRY") Chip("${p.currency}: TL tutarını gir", ChipKind.Need)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onIgnore) { Text("Yok say", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                Spacer(Modifier.weight(1f))
                if (item.isReady) {
                    FilledTonalButton(onClick = onEdit) { Text("Düzenle") }
                    Button(onClick = onApprove) { Text("Onayla") }
                } else {
                    Button(onClick = onEdit) { Text(if (p.currency != "TRY") "Düzenle" else "Hesap seç") }
                }
            }
        }
    }
}

private enum class ChipKind { Plain, Suggested, Need }

@Composable
private fun Chip(text: String, kind: ChipKind = ChipKind.Plain) {
    val (bg, fg) = when (kind) {
        ChipKind.Plain -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
        ChipKind.Suggested -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
        ChipKind.Need -> Kese.colors.pendingContainer to Kese.colors.pending
    }
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (kind == ChipKind.Plain) FontWeight.Normal else FontWeight.SemiBold,
        color = fg,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
private fun DisclosureCard(onAccept: () -> Unit) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Banka harcamalarını otomatik yakalayalım", style = MaterialTheme.typography.titleMedium)
            Text(
                "Bunun için Android'in Bildirim erişimi iznine ihtiyacımız var. Bu izin teknik olarak tüm bildirimleri " +
                    "görmeye olanak verir; Kese yalnızca banka ve SMS uygulamalarının bildirimlerini işler.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            listOf(
                "Tutar, işyeri, saat ve kartın son 4 hanesi okunur, Onay Kutusu'na taslak düşer.",
                "Her şey telefonunda işlenir. Sunucumuz yok, bildirim içeriği cihaz dışına gönderilmez.",
                "Şifre/OTP, kampanya ve diğer uygulamaların bildirimleri kaydedilmez.",
                "İzni istediğin an Android ayarlarından kapatabilirsin.",
            ).forEach { line ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Text(line, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Button(onClick = onAccept, modifier = Modifier.fillMaxWidth()) { Text("Kabul et ve ayarları aç") }
            Text(
                "Ayar gri ve tıklanamıyorsa: Ayarlar → Uygulamalar → Kese → ⋮ → Kısıtlı ayarlara izin ver.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Test sürümündeki "Test bildirimi ekle" düğmesi için örnekler. */
private object DebugSamples {
    private val samples = listOf(
        "1234 ile biten kartınızla MIGROS TIC.A.S. 1234 ISTANBUL'dan 245,50 TL harcama yapılmıştır.",
        "1234 ile biten kartınızla TRENDYOL 899,90 TL tutarında 3 taksitli harcama yaptınız.",
        "5520 ile biten kartınızdan IYZICO/KITAPYURDU üzerinden 184,00 TL işlem yapıldı.",
        "Hesabınıza AD SOYAD tarafından 1.250,00 TL FAST ile gönderildi.",
        "1234 ile biten kartınıza LC WAIKIKI'den 450,00 TL iade yapılmıştır.",
        "7890 ile biten kartınızla NETFLIX.COM'da 9,99 USD harcama yapılmıştır.",
    )
    private var index = 0
    fun next(): String = samples[index++ % samples.size]
}

