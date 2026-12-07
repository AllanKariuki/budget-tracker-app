package com.allankariuki.budgettracker.export

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.allankariuki.budgettracker.data.Transaction
import com.allankariuki.budgettracker.ui.screens.RoundIcon
import com.allankariuki.budgettracker.ui.theme.BT
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Share icon that exports [txs] as CSV or PDF; [title] heads the PDF and [fileStem] names the file. */
@Composable
fun ExportButton(txs: List<Transaction>, title: String, fileStem: String) {
    val c = BT.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var exporting by remember { mutableStateOf(false) }

    fun export(pdf: Boolean) {
        exporting = false
        scope.launch {
            val file = withContext(Dispatchers.IO) {
                runCatching {
                    exportFile(context, "$fileStem.${if (pdf) "pdf" else "csv"}").also {
                        if (pdf) writePdf(it, txs, title) else it.writeText(CsvExport.build(txs))
                    }
                }.getOrNull()
            }
            if (file == null) Toast.makeText(context, "Export failed", Toast.LENGTH_SHORT).show()
            else shareFile(context, file, if (pdf) "application/pdf" else "text/csv")
        }
    }
    if (exporting) AlertDialog(
        onDismissRequest = { exporting = false },
        title = { Text("Export") },
        text = {
            Column {
                TextButton({ export(false) }) { Text("Spreadsheet (CSV)") }
                TextButton({ export(true) }) { Text("PDF statement") }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton({ exporting = false }) { Text("Cancel") } },
    )
    RoundIcon(Icons.Rounded.IosShare, "Export", c.surface, c.ink, {
        if (txs.isEmpty()) Toast.makeText(context, "Nothing to export", Toast.LENGTH_SHORT).show() else exporting = true
    })
}
