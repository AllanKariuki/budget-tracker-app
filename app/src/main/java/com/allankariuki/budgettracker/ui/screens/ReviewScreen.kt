package com.allankariuki.budgettracker.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.allankariuki.budgettracker.data.Category
import com.allankariuki.budgettracker.data.Direction
import com.allankariuki.budgettracker.data.Transaction
import com.allankariuki.budgettracker.ui.components.CategoryBadge
import com.allankariuki.budgettracker.ui.components.CategoryPicker
import com.allankariuki.budgettracker.ui.formatDayHeader
import com.allankariuki.budgettracker.ui.formatKsh
import com.allankariuki.budgettracker.ui.formatTime
import com.allankariuki.budgettracker.ui.theme.BT

/** End-of-day reconciliation: one card per transaction the categorizer wasn't sure about. */
@Composable
fun ReviewScreen(
    pending: List<Transaction>,
    contentPadding: PaddingValues,
    onResolve: (Transaction, Category, Boolean) -> Unit,
    onConfirmAll: () -> Unit,
) {
    val c = BT.colors
    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = contentPadding.calculateTopPadding() + 12.dp, bottom = contentPadding.calculateBottomPadding() + 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text("Review", style = MaterialTheme.typography.displaySmall, color = c.ink)
                Text(
                    if (pending.isEmpty()) "Nothing to reconcile." else "The app wasn't sure about these. Your answers teach it for next time.",
                    style = MaterialTheme.typography.bodyMedium, color = c.inkMuted,
                )
            }
        }
        if (pending.isEmpty()) {
            item { EmptyState("All caught up ✓", "Every transaction is labelled. You'll get a reminder at 8 PM if anything new needs a look.") }
        } else if (pending.size > 1) {
            item {
                Text(
                    "Accept all suggestions",
                    style = MaterialTheme.typography.labelLarge, color = c.ink,
                    modifier = Modifier.clip(BT.chipShape).background(c.surface).clickable(onClick = onConfirmAll).padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
        }
        items(pending, key = { it.id }) { tx -> ReviewCard(tx, onResolve) }
    }
}

@Composable
private fun ReviewCard(tx: Transaction, onResolve: (Transaction, Category, Boolean) -> Unit) {
    val c = BT.colors
    var picked by remember(tx.id) { mutableStateOf(tx.category) }
    var learn by remember(tx.id) { mutableStateOf(true) }
    var showRaw by remember(tx.id) { mutableStateOf(false) }
    val options = if (tx.direction == Direction.IN) Category.income + Category.SAVINGS + Category.OTHER else Category.expense

    Column(Modifier.fillMaxWidth().clip(BT.cardShape).background(c.surface).padding(18.dp).animateContentSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CategoryBadge(picked)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(tx.counterparty, style = MaterialTheme.typography.titleMedium, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${formatDayHeader(tx.timestamp)}, ${formatTime(tx.timestamp)}", style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
            }
            Text(
                (if (tx.direction == Direction.IN) "+" else "−") + formatKsh(tx.amount),
                style = MaterialTheme.typography.titleLarge,
                color = if (tx.direction == Direction.IN) c.income else c.ink,
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            if (showRaw) tx.rawMessage else "Show original message",
            style = MaterialTheme.typography.bodySmall, color = c.inkMuted,
            modifier = Modifier.clip(BT.tileShape).clickable { showRaw = !showRaw }.background(c.surfaceAlt).padding(10.dp).fillMaxWidth(),
        )
        Spacer(Modifier.height(14.dp))
        Text("What was this?", style = MaterialTheme.typography.labelLarge, color = c.ink)
        Spacer(Modifier.height(8.dp))
        CategoryPicker(options, selected = picked, suggested = tx.category, onPick = { picked = it })
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = learn, onCheckedChange = { learn = it },
                colors = CheckboxDefaults.colors(checkedColor = c.ink, checkmarkColor = c.bg, uncheckedColor = c.inkMuted),
            )
            Text("Always use this for ${tx.counterparty}", style = MaterialTheme.typography.bodySmall, color = c.inkMuted, modifier = Modifier.weight(1f), maxLines = 2)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "Save as ${picked.label}",
            style = MaterialTheme.typography.titleMedium, color = c.onAccent,
            modifier = Modifier.fillMaxWidth().clip(BT.chipShape).background(c.accent).clickable { onResolve(tx, picked, learn) }.padding(vertical = 14.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}
