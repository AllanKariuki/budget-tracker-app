package com.allankariuki.budgettracker.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.allankariuki.budgettracker.data.Category
import com.allankariuki.budgettracker.data.Direction
import com.allankariuki.budgettracker.data.Transaction
import com.allankariuki.budgettracker.ui.formatKsh
import com.allankariuki.budgettracker.ui.formatTime
import com.allankariuki.budgettracker.ui.theme.BT

@Composable
fun SectionHeader(title: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = BT.colors.ink, modifier = Modifier.weight(1f))
        if (action != null) {
            Text(
                action, style = MaterialTheme.typography.labelLarge, color = BT.colors.inkMuted,
                modifier = Modifier.clip(BT.chipShape).clickable(onClick = onAction).padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
fun Card(modifier: Modifier = Modifier, color: Color = BT.colors.surface, content: @Composable () -> Unit) {
    val c = BT.colors
    Box(modifier.shadow(6.dp, BT.cardShape, ambientColor = c.accent.copy(alpha = 0.08f), spotColor = c.accent.copy(alpha = 0.12f)).clip(BT.cardShape).background(color)) { content() }
}

@Composable
fun TransactionRow(tx: Transaction, onClick: () -> Unit) {
    val c = BT.colors
    Row(
        Modifier.fillMaxWidth().clip(BT.tileShape).clickable(onClick = onClick).padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            CategoryBadge(tx.category)
            if (tx.needsReview) {
                Icon(
                    Icons.Rounded.Error, contentDescription = "Needs review", tint = c.warning,
                    modifier = Modifier.align(Alignment.BottomEnd).size(16.dp).background(c.bg, CircleShape),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(tx.counterparty, style = MaterialTheme.typography.titleMedium, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${tx.category.label} · ${formatTime(tx.timestamp)}",
                style = MaterialTheme.typography.bodySmall, color = c.inkMuted, maxLines = 1,
            )
        }
        Spacer(Modifier.width(8.dp))
        val sign = if (tx.direction == Direction.IN) "+" else "−"
        Text(
            "$sign${formatKsh(tx.amount)}",
            style = MaterialTheme.typography.titleMedium,
            color = if (tx.direction == Direction.IN) c.income else c.expense,
        )
    }
}

@Composable
fun Pill(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = BT.colors
    Box(
        modifier
            .clip(BT.chipShape)
            .background(if (selected) c.accent else c.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = if (selected) c.onAccent else c.ink)
    }
}

/** Grid of categories to choose from; [suggested] is outlined so the user sees the app's guess. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryPicker(
    options: List<Category>,
    selected: Category?,
    suggested: Category?,
    onPick: (Category) -> Unit,
) {
    val c = BT.colors
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { cat ->
            val isSel = cat == selected
            Row(
                Modifier
                    .clip(BT.chipShape)
                    .background(if (isSel) c.accent else c.surfaceAlt)
                    .then(if (cat == suggested && !isSel) Modifier.border(1.5.dp, c.accent, BT.chipShape) else Modifier)
                    .clickable { onPick(cat) }
                    .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CategoryBadge(cat, size = 26.dp)
                Spacer(Modifier.width(6.dp))
                Text(cat.label, style = MaterialTheme.typography.labelMedium, color = if (isSel) c.onAccent else c.ink)
            }
        }
    }
}

data class Slice(val category: Category, val value: Double)

@Composable
fun DonutChart(slices: List<Slice>, modifier: Modifier = Modifier, thickness: Dp = 26.dp, center: @Composable () -> Unit = {}) {
    val track = BT.colors.surfaceAlt
    val total = slices.sumOf { it.value }.takeIf { it > 0 } ?: 1.0
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxWidth().fillMaxHeight()) {
            val stroke = thickness.toPx()
            val d = size.minDimension - stroke
            val topLeft = Offset((size.width - d) / 2, (size.height - d) / 2)
            drawArc(track, 0f, 360f, false, topLeft, Size(d, d), style = Stroke(stroke))
            var start = -90f
            val gap = if (slices.size > 1) 2.5f else 0f
            slices.forEach { s ->
                val sweep = (s.value / total * 360f).toFloat()
                if (sweep > gap) {
                    drawArc(s.category.tint, start + gap / 2, sweep - gap, false, topLeft, Size(d, d), style = Stroke(stroke, cap = StrokeCap.Butt))
                }
                start += sweep
            }
        }
        center()
    }
}

/** Simple vertical bars, one per label. The highlighted bar uses the accent colour. */
@Composable
fun BarChart(values: List<Double>, labels: List<String>, highlight: Int, modifier: Modifier = Modifier, barColor: Color, accent: Color, labelColor: Color) {
    val max = values.maxOrNull()?.takeIf { it > 0 } ?: 1.0
    Row(modifier, horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
        values.forEachIndexed { i, v ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Box(Modifier.weight(1f, fill = true).fillMaxWidth(0.62f), contentAlignment = Alignment.BottomCenter) {
                    val frac = (v / max).toFloat().coerceIn(0.04f, 1f)
                    Box(
                        Modifier.fillMaxWidth().fillMaxHeight(frac)
                            .clip(RoundedCornerShape(topStartPercent = 50, topEndPercent = 50))
                            .background(if (i == highlight) accent else barColor),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    labels[i], style = MaterialTheme.typography.labelSmall, color = labelColor,
                    softWrap = false, modifier = Modifier.wrapContentWidth(unbounded = true), // wide labels may overflow narrow slots
                    fontWeight = if (i == highlight) FontWeight.Bold else FontWeight.Medium,
                )
            }
        }
    }
}
