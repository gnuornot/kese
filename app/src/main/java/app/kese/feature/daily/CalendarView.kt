package app.kese.feature.daily

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kese.core.designsystem.Kese
import app.kese.core.designsystem.MoneyFormat
import app.kese.ui.Formatters
import java.time.DayOfWeek
import java.time.LocalDate

private val WEEKDAYS = listOf("Pt", "Sa", "Ça", "Pe", "Cu", "Ct", "Pz")

/** Pazartesi başlayan ay ızgarası. Her hücrede günün gideri (varsa geliri) kuruşsuz gösterilir. */
@Composable
fun CalendarView(
    state: MonthUiState,
    selectedDate: LocalDate,
    onDayClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val today = LocalDate.now()
    val first = state.month.atDay(1)
    val leadingBlanks = first.dayOfWeek.value - DayOfWeek.MONDAY.value
    val cells: List<LocalDate?> = List(leadingBlanks) { null } + (1..state.month.lengthOfMonth()).map { state.month.atDay(it) }
    val weeks = cells.chunked(7).map { it + List(7 - it.size) { null } }

    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth()) {
                WEEKDAYS.forEach { d ->
                    Text(
                        d,
                        modifier = Modifier.weight(1f).padding(vertical = 4.dp),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            weeks.forEach { week ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    week.forEach { date ->
                        if (date == null) {
                            Spacer(Modifier.weight(1f).height(58.dp))
                        } else {
                            DayCell(
                                date = date,
                                summary = state.days[date],
                                isToday = date == today,
                                isSelected = date == selectedDate,
                                onClick = { onDayClick(date) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    summary: DaySummary?,
    isToday: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(10.dp)
    val a11y = buildString {
        append(Formatters.longDate(date))
        summary?.let {
            if (it.expenseMinor > 0) append(", gider ${MoneyFormat.format(it.expenseMinor)}")
            if (it.incomeMinor > 0) append(", gelir ${MoneyFormat.format(it.incomeMinor)}")
        }
    }
    Box(
        modifier
            .height(58.dp)
            .clip(shape)
            .background(if (isToday) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)
            .then(if (isSelected && !isToday) Modifier.border(1.dp, MaterialTheme.colorScheme.primary, shape) else Modifier)
            .clickable(onClick = onClick)
            .semantics { contentDescription = a11y }
            .padding(vertical = 6.dp, horizontal = 2.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "${date.dayOfMonth}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                color = if (isToday) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            )
            if (summary != null && summary.expenseMinor > 0) {
                Text(
                    "−" + MoneyFormat.formatCompact(summary.expenseMinor),
                    fontSize = 10.sp,
                    maxLines = 1,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            if (summary != null && summary.incomeMinor > 0) {
                Text(
                    "+" + MoneyFormat.formatCompact(summary.incomeMinor),
                    fontSize = 10.sp,
                    maxLines = 1,
                    color = Kese.colors.income,
                )
            }
        }
    }
}
