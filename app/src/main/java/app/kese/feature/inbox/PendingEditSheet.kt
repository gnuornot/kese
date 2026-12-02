@file:OptIn(ExperimentalMaterial3Api::class)

package app.kese.feature.inbox

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.kese.capture.PendingMapper
import app.kese.core.data.AccountEntity
import app.kese.core.data.CategoryEntity
import app.kese.core.data.PendingWithDetails
import app.kese.feature.entry.AmountInput

/** Onaydan önce hesap, kategori ve tutarı düzeltme; isteğe bağlı olarak kuralları hatırlama. */
@Composable
fun PendingEditSheet(
    item: PendingWithDetails,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSave: (accountId: Long, categoryId: Long?, amountMinor: Long, rememberCategory: Boolean, rememberCard: Boolean) -> Unit,
) {
    val p = item.pending
    val name = PendingMapper.displayName(p.merchant)
    val foreign = p.currency != "TRY"

    var accountId by remember { mutableStateOf(p.suggestedAccountId?.takeIf { id -> accounts.any { it.id == id } }) }
    var categoryId by remember { mutableStateOf(p.suggestedCategoryId) }
    var amountText by remember { mutableStateOf(if (foreign) "" else formatPlain(p.amountMinor)) }
    var rememberCategory by remember { mutableStateOf(true) }
    var rememberCard by remember { mutableStateOf(true) }

    val amountMinor = AmountInput.parseFree(amountText)
    val canSave = accountId != null && amountMinor != null && amountMinor > 0
    val cardChanged = p.cardLast4 != null && accountId != null && accountId != p.suggestedAccountId

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(name ?: "İşyeri bilinmiyor", style = MaterialTheme.typography.titleLarge)
            Text(
                "${p.bankName ?: "Banka"} bildirimi" + (p.cardLast4?.let { " · kart ••$it" } ?: ""),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.take(16) },
                label = { Text(if (foreign) "TL tutarı (bildirimde ${formatPlain(p.amountMinor)} ${p.currency})" else "Tutar (₺)") },
                isError = amountText.isNotEmpty() && amountMinor == null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )

            Labeled("Hesap") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(end = 8.dp)) {
                    items(accounts, key = { it.id }) { a ->
                        FilterChip(selected = accountId == a.id, onClick = { accountId = a.id }, label = { Text(a.name) })
                    }
                }
            }
            if (cardChanged) {
                CheckRow("••${p.cardLast4} için bu hesabı hatırla", rememberCard) { rememberCard = it }
            }

            Labeled("Kategori") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(end = 8.dp)) {
                    items(categories, key = { it.id }) { c ->
                        FilterChip(
                            selected = categoryId == c.id,
                            onClick = { categoryId = if (categoryId == c.id) null else c.id },
                            label = { Text("${c.emoji} ${c.name}") },
                        )
                    }
                }
            }
            if (name != null && categoryId != null) {
                CheckRow("$name için bu kategoriyi hatırla", rememberCategory) { rememberCategory = it }
            }

            Button(
                onClick = {
                    onSave(
                        accountId!!,
                        categoryId,
                        amountMinor!!,
                        rememberCategory && name != null && categoryId != null,
                        rememberCard && cardChanged,
                    )
                },
                enabled = canSave,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = MaterialTheme.shapes.small,
            ) { Text("Onayla", fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun Labeled(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        content()
    }
}

@Composable
private fun CheckRow(text: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

/** 24550 → "245,50" (binlik ayırıcısız, düzenleme alanı için) */
private fun formatPlain(minor: Long): String = "${minor / 100},${(minor % 100).toString().padStart(2, '0')}"
