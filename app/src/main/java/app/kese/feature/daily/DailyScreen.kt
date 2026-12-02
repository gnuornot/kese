package app.kese.feature.daily

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.kese.core.data.TransactionWithDetails
import app.kese.core.designsystem.AmountTextStyle
import app.kese.core.designsystem.Kese
import app.kese.core.designsystem.KeseTheme
import app.kese.core.designsystem.MoneyFormat
import app.kese.ui.Formatters
import app.kese.ui.TransactionRow
import java.time.LocalDate

@Composable
fun DailyScreen(
    state: DailyUiState,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onToday: () -> Unit,
    onDelete: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pendingDelete by remember { mutableStateOf<TransactionWithDetails?>(null) }

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DayHeader(state.date, onPreviousDay, onNextDay, onToday)

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TotalCard("Gelir", MoneyFormat.format(state.incomeMinor, signed = true, isIncome = true), Kese.colors.income, Modifier.weight(1f))
            TotalCard("Gider", MoneyFormat.format(state.expenseMinor, signed = true), MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
        }

        if (!state.loading && state.transactions.isEmpty()) {
            EmptyDay()
        } else if (state.transactions.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                Text("İşlemler", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                Text("${state.transactions.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                state.transactions.forEachIndexed { index, item ->
                    if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    TransactionRow(item, onLongClick = { pendingDelete = item })
                }
            }
        }
        // FAB altında kalmasın
        Spacer(Modifier.height(88.dp))
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("İşlem silinsin mi?") },
            text = { Text("${item.tx.merchant ?: item.categoryName ?: "İşlem"} · ${MoneyFormat.format(item.tx.amountMinor)}") },
            confirmButton = {
                TextButton(onClick = { onDelete(item.tx.id); pendingDelete = null }) { Text("Sil") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Vazgeç") } },
        )
    }
}

@Composable
private fun DayHeader(date: LocalDate, onPrev: () -> Unit, onNext: () -> Unit, onToday: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).clickable(onClickLabel = "Bugüne dön", onClick = onToday)) {
            Text(Formatters.relativeDay(date), style = MaterialTheme.typography.headlineSmall)
            Text(Formatters.longDate(date), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = onPrev) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Önceki gün") }
        IconButton(onClick = onNext) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Sonraki gün") }
    }
}

@Composable
private fun TotalCard(label: String, amount: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(amount, style = AmountTextStyle.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize), color = color, maxLines = 1)
        }
    }
}

@Composable
private fun EmptyDay() {
    Column(Modifier.fillMaxWidth().padding(vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Bu gün için işlem yok", style = MaterialTheme.typography.titleMedium)
        Text(
            "Sağ alttaki + İşlem ile ekleyebilirsin.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun DailyEmptyPreview() {
    KeseTheme {
        DailyScreen(DailyUiState(LocalDate.now(), loading = false), {}, {}, {}, {})
    }
}
