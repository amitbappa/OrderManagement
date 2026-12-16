package com.thinking.orderapplication.ui.order.details

import androidx.lifecycle.SavedStateHandle
import com.thinking.orderapplication.MainDispatcherRule
import com.thinking.orderapplication.OrderTestAccount
import com.thinking.orderapplication.data.remote.api.OrderApi
import com.thinking.orderapplication.data.remote.dto.BillingMetadataDto
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.security.MessageDigest
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import okhttp3.Headers.Companion.headersOf
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class)
class OrderBillingViewModelTest {
    @get:Rule val dispatcher = MainDispatcherRule()
    @get:Rule val folder = TemporaryFolder()
    private val account = OrderTestAccount()
    private val api: OrderApi = mockk()
    private val files: OrderBillingFiles = mockk(relaxed = true)
    private val entry = BillingMetadataDto(6, "MERCHANDISE_INVOICE", "ISSUED", "SELLER", 7, "INV-7", true)
    private val bytes = "%PDF-fixture".encodeToByteArray()

    @Test fun `view permission and file state are retired on logout`() = runTest {
        val file = folder.newFile("fixture.pdf")
        initialize()
        every { files.create(7) } returns file
        coEvery { api.getBillingPdf(42, 7, account.generation) } returns body()
        val viewModel = viewModel()
        runCurrent()
        viewModel.openPdf(42, 7)
        assertEquals(file, viewModel.state.first { it.file != null }.file)
        assertTrue(file.readBytes().contentEquals(bytes))
        account.replace(null)
        viewModel.sharePdf(file) { error("Retired chooser was launched") }
        runCurrent()
        assertEquals(BillingUiState(), viewModel.state.value)
        verify(exactly = 0) { files.share(file) }
    }

    @Test fun `late download is retired after same bearer replacement`() = runTest {
        val file = folder.newFile("late.pdf")
        val requested = CompletableDeferred<Unit>()
        val finished = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        initialize()
        every { files.create(7) } returns file
        every { files.retire(file) } answers { file.delete(); finished.complete(Unit); Unit }
        coEvery { api.getBillingPdf(42, 7, account.generation) } coAnswers {
            requested.complete(Unit)
            withContext(NonCancellable) { release.await() }
            body()
        }
        val viewModel = viewModel()
        runCurrent()
        viewModel.openPdf(42, 7)
        requested.await()
        account.replace(account.bearer)
        release.complete(Unit)
        finished.await()
        assertFalse(file.exists())
        assertEquals(BillingUiState(), viewModel.state.value)
    }

    private fun initialize() {
        coEvery { api.getBillingDocuments(42, account.generation) } returns Response.success(listOf(entry))
        coEvery { api.getBillingDocument(42, 7, account.generation) } returns Response.error(404, "".toResponseBody())
    }

    private fun viewModel() = OrderBillingViewModel(api, files, SavedStateHandle(mapOf("orderId" to 42L)), account, account.registry).also { it.load(42) }

    private fun body(): Response<okhttp3.ResponseBody> {
        val sha = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it.toInt() and 0xff) }
        return Response.success(bytes.toResponseBody("application/pdf".toMediaType()), headersOf("X-Document-SHA256", sha))
    }
}
