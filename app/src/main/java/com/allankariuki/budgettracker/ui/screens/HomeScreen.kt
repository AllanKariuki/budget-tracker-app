package com.allankariuki.budgettracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.style.TextAlign
import com.allankariuki.budgettracker.ui.ChartRange
import com.allankariuki.budgettracker.ui.series
import java.util.TimeZone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.allankariuki.budgettracker.data.LedgerStore
import com.allankariuki.budgettracker.data.Transaction
import com.allankariuki.budgettracker.ui.Insights
import com.allankariuki.budgettracker.ui.components.BarChart
import com.allankariuki.budgettracker.ui.components.Card
import com.allankariuki.budgettracker.ui.components.SectionHeader
import com.allankariuki.budgettracker.ui.components.TransactionRow
import com.allankariuki.budgettracker.ui.formatCompact
import com.allankariuki.budgettracker.ui.formatDayHeader
import com.allankariuki.budgettracker.ui.formatKsh
import com.allankariuki.budgettracker.ui.formatTime
import com.allankariuki.budgettracker.ui.monthLabel
import com.allankariuki.budgettracker.ui.monthStart
import com.allankariuki.budgettracker.ui.theme.BT
import java.util.Calendar

@Composable
fun HomeScreen(
    ledger: LedgerStore.Snapshot,
    importing: Boolean,
    contentPadding: PaddingValues,
    onOpenTx: (Transaction) -> Unit,
    onSeeAll: () -> Unit,
    onReview: () -> Unit,
    onAdd: () -> Unit,
    onEditBudget: () -> Unit,
    onToggleHide: () -> Unit,
    onSync: () -> Unit,
    themeMode: String,
    onCycleTheme: () -> Unit,
) {
    val c = BT.colors
    val txs = ledger.transactions
    val month = remember(txs) { Insights.inRange(txs, monthStart(0), monthStart(1)) }
    val spent = remember(month) { Insights.spent(month) }
    val earned = remember(month) { Insights.earned(month) }
    var range by rememberSaveable { mutableStateOf(ChartRange.WEEK) }
    var offset by rememberSaveable { mutableIntStateOf(0) }
    var customFrom by rememberSaveable { mutableLongStateOf(0L) }
    var customTo by rememberSaveable { mutableLongStateOf(0L) }
    var picking by rememberSaveable { mutableStateOf(false) }
    val now by produceState(System.currentTimeMillis()) { while (true) { delay(60_000); value = System.currentTimeMillis() } }
    val hourKey = now / 3_600_000 // highlight granularity is an hour
    val series = remember(txs, range, offset, customFrom, customTo, hourKey) { Insights.series(txs, range, offset, customFrom, customTo, now = now) }
    val balance = remember(txs) { Insights.latestBalance(txs) }
    val pending = remember(txs) { txs.count { it.needsReview } }
    val hide = ledger.hideAmounts
    fun mask(s: String) = if (hide) "••••" else s

    if (picking) RangePickerDialog(onDismiss = { picking = false }) { f, t ->
        customFrom = f; customTo = t; range = ChartRange.CUSTOM; picking = false
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = contentPadding.calculateTopPadding() + 12.dp, bottom = contentPadding.calculateBottomPadding() + 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(greeting(), style = MaterialTheme.typography.bodyMedium, color = c.inkMuted)
                    Text("Your money", style = MaterialTheme.typography.displaySmall, color = c.ink)
                }
                val (themeIcon, themeName) = when (themeMode) {
                    "light" -> Icons.Rounded.LightMode to "Light"
                    "dark" -> Icons.Rounded.DarkMode to "Dark"
                    else -> Icons.Rounded.BrightnessAuto to "System"
                }
                RoundIcon(themeIcon, "Theme: $themeName", c.surface, c.ink, onCycleTheme)
                Spacer(Modifier.width(8.dp))
                RoundIcon(Icons.Rounded.Sync, "Sync messages", c.surface, c.ink, onSync, spinning = importing)
                Spacer(Modifier.width(8.dp))
                RoundIcon(Icons.Rounded.Add, "Add transaction", c.accent, c.onAccent, onAdd)
            }
        }

        item {
            Card(color = c.heroBg) {
                Column(Modifier.padding(22.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Spent in ${monthLabel(0)}", style = MaterialTheme.typography.bodyMedium, color = c.heroMuted, modifier = Modifier.weight(1f))
                        if (balance != null) {
                            Text("M-PESA ${mask(formatKsh(balance))}", style = MaterialTheme.typography.labelMedium, color = c.heroMuted)
                        }
                        Icon(
                            if (hide) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            if (hide) "Show amounts" else "Hide amounts",
                            tint = c.heroMuted,
                            modifier = Modifier.padding(start = 6.dp).clip(CircleShape).clickable(onClick = onToggleHide).padding(6.dp).size(18.dp),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(mask(formatKsh(spent)), style = MaterialTheme.typography.displayLarge, color = c.heroFg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(16.dp))
                    BudgetBar(spent, ledger.monthlyBudget, hide, onEditBudget)
                    Spacer(Modifier.height(18.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FlowChip(Icons.Rounded.ArrowDownward, "Income", mask(formatCompact(earned)), c.accent, Modifier.weight(1f))
                        FlowChip(Icons.Rounded.ArrowUpward, "Expenses", mask(formatCompact(spent)), c.accent2, Modifier.weight(1f))
                    }
                }
            }
        }

        item {
            Card {
                Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(40.dp).background(c.surfaceAlt, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Savings, null, tint = c.ink)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Ziidi balance", style = MaterialTheme.typography.titleMedium, color = c.ink)
                        Text(
                            ledger.ziidiBalanceAt.takeIf { it > 0 }?.let { "Updated ${formatDayHeader(it)}, ${formatTime(it)}" } ?: "Shows up after your next Ziidi message",
                            style = MaterialTheme.typography.bodySmall, color = c.inkMuted,
                        )
                    }
                    Text(ledger.ziidiBalance?.let { mask(formatKsh(it)) } ?: "—", style = MaterialTheme.typography.titleMedium, color = c.ink)
                }
            }
        }

        if (pending > 0) {
            item {
                Row(
                    Modifier.fillMaxWidth().clip(BT.cardShape).background(c.accent2).clickable(onClick = onReview).padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(40.dp).background(Color(0x22111210), CircleShape), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = Color(0xFF111210))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(if (pending == 1) "1 transaction to label" else "$pending transactions to label", style = MaterialTheme.typography.titleMedium, color = Color(0xFF111210))
                        Text("Help the app learn — takes a few seconds", style = MaterialTheme.typography.bodySmall, color = Color(0xCC111210))
                    }
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = Color(0xFF111210))
                }
            }
        }

        item {
            Card {
                Column(Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(series.title, style = MaterialTheme.typography.titleLarge, color = c.ink)
                            Text("Spent", style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
                        }
                        Text(mask(formatKsh(series.values.sum())), style = MaterialTheme.typography.titleMedium, color = c.inkMuted)
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth().clip(BT.chipShape).background(c.surfaceAlt).padding(4.dp)) {
                        ChartRange.entries.forEach { r ->
                            val sel = r == range
                            Box(
                                Modifier.weight(1f).clip(BT.chipShape).background(if (sel) c.ink else Color.Transparent)
                                    .clickable { if (r == ChartRange.CUSTOM) picking = true else { range = r; offset = 0 } }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) { Text(r.label, style = MaterialTheme.typography.labelMedium, color = if (sel) c.surface else c.inkMuted, maxLines = 1) }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    if (range == ChartRange.CUSTOM) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(series.title, style = MaterialTheme.typography.labelLarge, color = c.inkMuted, modifier = Modifier.weight(1f))
                            Text("Edit", style = MaterialTheme.typography.labelLarge, color = c.ink, modifier = Modifier.clip(BT.chipShape).clickable { picking = true }.padding(8.dp))
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            NavArrow(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Previous", true) { offset-- }
                            Text(series.title, style = MaterialTheme.typography.labelLarge, color = c.inkMuted, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                            NavArrow(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next", offset < 0) { offset++ }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    BarChart(
                        values = series.values, labels = series.labels, highlight = series.highlight,
                        modifier = Modifier.fillMaxWidth().height(150.dp),
                        barColor = c.surfaceAlt, accent = c.ink, labelColor = c.inkMuted,
                    )
                }
            }
        }

        item { SectionHeader("Recent", action = if (txs.isNotEmpty()) "See all" else null, onAction = onSeeAll) }

        if (txs.isEmpty()) {
            item {
                EmptyState(
                    title = "No transactions yet",
                    body = "M-PESA and bank messages will show up here automatically as they arrive. Tap sync to scan your inbox.",
                )
            }
        } else {
            items(txs.take(8), key = { it.id }) { tx -> TransactionRow(tx) { onOpenTx(tx) } }
        }
    }
}

@Composable
private fun NavArrow(icon: ImageVector, desc: String, enabled: Boolean, onClick: () -> Unit) {
    val c = BT.colors
    Box(Modifier.size(32.dp).clip(CircleShape).clickable(enabled = enabled, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, desc, tint = if (enabled) c.ink else c.inkMuted.copy(alpha = 0.3f))
    }
}

/** DateRangePicker returns UTC midnights; map the calendar date back to local midnight. */
private fun utcToLocalDay(utc: Long): Long {
    val u = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utc }
    return Calendar.getInstance().apply {
        clear(); set(u.get(Calendar.YEAR), u.get(Calendar.MONTH), u.get(Calendar.DAY_OF_MONTH))
    }.timeInMillis
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RangePickerDialog(onDismiss: () -> Unit, onPick: (Long, Long) -> Unit) {
    val state = rememberDateRangePickerState()
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            val from = state.selectedStartDateMillis
            val to = state.selectedEndDateMillis
            TextButton(onClick = { if (from != null && to != null) onPick(utcToLocalDay(from), utcToLocalDay(to)) }, enabled = from != null && to != null) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    ) { DateRangePicker(state, Modifier.height(500.dp)) }
}

@Composable
private fun BudgetBar(spent: Double, budget: Double, hide: Boolean, onEdit: () -> Unit) {
    val c = BT.colors
    Column(Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onEdit)) {
        if (budget <= 0) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Edit, null, tint = c.heroMuted, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text("Set a monthly budget", style = MaterialTheme.typography.labelLarge, color = c.heroMuted)
            }
            return@Column
        }
        val frac = (spent / budget).toFloat().coerceIn(0f, 1f)
        val over = spent > budget
        Box(Modifier.fillMaxWidth().height(10.dp).clip(BT.chipShape).background(c.heroMuted.copy(alpha = 0.3f))) {
            Box(Modifier.fillMaxWidth(frac).height(10.dp).clip(BT.chipShape).background(if (over) c.expense else c.accent))
        }
        Spacer(Modifier.height(8.dp))
        Row {
            Text(
                when {
                    hide -> if (over) "Over budget" else "Within budget"
                    over -> "Over by ${formatKsh(spent - budget)}"
                    else -> "${formatKsh(budget - spent)} left"
                },
                style = MaterialTheme.typography.labelMedium, color = if (over) c.expense else c.heroFg, modifier = Modifier.weight(1f),
            )
            Text(if (hide) "of •••• budget" else "of ${formatCompact(budget)} budget", style = MaterialTheme.typography.labelMedium, color = c.heroMuted)
        }
    }
}

@Composable
private fun FlowChip(icon: ImageVector, label: String, amount: String, tint: Color, modifier: Modifier) {
    val c = BT.colors
    Row(
        modifier.clip(BT.tileShape).background(c.heroFg.copy(alpha = 0.08f)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(32.dp).background(tint, CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Color(0xFF111210), modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = c.heroMuted)
            Text(amount, style = MaterialTheme.typography.titleMedium, color = c.heroFg)
        }
    }
}

@Composable
fun RoundIcon(icon: ImageVector, desc: String, bg: Color, fg: Color, onClick: () -> Unit, spinning: Boolean = false) {
    Box(
        Modifier.size(46.dp).clip(CircleShape).background(bg).clickable(enabled = !spinning, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, desc, tint = if (spinning) fg.copy(alpha = 0.35f) else fg)
    }
}

@Composable
fun EmptyState(title: String, body: String) {
    val c = BT.colors
    Column(
        Modifier.fillMaxWidth().clip(BT.cardShape).background(c.surface).padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = c.ink)
        Spacer(Modifier.height(6.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = c.inkMuted, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

private fun greeting(): String = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    else -> "Good evening"
}
