package com.allankariuki.budgettracker.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.allankariuki.budgettracker.data.Transaction
import com.allankariuki.budgettracker.export.CsvExport
import com.allankariuki.budgettracker.export.exportFile
import com.allankariuki.budgettracker.export.shareFile
import com.allankariuki.budgettracker.export.writePdf
import com.allankariuki.budgettracker.ui.Insights
import com.allankariuki.budgettracker.ui.components.Card
import com.allankariuki.budgettracker.ui.components.CategoryBadge
import com.allankariuki.budgettracker.ui.components.DonutChart
import com.allankariuki.budgettracker.ui.components.SectionHeader
import com.allankariuki.budgettracker.ui.components.tint
import com.allankariuki.budgettracker.ui.formatKsh
import com.allankariuki.budgettracker.ui.monthLabel
import com.allankariuki.budgettracker.ui.monthStart
import com.allankariuki.budgettracker.ui.theme.BT
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun InsightsScreen(txs: List<Transaction>, contentPadding: PaddingValues) {
    val c = BT.colors
    var offset by rememberSaveable { mutableIntStateOf(0) }
    val month = remember(txs, offset) { Insights.inRange(txs, monthStart(offset), monthStart(offset + 1)) }
    val prev = remember(txs, offset) { Insights.inRange(txs, monthStart(offset - 1), monthStart(offset)) }
    val slices = remember(month) { Insights.byCategory(month) }
    val spent = slices.sumOf { it.value }
    val prevSpent = remember(prev) { Insights.spent(prev) }
    val earned = remember(month) { Insights.earned(month) }
    val top = remember(month) { Insights.topCounterparties(month) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var exporting by remember { mutableStateOf(false) }

    fun export(pdf: Boolean) {
        exporting = false
        val label = monthLabel(offset)
        val stamp = SimpleDateFormat("yyyy-MM", Locale.US).format(Date(monthStart(offset)))
        scope.launch {
            val file = withContext(Dispatchers.IO) {
                runCatching {
                    exportFile(context, "budget-$stamp.${if (pdf) "pdf" else "csv"}").also {
                        if (pdf) writePdf(it, month, "Statement — $label") else it.writeText(CsvExport.build(month))
                    }
                }.getOrNull()
            }
            if (file == null) Toast.makeText(context, "Export failed", Toast.LENGTH_SHORT).show()
            else shareFile(context, file, if (pdf) "application/pdf" else "text/csv")
        }
    }
    if (exporting) AlertDialog(
        onDismissRequest = { exporting = false },
        title = { Text("Export ${monthLabel(offset)}") },
        text = {
            Column {
                TextButton({ export(false) }) { Text("Spreadsheet (CSV)") }
                TextButton({ export(true) }) { Text("PDF statement") }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton({ exporting = false }) { Text("Cancel") } },
    )

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = contentPadding.calculateTopPadding() + 12.dp, bottom = contentPadding.calculateBottomPadding() + 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Insights", style = MaterialTheme.typography.displaySmall, color = c.ink, modifier = Modifier.weight(1f))
                RoundIcon(Icons.Rounded.IosShare, "Export month", c.surface, c.ink, {
                    if (month.isEmpty()) Toast.makeText(context, "No transactions in ${monthLabel(offset)}", Toast.LENGTH_SHORT).show() else exporting = true
                })
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoundIcon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Previous month", c.surface, c.ink, { offset-- })
                Text(monthLabel(offset), style = MaterialTheme.typography.titleLarge, color = c.ink, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                RoundIcon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next month", c.surface, if (offset < 0) c.ink else c.inkMuted.copy(alpha = 0.3f), { if (offset < 0) offset++ })
            }
        }
        item {
            Card {
                Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    DonutChart(slices, Modifier.size(220.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Spent", style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
                            Text(formatKsh(spent), style = MaterialTheme.typography.headlineSmall, color = c.ink)
                            if (prevSpent > 0) {
                                val delta = (spent - prevSpent) / prevSpent * 100
                                Text(
                                    "${if (delta >= 0) "▲" else "▼"} ${"%.0f".format(kotlin.math.abs(delta))}% vs last month",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (delta > 0) c.expense else c.income,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Stat("Income", formatKsh(earned), Modifier.weight(1f))
                        Stat("Net", formatKsh(earned - spent), Modifier.weight(1f))
                    }
                }
            }
        }
        item { SectionHeader("By category") }
        if (slices.isEmpty()) {
            item { EmptyState("No spending yet", "Category breakdowns appear once transactions come in.") }
        }
        slices.forEach { s ->
            item(key = s.category.name) {
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    CategoryBadge(s.category, size = 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Row {
                            Text(s.category.label, style = MaterialTheme.typography.titleMedium, color = c.ink, modifier = Modifier.weight(1f))
                            Text(formatKsh(s.value), style = MaterialTheme.typography.titleMedium, color = c.ink)
                        }
                        Spacer(Modifier.height(6.dp))
                        val frac = if (spent > 0) (s.value / spent).toFloat() else 0f
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.weight(1f).height(6.dp).clip(BT.chipShape).background(c.surfaceAlt)) {
                                Box(Modifier.fillMaxWidth(frac).height(6.dp).clip(BT.chipShape).background(s.category.tint))
                            }
                            Spacer(Modifier.width(8.dp))
                            Text("${(frac * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = c.inkMuted)
                        }
                    }
                }
            }
        }
        if (top.isNotEmpty()) {
            item { SectionHeader("Where it went") }
            item {
                Card {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                        top.forEachIndexed { i, (who, amt) ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("${i + 1}", style = MaterialTheme.typography.titleMedium, color = c.inkMuted, modifier = Modifier.width(24.dp))
                                Text(who, style = MaterialTheme.typography.bodyLarge, color = c.ink, modifier = Modifier.weight(1f), maxLines = 1)
                                Text(formatKsh(amt), style = MaterialTheme.typography.titleMedium, color = c.ink)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier) {
    val c = BT.colors
    Column(modifier.clip(BT.tileShape).background(c.surfaceAlt).padding(14.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = c.inkMuted)
        Text(value, style = MaterialTheme.typography.titleMedium, color = c.ink, maxLines = 1)
    }
}
