@file:OptIn(ExperimentalMaterial3Api::class)

package app.kese.feature.entry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kese.core.data.TransactionType
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

private val TYPES = listOf(
    TransactionType.EXPENSE to "Gider",
    TransactionType.INCOME to "Gelir",
    TransactionType.TRANSFER to "Transfer",
)

/**
 * + İşlem → tutar → Kaydet. Varsayılanlar: Gider, seçili gün, ilk hesap, kategori isteğe bağlı.
 */
@Composable
fun QuickAddSheet(date: LocalDate, viewModel: EntryViewModel, onDismiss: () -> Unit) {
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val expenseCategories by viewModel.expenseCategories.collectAsStateWithLifecycle()
    val incomeCategories by viewModel.incomeCategories.collectAsStateWithLifecycle()

    var type by rememberSaveable { mutableStateOf(TransactionType.EXPENSE) }
    var amount by rememberSaveable { mutableStateOf("") }
    var categoryId by rememberSaveable { mutableStateOf<Long?>(null) }
    var accountId by rememberSaveable { mutableStateOf<Long?>(null) }
    var toAccountId by rememberSaveable { mutableStateOf<Long?>(null) }
    var note by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(accounts) {
        if (accountId == null || accounts.none { it.id == accountId }) accountId = accounts.firstOrNull()?.id
    }

    val categories = if (type == TransactionType.INCOME) incomeCategories else expenseCategories
    val amountMinor = AmountInput.toMinor(amount)
    val canSave = amountMinor > 0 && accountId != null &&
        (type != TransactionType.TRANSFER || (toAccountId != null && toAccountId != accountId))

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                TYPES.forEachIndexed { index, (t, label) ->
                    SegmentedButton(
                        selected = type == t,
                        onClick = {
                            if (type != t) categoryId = null
                            type = t
                        },
                        shape = SegmentedButtonDefaults.itemShape(index, TYPES.size),
                    ) { Text(label) }
                }
            }

            Text(
                "${AmountInput.display(amount)} ₺",
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                color = if (amount.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )

            if (type == TransactionType.TRANSFER) {
                ChipRow("Nereden", accounts.map { it.id to it.name }, accountId) { accountId = it }
                ChipRow("Nereye", accounts.filter { it.id != accountId }.map { it.id to it.name }, toAccountId) { toAccountId = it }
                if (accounts.size < 2) {
                    Text(
                        "Transfer için en az iki hesap gerekli. Hesaplar sekmesinden ekleyebilirsin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            } else {
                ChipRow("Kategori", categories.map { it.id to "${it.emoji} ${it.name}" }, categoryId) {
                    categoryId = if (categoryId == it) null else it
                }
                ChipRow("Hesap", accounts.map { it.id to it.name }, accountId) { accountId = it }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(80) },
                label = { Text("Not (isteğe bağlı)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Keypad(
                onKey = { amount = AmountInput.append(amount, it) },
                onBackspace = { amount = AmountInput.backspace(amount) },
            )

            Button(
                onClick = {
                    val zone = ZoneId.systemDefault()
                    val occurredAt = date.atTime(LocalTime.now()).atZone(zone).toInstant().toEpochMilli()
                    viewModel.save(type, amountMinor, accountId!!, toAccountId, categoryId, note, occurredAt)
                    onDismiss()
                },
                enabled = canSave,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = MaterialTheme.shapes.small,
            ) { Text("Kaydet", fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun ChipRow(label: String, items: List<Pair<Long, String>>, selected: Long?, onSelect: (Long) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(end = 8.dp)) {
            items(items, key = { it.first }) { (id, text) ->
                FilterChip(selected = selected == id, onClick = { onSelect(id) }, label = { Text(text) })
            }
        }
    }
}

@Composable
private fun Keypad(onKey: (Char) -> Unit, onBackspace: () -> Unit) {
    val rows = listOf("123", "456", "789", ",0⌫")
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { key ->
                    Surface(
                        onClick = { if (key == '⌫') onBackspace() else onKey(key) },
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.weight(1f).height(52.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(key.toString(), fontSize = 22.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}
