@file:OptIn(ExperimentalMaterial3Api::class)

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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import java.time.YearMonth

@Composable
fun DailyScreen(
    mode: DailyMode,
    dayState: DailyUiState,
    monthState: MonthUiState,
    onModeChange: (DailyMode) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    onOpenDay: (LocalDate) -> Unit,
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
        if (mode == DailyMode.DAY) {
            Header(Formatters.relativeDay(dayState.date), Formatters.longDate(dayState.date), onPrevious, onNext, onToday, "gün")
        } else {
            val isThisMonth = monthState.month == YearMonth.now()
            Header(
                Formatters.monthName(monthState.month),
                if (isThisMonth) "Bu ay · ${monthState.month.year}" else "${monthState.month.year}",
                onPrevious,
                onNext,
                onToday,
                "ay",
            )
        }

        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            DailyMode.entries.forEachIndexed { index, m ->
                SegmentedButton(
                    selected = mode == m,
                    onClick = { onModeChange(m) },
                    shape = SegmentedButtonDefaults.itemShape(index, DailyMode.entries.size),
                ) { Text(m.label) }
            }
        }

        val (income, expense) = if (mode == DailyMode.DAY) {
            dayState.incomeMinor to dayState.expenseMinor
        } else {
            monthState.incomeMinor to monthState.expenseMinor
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TotalCard("Gelir", MoneyFormat.format(income, signed = true, isIncome = true), Kese.colors.income, Modifier.weight(1f))
            TotalCard("Gider", MoneyFormat.format(expense, signed = true), MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
        }

        when (mode) {
            DailyMode.DAY -> DayBody(dayState, onLongClick = { pendingDelete = it })
            DailyMode.CALENDAR -> CalendarView(monthState, selectedDate = dayState.date, onDayClick = onOpenDay)
            DailyMode.MONTH -> {
                if (!monthState.loading && monthState.groups.isEmpty()) {
                    Empty("Bu ay işlem yok", "Sağ alttaki + İşlem ile ekleyebilirsin.")
                } else {
                    MonthView(monthState, onDayClick = onOpenDay, onLongClick = { pendingDelete = it })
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
private fun DayBody(state: DailyUiState, onLongClick: (TransactionWithDetails) -> Unit) {
    if (!state.loading && state.transactions.isEmpty()) {
        Empty("Bu gün için işlem yok", "Sağ alttaki + İşlem ile ekleyebilirsin.")
        return
    }
    if (state.transactions.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                TransactionRow(item, onLongClick = { onLongClick(item) })
            }
        }
    }
}

@Composable
private fun Header(
    title: String,
    subtitle: String,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    unit: String,
) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).clickable(onClickLabel = "Bugüne dön", onClick = onToday)) {
            Text(title, style = MaterialTheme.typography.headlineSmall)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = onPrev) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Önceki $unit") }
        IconButton(onClick = onNext) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Sonraki $unit") }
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
private fun Empty(title: String, message: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(
            message,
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
        DailyScreen(
            mode = DailyMode.CALENDAR,
            dayState = DailyUiState(LocalDate.now(), loading = false),
            monthState = MonthUiState(YearMonth.now(), loading = false),
            onModeChange = {}, onPrevious = {}, onNext = {}, onToday = {}, onOpenDay = {}, onDelete = {},
        )
    }
}
