package com.thinking.orderapplication.ui.order.details

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.data.remote.api.OrderApi
import com.thinking.orderapplication.data.remote.dto.BillingDocumentDto
import com.thinking.orderapplication.data.remote.dto.BillingMetadataDto
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.Response
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import javax.inject.Inject

internal fun billingTypeLabel(type: String): String? = when (type) {
    "MERCHANDISE_INVOICE" -> "Merchandise invoice"
    "BILL_OF_SUPPLY" -> "Bill of supply"
    "PLATFORM_SERVICE_INVOICE" -> "Platform service invoice"
    "DELIVERY_SERVICE_INVOICE" -> "Delivery service invoice"
    "CREDIT_NOTE" -> "Credit note"
    else -> null
}

data class BillingUiState(
    val loading: Boolean = true,
    val entries: List<BillingMetadataDto> = emptyList(),
    val documents: Map<Long, BillingDocumentDto> = emptyMap(),
    val downloading: Boolean = false,
    val file: File? = null,
    val error: String? = null,
)

@HiltViewModel
class OrderBillingViewModel @Inject constructor(
    private val api: OrderApi,
    @ApplicationContext private val context: Context,
) : ViewModel() {
    private val mutable = MutableStateFlow(BillingUiState())
    val state = mutable.asStateFlow()
    private var activeOrder: Long? = null
    private var loadJob: kotlinx.coroutines.Job? = null
    private var fileJob: kotlinx.coroutines.Job? = null

    fun load(orderId: Long) {
        if (activeOrder != orderId) {
            fileJob?.cancel()
            mutable.value = BillingUiState()
        }
        activeOrder = orderId
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            mutable.update { it.copy(loading = true, error = null) }
            try {
                val entries = api.getBillingDocuments(orderId).requireBody().filter { billingTypeLabel(it.type) != null }
                mutable.update { it.copy(loading = false, entries = entries, documents = emptyMap()) }
                for (entry in entries) {
                    val id = entry.documentId ?: continue
                    val doc = api.getBillingDocument(orderId, id).requireBody()
                    if (doc.metadata.documentId == id && doc.metadata.type == entry.type) {
                        mutable.update { it.copy(documents = it.documents + (id to doc)) }
                    }
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { mutable.update { it.copy(loading = false, error = if (e is BillingFailure) e.message else "Billing is temporarily unavailable. Retry.") } }
        }
    }

    fun openPdf(orderId: Long, docId: Long) {
        if (activeOrder != orderId || mutable.value.downloading || mutable.value.entries.none { it.documentId == docId }) return
        fileJob = viewModelScope.launch {
            mutable.update { it.copy(downloading = true, file = null, error = null) }
            try {
                val file = withContext(Dispatchers.IO) { download(orderId, docId) }
                mutable.update { it.copy(file = file, downloading = false) }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                mutable.update { it.copy(error = if (e is BillingFailure) e.message else "PDF unavailable. Tap View PDF to retry.", downloading = false) }
            }
        }
    }

    fun closePdf() { mutable.update { it.copy(file = null) } }

    private suspend fun download(orderId: Long, docId: Long): File {
        val response = api.getBillingPdf(orderId, docId)
        val encoded = response.requireBody()
        encoded.use { body ->
            val expected = response.headers()["X-Document-SHA256"]
            if (body.contentType()?.toString()?.substringBefore(';') != "application/pdf" || expected?.matches(Regex("[a-f0-9]{64}")) != true) {
                throw BillingFailure("The server did not return an authenticated PDF.")
            }
            val directory = File(context.cacheDir, "billing-pdfs")
            if (!directory.mkdirs() && !directory.isDirectory) throw IOException("Cache unavailable")
            directory.listFiles()?.filter { it.lastModified() < System.currentTimeMillis() - 86_400_000 }?.forEach { it.delete() }
            val file = File.createTempFile("billing-$docId-", ".pdf", directory)
            var complete = false
            try {
                val digest = MessageDigest.getInstance("SHA-256")
                val source = body.byteStream()
                file.outputStream().use { dest ->
                    val bytes = ByteArray(8192)
                    var size = 0
                    while (true) {
                        val count = source.read(bytes)
                        if (count < 0) break
                        size += count
                        if (size > 20 * 1024 * 1024) throw BillingFailure("The PDF exceeds the viewing limit.")
                        digest.update(bytes, 0, count)
                        dest.write(bytes, 0, count)
                    }
                }
                val actual = digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
                val signature = java.io.DataInputStream(file.inputStream()).use { input ->
                    ByteArray(5).also(input::readFully).decodeToString()
                }
                if (actual != expected || signature != "%PDF-") throw BillingFailure("Document integrity check failed. Retry.")
                complete = true
                return file
            } finally { if (!complete) file.delete() }
        }
    }

    private class BillingFailure(message: String) : IOException(message)
    private fun <T> Response<T>.requireBody(): T {
        if (isSuccessful) return body() ?: throw BillingFailure("The billing response was empty.")
        errorBody()?.close()
        throw BillingFailure(when (code()) {
            401 -> "Your session expired. Sign in again to continue."
            403, 404 -> "This billing document is unavailable to your account."
            503 -> "The issued PDF is temporarily unavailable. Retry without changing your order."
            else -> "Billing is temporarily unavailable. Retry."
        })
    }
}
