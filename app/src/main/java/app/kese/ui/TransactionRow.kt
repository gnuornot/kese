package app.kese.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.kese.core.data.TransactionSource
import app.kese.core.data.TransactionType
import app.kese.core.data.TransactionWithDetails
import app.kese.core.designsystem.AmountTextStyle
import app.kese.core.designsystem.Kese
import app.kese.core.designsystem.MoneyFormat

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TransactionRow(item: TransactionWithDetails, onLongClick: () -> Unit, modifier: Modifier = Modifier) {
    val tx = item.tx
    val isTransfer = tx.type == TransactionType.TRANSFER

    val title = when {
        isTransfer -> "Transfer"
        else -> tx.merchant ?: tx.note ?: item.categoryName ?: "İşlem"
    }
    val subtitle = buildList {
        if (isTransfer) {
            add("${item.accountName} → ${item.toAccountName ?: "?"}")
        } else {
            if (title != item.categoryName) item.categoryName?.let(::add)
            add(item.accountName)
        }
        add(Formatters.time(tx.occurredAt))
    }.joinToString(" · ")

    val amountColor = when (tx.type) {
        TransactionType.INCOME -> Kese.colors.income
        TransactionType.EXPENSE -> MaterialTheme.colorScheme.onSurface
        TransactionType.TRANSFER -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val amountText = when (tx.type) {
        TransactionType.TRANSFER -> MoneyFormat.format(tx.amountMinor)
        else -> MoneyFormat.format(tx.amountMinor, signed = true, isIncome = tx.type == TransactionType.INCOME)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(onClick = {}, onLongClick = onLongClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(if (isTransfer) "⇄" else item.categoryEmoji ?: "•")
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (tx.source == TransactionSource.NOTIFICATION) {
                    // Otomatik yakalanan işlem işareti
                    Box(
                        Modifier
                            .padding(end = 4.dp)
                            .size(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(MaterialTheme.colorScheme.primary),
                    )
                }
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Text(amountText, style = AmountTextStyle, color = amountColor, maxLines = 1)
    }
}
