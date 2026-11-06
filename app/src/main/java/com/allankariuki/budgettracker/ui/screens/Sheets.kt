package com.allankariuki.budgettracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.allankariuki.budgettracker.data.Category
import com.allankariuki.budgettracker.data.Direction
import com.allankariuki.budgettracker.data.Transaction
import com.allankariuki.budgettracker.ui.components.CategoryBadge
import com.allankariuki.budgettracker.ui.components.CategoryPicker
import com.allankariuki.budgettracker.ui.components.Pill
import com.allankariuki.budgettracker.ui.formatDayHeader
import com.allankariuki.budgettracker.ui.formatKsh
import com.allankariuki.budgettracker.ui.formatTime
import com.allankariuki.budgettracker.ui.theme.BT

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionSheet(
    tx: Transaction,
    onDismiss: () -> Unit,
    onRecategorize: (Category) -> Unit,
    onSaveNote: (String) -> Unit,
    onDelete: () -> Unit,
) {
    val c = BT.colors
    var note by remember(tx.id) { mutableStateOf(tx.note.orEmpty()) }
    var picked by remember(tx.id) { mutableStateOf(tx.category) }
    ModalBottomSheet(onDismissRequest = { if (note != tx.note.orEmpty()) onSaveNote(note); onDismiss() }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = c.bg) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 16.dp)) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                CategoryBadge(picked, size = 60.dp)
                Spacer(Modifier.height(10.dp))
                Text(tx.counterparty, style = MaterialTheme.typography.titleLarge, color = c.ink, textAlign = TextAlign.Center)
                Text(
                    (if (tx.direction == Direction.IN) "+" else "−") + formatKsh(tx.amount),
                    style = MaterialTheme.typography.displaySmall,
                    color = if (tx.direction == Direction.IN) c.income else c.ink,
                )
                Text("${formatDayHeader(tx.timestamp)} · ${formatTime(tx.timestamp)}", style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
            }
            Spacer(Modifier.height(16.dp))
            Column(Modifier.fillMaxWidth().clip(BT.tileShape).background(c.surface).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Detail("Source", tx.source.name.replace('_', ' '))
                tx.reference?.let { Detail("Reference", it) }
                tx.account?.let { Detail("Account / phone", it) }
                if (tx.fee > 0) Detail("Transaction cost", formatKsh(tx.fee))
                tx.balanceAfter?.let { Detail("Balance after", formatKsh(it)) }
                Detail("Auto-label confidence", "${(tx.confidence * 100).toInt()}%")
            }
            Spacer(Modifier.height(16.dp))
            Text("Category", style = MaterialTheme.typography.labelLarge, color = c.ink)
            Spacer(Modifier.height(8.dp))
            val options = if (tx.direction == Direction.IN) Category.income + Category.SAVINGS + Category.OTHER else Category.expense
            CategoryPicker(options, selected = picked, suggested = null) { picked = it; onRecategorize(it) }
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = note, onValueChange = { note = it }, label = { Text("Note") },
                modifier = Modifier.fillMaxWidth(), colors = fieldColors(),
            )
            if (tx.rawMessage.isNotBlank()) {
                Spacer(Modifier.height(16.dp))
                Text("Original message", style = MaterialTheme.typography.labelLarge, color = c.ink)
                Spacer(Modifier.height(6.dp))
                Text(tx.rawMessage, style = MaterialTheme.typography.bodySmall, color = c.inkMuted, modifier = Modifier.clip(BT.tileShape).background(c.surface).padding(12.dp))
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "Delete transaction", style = MaterialTheme.typography.labelLarge, color = c.expense, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().clip(BT.chipShape).clickable(onClick = onDelete).padding(14.dp),
            )
        }
    }
}

@Composable
private fun Detail(label: String, value: String) {
    Row {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = BT.colors.inkMuted, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = BT.colors.ink)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionSheet(onDismiss: () -> Unit, onSave: (Double, Direction, Category, String) -> Unit) {
    val c = BT.colors
    var amount by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("") }
    var dir by remember { mutableStateOf(Direction.OUT) }
    var cat by remember { mutableStateOf(Category.FOOD) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = c.bg) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 16.dp)) {
            Text("Add transaction", style = MaterialTheme.typography.headlineSmall, color = c.ink)
            Text("For cash or anything that didn't come by SMS.", style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("Expense", dir == Direction.OUT, { dir = Direction.OUT; cat = Category.FOOD })
                Pill("Income", dir == Direction.IN, { dir = Direction.IN; cat = Category.SALARY })
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = amount, onValueChange = { amount = it.filter { ch -> ch.isDigit() || ch == '.' } },
                label = { Text("Amount (KSh)") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(), colors = fieldColors(),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Description") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = fieldColors())
            Spacer(Modifier.height(14.dp))
            CategoryPicker(if (dir == Direction.IN) Category.income + Category.OTHER else Category.expense, selected = cat, suggested = null) { cat = it }
            Spacer(Modifier.height(18.dp))
            val value = amount.toDoubleOrNull() ?: 0.0
            Text(
                "Save", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
                color = if (value > 0) c.onAccent else c.inkMuted,
                modifier = Modifier.fillMaxWidth().clip(BT.chipShape).background(if (value > 0) c.accent else c.surfaceAlt)
                    .clickable(enabled = value > 0) { onSave(value, dir, cat, label) }.padding(vertical = 14.dp),
            )
        }
    }
}

@Composable
fun BudgetDialog(current: Double, onDismiss: () -> Unit, onSave: (Double) -> Unit) {
    var text by remember { mutableStateOf(if (current > 0) current.toLong().toString() else "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BT.colors.surface,
        title = { Text("Monthly budget") },
        text = {
            OutlinedTextField(
                value = text, onValueChange = { text = it.filter(Char::isDigit) }, label = { Text("Amount (KSh)") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = fieldColors(),
            )
        },
        confirmButton = { TextButton(onClick = { onSave(text.toDoubleOrNull() ?: 0.0) }) { Text("Save", color = BT.colors.ink) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = BT.colors.inkMuted) } },
    )
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = BT.colors.ink, unfocusedBorderColor = BT.colors.divider,
    focusedLabelColor = BT.colors.ink, cursorColor = BT.colors.ink,
    focusedTextColor = BT.colors.ink, unfocusedTextColor = BT.colors.ink,
)
