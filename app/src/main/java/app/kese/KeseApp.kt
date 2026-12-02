package app.kese

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.kese.feature.accounts.AccountsScreen
import app.kese.feature.accounts.AccountsViewModel
import app.kese.feature.daily.DailyScreen
import app.kese.feature.daily.DailyViewModel
import app.kese.feature.entry.EntryViewModel
import app.kese.feature.entry.QuickAddSheet
import app.kese.feature.inbox.InboxScreen
import app.kese.feature.inbox.InboxViewModel

enum class Tab(val label: String, val icon: ImageVector) {
    Daily("Günlük", Icons.Filled.DateRange),
    Inbox("Onay", Icons.Filled.Notifications),
    Accounts("Hesaplar", Icons.Filled.AccountBox),
    Plan("Plan", Icons.AutoMirrored.Filled.List),
}

@Composable
fun KeseApp(openInboxRequest: Boolean = false, onInboxOpened: () -> Unit = {}) {
    var current by rememberSaveable { mutableStateOf(Tab.Daily) }
    var showQuickAdd by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(openInboxRequest) {
        if (openInboxRequest) {
            current = Tab.Inbox
            onInboxOpened()
        }
    }

    val dailyVm: DailyViewModel = viewModel(factory = keseViewModelFactory { DailyViewModel(it) })
    val entryVm: EntryViewModel = viewModel(factory = keseViewModelFactory { EntryViewModel(it) })
    val accountsVm: AccountsViewModel = viewModel(factory = keseViewModelFactory { AccountsViewModel(it) })
    val inboxVm: InboxViewModel = viewModel(factory = keseViewModelFactory { InboxViewModel(it) })
    val pendingCount by inboxVm.pendingCount.collectAsStateWithLifecycle()

    val dailyState by dailyVm.uiState.collectAsStateWithLifecycle()
    val selectedDate by dailyVm.date.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            if (current == Tab.Daily) {
                ExtendedFloatingActionButton(
                    onClick = { showQuickAdd = true },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("İşlem") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
            }
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = current == tab,
                        onClick = { current = tab },
                        label = { Text(tab.label) },
                        icon = {
                            if (tab == Tab.Inbox && pendingCount > 0) {
                                BadgedBox(badge = { Badge { Text("$pendingCount") } }) {
                                    Icon(tab.icon, contentDescription = tab.label)
                                }
                            } else {
                                Icon(tab.icon, contentDescription = tab.label)
                            }
                        },
                    )
                }
            }
        },
    ) { padding ->
        val contentModifier = Modifier.fillMaxSize().padding(padding)
        when (current) {
            Tab.Daily -> {
                val mode by dailyVm.mode.collectAsStateWithLifecycle()
                val monthState by dailyVm.monthState.collectAsStateWithLifecycle()
                DailyScreen(
                    mode = mode,
                    dayState = dailyState,
                    monthState = monthState,
                    onModeChange = dailyVm::setMode,
                    onPrevious = dailyVm::previous,
                    onNext = dailyVm::next,
                    onToday = dailyVm::goToToday,
                    onOpenDay = dailyVm::openDay,
                    onDelete = dailyVm::delete,
                    modifier = contentModifier,
                )
            }
            Tab.Accounts -> {
                val accounts by accountsVm.accounts.collectAsStateWithLifecycle()
                AccountsScreen(accounts = accounts, onAddAccount = accountsVm::addAccount, modifier = contentModifier)
            }
            Tab.Inbox -> InboxScreen(viewModel = inboxVm, snackbar = snackbar, modifier = contentModifier)
            Tab.Plan -> PlaceholderScreen("Plan", "Bütçe, istatistik ve abonelikler v0.4'te geliyor.", contentModifier)
        }
    }

    if (showQuickAdd) {
        QuickAddSheet(date = selectedDate, viewModel = entryVm, onDismiss = { showQuickAdd = false })
    }
}

@Composable
private fun PlaceholderScreen(title: String, message: String, modifier: Modifier = Modifier) {
    Box(modifier.padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.headlineSmall)
            Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
