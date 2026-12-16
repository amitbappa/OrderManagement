package com.thinking.orderapplication.ui.order.details

import android.content.Intent
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.data.remote.api.OrderApi
import com.thinking.orderapplication.data.remote.dto.BillingDocumentDto
import com.thinking.orderapplication.data.remote.dto.BillingMetadataDto
import dagger.hilt.android.lifecycle.HiltViewModel
import com.thinking.orderapplication.domain.auth.AccountScopedStateRegistry
import com.thinking.orderapplication.domain.auth.AccountSession
import com.thinking.orderapplication.domain.auth.SessionGeneration
import com.thinking.orderapplication.ui.order.OrderRouteSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import retrofit2.Response
import java.io.File
import java.io.OutputStream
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
    val documentId: Long? = null,
    val error: String? = null,
)

@HiltViewModel
class OrderBillingViewModel @Inject constructor(
    private val api: OrderApi,
    private val files: OrderBillingFiles,
    savedStateHandle: SavedStateHandle,
    accountSession: AccountSession,
    registry: AccountScopedStateRegistry,
) : ViewModel() {
    private val mutable = MutableStateFlow(BillingUiState())
    val state = mutable.asStateFlow()
    private val orderId = checkNotNull(savedStateHandle.get<Long>(OrderDetailsViewModel.ORDER_ID_KEY))
    private val session = OrderRouteSession(viewModelScope, accountSession, registry, savedStateHandle, clear = {
        mutable.value = BillingUiState()
    })
    private var loadJob: Job? = null

    fun load(orderId: Long) {
        if (this.orderId != orderId) return
        loadJob?.cancel()
        loadJob = session.launch { generation ->
            if (!session.publish(generation) { mutable.update { it.copy(loading = true, error = null) } }) return@launch
            try {
                val entries = api.getBillingDocuments(orderId, generation).requireBody().filter { billingTypeLabel(it.type) != null }
                if (!session.publish(generation) {
                        mutable.update {
                            val live = it.documentId != null && entries.any { entry -> entry.documentId == it.documentId }
                            if (!live) it.file?.let(files::retire)
                            it.copy(loading = false, entries = entries, documents = emptyMap(),
                                file = it.file.takeIf { live }, documentId = it.documentId.takeIf { live })
                        }
                    }
                ) return@launch
                for (entry in entries) {
                    val id = entry.documentId ?: continue
                    val doc = api.getBillingDocument(orderId, id, generation).requireBody()
                    if (!session.publish(generation) {
                            if (doc.metadata.documentId == id && doc.metadata.type == entry.type &&
                                doc.metadata.obligationId == entry.obligationId) {
                                mutable.update { it.copy(documents = it.documents + (id to doc)) }
                            }
                        }
                    ) return@launch
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                session.publish(generation) {
                    mutable.update { it.copy(loading = false, error = if (e is BillingFailure) e.message else "Billing is temporarily unavailable. Retry.") }
                }
            }
        }
    }

    fun openPdf(orderId: Long, docId: Long) {
        if (this.orderId != orderId) return
        session.launch { generation ->
            var permitted = false
            if (!session.publish(generation) {
                    permitted = !mutable.value.downloading && mutable.value.entries.any { it.documentId == docId }
                    if (permitted) mutable.update { it.copy(downloading = true, file = null, documentId = null, error = null) }
                } || !permitted
            ) return@launch
            var target: File? = null
            var output: OutputStream? = null
            var opened = false
            try {
                if (!session.publish(generation) {
                        val file = files.create(docId)
                        target = file
                        output = file.outputStream()
                    }
                ) return@launch
                val file = checkNotNull(target)
                withContext(Dispatchers.IO) { download(orderId, docId, generation, checkNotNull(output)) }
                session.publish(generation) {
                    opened = mutable.value.entries.any { it.documentId == docId }
                    mutable.update { it.copy(file = file.takeIf { opened }, documentId = docId.takeIf { opened }, downloading = false) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                session.publish(generation) {
                    mutable.update { it.copy(error = if (e is BillingFailure) e.message else "PDF unavailable. Tap View PDF to retry.", downloading = false) }
                }
            } finally {
                runCatching { output?.close() }
                if (!opened) target?.let(files::retire)
            }
        }
    }

    fun closePdf() {
        session.launch { generation ->
            session.publish(generation) { mutable.update { it.copy(file = null, documentId = null) } }
        }
    }

    fun sharePdf(file: File, launch: (Intent) -> Unit) {
        session.launch { generation ->
            session.publish(generation) {
                val state = mutable.value
                if (state.file == file && file.isFile && state.entries.any { it.documentId == state.documentId }) {
                    launch(files.share(file))
                }
            }
        }
    }

    private suspend fun download(orderId: Long, docId: Long, generation: SessionGeneration, output: OutputStream) {
        val response = api.getBillingPdf(orderId, docId, generation)
        response.requireBody().use { body ->
            val expected = response.headers()["X-Document-SHA256"]
            if (body.contentType()?.toString()?.substringBefore(';') != "application/pdf" || expected?.matches(Regex("[a-f0-9]{64}")) != true) {
                throw BillingFailure("The server did not return an authenticated PDF.")
            }
            val digest = MessageDigest.getInstance("SHA-256")
            val signature = ByteArray(5)
            body.byteStream().use { source ->
                val bytes = ByteArray(8192)
                var size = 0
                while (true) {
                    val count = source.read(bytes)
                    if (count < 0) break
                    if (size < signature.size) bytes.copyInto(signature, size, 0, minOf(count, signature.size - size))
                    size += count
                    if (size > 20 * 1024 * 1024) throw BillingFailure("The PDF exceeds the viewing limit.")
                    digest.update(bytes, 0, count)
                    output.write(bytes, 0, count)
                }
            }
            output.flush()
            val actual = digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
            if (actual != expected || signature.decodeToString() != "%PDF-") throw BillingFailure("Document integrity check failed. Retry.")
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
