package com.allankariuki.budgettracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import com.allankariuki.budgettracker.data.Direction
import com.allankariuki.budgettracker.data.Transaction
import com.allankariuki.budgettracker.export.ExportButton
import com.allankariuki.budgettracker.ui.Insights
import com.allankariuki.budgettracker.ui.components.Pill
import com.allankariuki.budgettracker.ui.components.TransactionRow
import com.allankariuki.budgettracker.ui.dayKey
import com.allankariuki.budgettracker.ui.formatDayHeader
import com.allankariuki.budgettracker.ui.formatKsh
import com.allankariuki.budgettracker.ui.theme.BT
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class Filter(val label: String) { ALL("All"), OUT("Spent"), IN("Received"), REVIEW("To review") }

@Composable
fun ActivityScreen(txs: List<Transaction>, contentPadding: PaddingValues, onOpenTx: (Transaction) -> Unit) {
    val c = BT.colors
    var filter by rememberSaveable { mutableStateOf(Filter.ALL) }
    var query by rememberSaveable { mutableStateOf("") }

    val shown = remember(txs, filter, query) {
        txs.filter {
            when (filter) {
                Filter.ALL -> true
                Filter.OUT -> it.direction == Direction.OUT
                Filter.IN -> it.direction == Direction.IN
                Filter.REVIEW -> it.needsReview
            }
        }.filter { q ->
            query.isBlank() || q.counterparty.contains(query, true) || q.category.label.contains(query, true) ||
                (q.reference?.contains(query, true) == true) || (q.note?.contains(query, true) == true)
        }
    }
    val groups = remember(shown) { shown.groupBy { dayKey(it.timestamp) }.toList() }

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = contentPadding.calculateTopPadding() + 12.dp, bottom = contentPadding.calculateBottomPadding() + 110.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Activity", style = MaterialTheme.typography.displaySmall, color = c.ink, modifier = Modifier.weight(1f))
                val q = query.trim().takeIf { it.isNotEmpty() }?.let { " · \"$it\"" } ?: ""
                ExportButton(shown, "Activity — ${filter.label}$q", "budget-activity-" + SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()))
            }
        }
        item {
            Row(
                Modifier.padding(top = 14.dp).fillMaxWidth().clip(BT.chipShape).background(c.surface).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Search, null, tint = c.inkMuted, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                BasicTextField(
                    value = query, onValueChange = { query = it }, singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.ink),
                    cursorBrush = SolidColor(c.ink),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        if (query.isEmpty()) Text("Search people, shops, codes", style = MaterialTheme.typography.bodyLarge, color = c.inkMuted)
                        inner()
                    },
                )
            }
        }
        item {
            LazyRow(Modifier.padding(vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(Filter.entries) { f -> Pill(f.label, f == filter, { filter = f }) }
            }
        }
        if (groups.isEmpty()) {
            item { EmptyState("Nothing here", if (filter == Filter.REVIEW) "You're all caught up." else "No transactions match.") }
        }
        groups.forEach { (day, list) ->
            item(key = "h$day") {
                Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 2.dp)) {
                    Text(formatDayHeader(day), style = MaterialTheme.typography.labelLarge, color = c.inkMuted, modifier = Modifier.weight(1f))
                    val out = Insights.spent(list)
                    if (out > 0) Text("−${formatKsh(out)}", style = MaterialTheme.typography.labelLarge, color = c.inkMuted)
                }
            }
            items(list, key = { it.id }) { tx -> TransactionRow(tx) { onOpenTx(tx) } }
        }
    }
}
