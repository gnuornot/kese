package app.kese.feature.daily

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.kese.core.data.TransactionType
import app.kese.core.data.TransactionWithDetails
import app.kese.core.designsystem.MoneyFormat
import app.kese.ui.Formatters
import app.kese.ui.TransactionRow
import java.time.LocalDate

/** Ayın işlemleri, gün başlıklarıyla gruplanmış. Gün başlığına dokununca o güne gider. */
@Composable
fun MonthView(
    state: MonthUiState,
    onDayClick: (LocalDate) -> Unit,
    onLongClick: (TransactionWithDetails) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        state.groups.forEach { (date, txs) ->
            val expense = txs.filter { it.tx.type == TransactionType.EXPENSE }.sumOf { it.tx.amountMinor }
            val income = txs.filter { it.tx.type == TransactionType.INCOME }.sumOf { it.tx.amountMinor }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(onClickLabel = "Günü aç") { onDayClick(date) }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "${date.dayOfMonth} · ${Formatters.relativeDay(date)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    val parts = buildList {
                        if (income > 0) add("+" + MoneyFormat.format(income))
                        if (expense > 0) add("−" + MoneyFormat.format(expense))
                    }
                    Text(
                        parts.joinToString("  "),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    txs.forEachIndexed { index, item ->
                        if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        TransactionRow(item, onLongClick = { onLongClick(item) })
                    }
                }
            }
        }
    }
}
