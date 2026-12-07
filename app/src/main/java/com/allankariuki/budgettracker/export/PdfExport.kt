package com.allankariuki.budgettracker.export

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.allankariuki.budgettracker.data.Direction
import com.allankariuki.budgettracker.data.Transaction
import com.allankariuki.budgettracker.ui.Insights
import com.allankariuki.budgettracker.ui.formatKsh
import java.io.File
import java.util.concurrent.TimeUnit
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val W = 595
private const val H = 842
private const val M = 40f

/** Writes a paginated A4 statement: summary, spending by category, then the transaction table. */
fun writePdf(file: File, txs: List<Transaction>, title: String) {
    val doc = PdfDocument()
    try {
        val plain = Paint().apply { textSize = 10f; isAntiAlias = true }
        val bold = Paint(plain).apply { typeface = Typeface.DEFAULT_BOLD }
        val big = Paint(bold).apply { textSize = 18f }
        val day = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val sorted = txs.sortedBy { it.timestamp }
        var pageNo = 0
        lateinit var page: PdfDocument.Page
        var y = 0f

        fun finish() {
            page.canvas.drawText("Page $pageNo", W / 2f - 15f, H - 20f, plain)
            doc.finishPage(page)
        }
        fun newPage() {
            if (pageNo > 0) finish()
            page = doc.startPage(PdfDocument.PageInfo.Builder(W, H, ++pageNo).create())
            y = M + 10f
        }
        fun line(text: String, p: Paint = plain, gap: Float = 15f) {
            if (y + gap > H - M) newPage()
            page.canvas.drawText(text, M, y, p)
            y += gap
        }
        fun clip(s: String, p: Paint, width: Float): String {
            if (p.measureText(s) <= width) return s
            var n = s.length
            while (n > 0 && p.measureText(s.take(n) + "…") > width) n--
            return s.take(n) + "…"
        }
        fun row(vararg cells: String, p: Paint = plain) = cells.forEachIndexed { i, t -> cell(page.canvas, t, i, y, p, ::clip) }
        fun tableRow(p: Paint, vararg cells: String) {
            if (y + 15f > H - M) { newPage(); row("Date", "Description", "Category", "Fee", "In", "Out", p = bold); y += 15f }
            row(*cells, p = p); y += 15f
        }

        newPage()
        line(title, big, 24f)
        line("Generated ${day.format(Date())}", gap = 22f)
        val spent = Insights.spent(txs); val earned = Insights.earned(txs)
        line("Spent: ${formatKsh(spent)}", bold)
        line("Received: ${formatKsh(earned)}", bold)
        line("Net: ${formatKsh(earned - spent)}", bold, 26f)
        line("Spending by category", bold, 18f)
        Insights.byCategory(txs).forEach { line("${it.category.label}: ${formatKsh(it.value)}") }
        y += 14f
        line("Transactions", bold, 18f)
        if (y + 30f > H - M) newPage()
        row("Date", "Description", "Category", "Fee", "In", "Out", p = bold); y += 15f
        sorted.forEach { t ->
            val amt = formatKsh(t.amount, true)
            val isIn = t.direction == Direction.IN
            tableRow(plain, day.format(Date(t.timestamp)), t.counterparty, t.category.label,
                if (t.fee > 0) formatKsh(t.fee, true) else "", if (isIn) amt else "", if (isIn) "" else amt)
        }
        finish()
        file.outputStream().use { doc.writeTo(it) }
    } finally {
        doc.close()
    }
}

// Table columns (Date, Description, Category, Fee, In, Out): widths + 4pt gaps fit the 515pt content width.
private val COL_W = floatArrayOf(58f, 120f, 85f, 60f, 80f, 80f)
private fun colX(i: Int) = M + (0 until i).sumOf { COL_W[it] + 4.0 }.toFloat()

/** Draws one cell: text columns clip with an ellipsis, amount columns (3+) right-align and shrink to fit (min 6pt). */
private fun cell(c: Canvas, text: String, i: Int, y: Float, p: Paint, clip: (String, Paint, Float) -> String) {
    val w = COL_W[i]; val x = colX(i)
    if (i < 3) { c.drawText(clip(text, p, w), x, y, p); return }
    val q = Paint(p).apply { while (textSize > 6f && measureText(text) > w) textSize -= 0.5f }
    c.drawText(clip(text, q, w), x + w - minOf(q.measureText(text), w), y, q)
}
/** Opens the share sheet for [file] via the app's FileProvider. */
fun shareFile(context: Context, file: File, mime: String) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = mime
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, "Export"))
}

/** Export dir in the cache (matches the FileProvider path); every call returns a fresh timestamped file, and files older than 24h are purged. */
fun exportFile(context: Context, name: String): File {
    val dir = File(context.cacheDir, "exports").apply { mkdirs() }
    val cutoff = System.currentTimeMillis() - TimeUnit.HOURS.toMillis(24)
    runCatching { dir.listFiles()?.forEach { if (it.lastModified() < cutoff) it.delete() } }
    val dot = name.lastIndexOf('.').let { if (it < 0) name.length else it }
    val stamp = SimpleDateFormat("yyyyMMdd-HHmmss-SSS", Locale.US).format(Date())
    return File(dir, "${name.take(dot)}-$stamp${name.substring(dot)}")
}
