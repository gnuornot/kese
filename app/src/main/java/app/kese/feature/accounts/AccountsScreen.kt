package app.kese.feature.accounts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.kese.core.data.AccountType
import app.kese.core.data.AccountWithBalance
import app.kese.core.data.KeseRepository
import app.kese.core.designsystem.AmountTextStyle
import app.kese.core.designsystem.MoneyFormat
import app.kese.feature.entry.AmountInput
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AccountsViewModel(private val repository: KeseRepository) : ViewModel() {
    val accounts: StateFlow<List<AccountWithBalance>> = repository.observeAccountsWithBalance()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun addAccount(name: String, type: AccountType, initialBalanceMinor: Long, cardLast4: String?) {
        viewModelScope.launch { repository.addAccount(name, type, initialBalanceMinor, cardLast4) }
    }
}

private val AccountType.label get() = when (this) {
    AccountType.CASH -> "Nakit"
    AccountType.BANK -> "Banka"
    AccountType.CREDIT_CARD -> "Kredi kartı"
}

private val AccountType.emoji get() = when (this) {
    AccountType.CASH -> "💵"
    AccountType.BANK -> "🏦"
    AccountType.CREDIT_CARD -> "💳"
}

@Composable
fun AccountsScreen(
    accounts: List<AccountWithBalance>,
    onAddAccount: (name: String, type: AccountType, initialBalanceMinor: Long, cardLast4: String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showAdd by remember { mutableStateOf(false) }
    val total = accounts.sumOf { it.balanceMinor }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Hesaplar", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            TextButton(onClick = { showAdd = true }) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Text("Hesap ekle")
            }
        }

        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text("Toplam", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Text(
                    (if (total < 0) "−" else "") + MoneyFormat.format(total),
                    style = AmountTextStyle.copy(fontSize = MaterialTheme.typography.headlineSmall.fontSize),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }

        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            accounts.forEachIndexed { index, item ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                AccountRow(item)
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    if (showAdd) {
        AddAccountDialog(
            onDismiss = { showAdd = false },
            onConfirm = { name, type, balance, last4 ->
                onAddAccount(name, type, balance, last4)
                showAdd = false
            },
        )
    }
}

@Composable
private fun AccountRow(item: AccountWithBalance) {
    val a = item.account
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) { Text(a.type.emoji) }
        Column(Modifier.weight(1f)) {
            Text(a.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            Text(
                a.type.label + (a.cardLast4?.let { " · ••$it" } ?: ""),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            (if (item.balanceMinor < 0) "−" else "") + MoneyFormat.format(item.balanceMinor),
            style = AmountTextStyle,
            color = if (item.balanceMinor < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun AddAccountDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, AccountType, Long, String?) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(AccountType.BANK) }
    var balance by remember { mutableStateOf("") }
    var last4 by remember { mutableStateOf("") }
    val parsedBalance = AmountInput.parseFree(balance)
    val valid = name.isNotBlank() && parsedBalance != null && (last4.isEmpty() || last4.length == 4)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Hesap ekle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AccountType.entries.forEach { t ->
                        FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) })
                    }
                }
                OutlinedTextField(name, { name = it.take(40) }, label = { Text("Ad") }, singleLine = true)
                OutlinedTextField(
                    balance,
                    { balance = it.take(16) },
                    label = { Text(if (type == AccountType.CREDIT_CARD) "Mevcut borç (eksi ile)" else "Açılış bakiyesi") },
                    placeholder = { Text("0,00") },
                    singleLine = true,
                    isError = parsedBalance == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                )
                if (type != AccountType.CASH) {
                    OutlinedTextField(
                        last4,
                        { v -> last4 = v.filter(Char::isDigit).take(4) },
                        label = { Text("Kart son 4 hane (isteğe bağlı)") },
                        supportingText = { Text("Bildirimden gelen harcamaları bu hesaba eşlemek için") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = { onConfirm(name, type, parsedBalance ?: 0, last4.ifEmpty { null }) }) {
                Text("Ekle")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } },
    )
}
