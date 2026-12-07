package com.thinking.orderapplication.ui.order.details

import android.content.ClipData
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinking.orderapplication.ui.common.formatPrice
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
internal fun OrderBillingSection(orderId: Long, viewModel: OrderBillingViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(orderId) { viewModel.load(orderId) }
    Text("Bills and invoices", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 16.dp))
    Text("The operational order receipt is separate from these billing documents.")
    if (state.loading) Text("Loading billing documents…")
    state.error?.let {
        Text(it, color = MaterialTheme.colorScheme.error)
        TextButton(onClick = { viewModel.load(orderId) }) { Text("Retry billing") }
    }
    if (!state.loading && state.error == null && state.entries.isEmpty()) Text("No statutory billing documents are available for this order.")
    for (entry in state.entries) {
        val title = billingTypeLabel(entry.type) ?: continue
        val details = entry.documentId?.let(state.documents::get)
        Column(Modifier.padding(vertical = 8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            entry.number?.let { Text(it) }
            if (entry.synthetic && entry.documentId != null) Text("Test document — not valid for tax purposes")
            if (details != null) {
                val issuer = details.frozen.legal.issuer
                Text("Issued ${details.issuedOn} · ${issuer.name ?: issuer.legalName ?: entry.issuer}")
                Text("Recorded document amount: ${details.frozen.totals.gross.formatPrice(details.frozen.legal.currency)}")
                details.frozen.legal.originalDocumentNumber?.let { Text("Original invoice: $it") }
            }
            val id = entry.documentId
            if (id == null) Text("Not issued")
            else TextButton(enabled = !state.downloading, onClick = { viewModel.openPdf(orderId, id) }) {
                Text(if (state.downloading) "Retrieving…" else "View PDF ${entry.number ?: title}")
            }
        }
    }
    state.file?.let { BillingPdfDialog(it, viewModel::closePdf) }
}

@Composable
private fun BillingPdfDialog(file: File, onClose: () -> Unit) {
    val context = LocalContext.current
    var index by remember(file) { mutableIntStateOf(0) }
    var count by remember(file) { mutableIntStateOf(0) }
    var bitmap by remember(file) { mutableStateOf<Bitmap?>(null) }
    var error by remember(file) { mutableStateOf(false) }
    LaunchedEffect(file, index) {
        try {
            val result = withContext(Dispatchers.IO) {
                val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                try {
                    PdfRenderer(descriptor).use { renderer ->
                        renderer.openPage(index).use { page ->
                            val width = 1080
                            val height = (width.toLong() * page.height / page.width).coerceIn(1, 2200).toInt()
                            val image = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                            image.eraseColor(android.graphics.Color.WHITE)
                            page.render(image, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            image to renderer.pageCount
                        }
                    }
                } finally {
                    runCatching { descriptor.close() }
                }
            }
            bitmap = result.first
            count = result.second
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { error = true }
    }
    AlertDialog(onDismissRequest = onClose, title = { Text("Billing PDF") },
        text = {
            Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState())) {
                if (error) Text("Preview unavailable. You can share the verified document with a PDF app.")
                else bitmap?.let { Image(it.asImageBitmap(), contentDescription = "Billing PDF page ${index + 1}", modifier = Modifier.fillMaxWidth()) }
                    ?: Text("Loading page…")
                if (count > 1) Row {
                    TextButton(enabled = index > 0, onClick = { index-- }) { Text("Previous") }
                    Text("${index + 1} / $count")
                    TextButton(enabled = index + 1 < count, onClick = { index++ }) { Text("Next") }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Close") } },
        dismissButton = {
            TextButton(onClick = {
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.billingfiles", file)
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    clipData = ClipData.newUri(context.contentResolver, "Billing PDF", uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(send, "Share or save PDF"))
            }) { Text("Share PDF") }
        })
}
