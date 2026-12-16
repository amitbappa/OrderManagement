package com.thinking.orderapplication.ui.order.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.MainDispatcherRule
import com.thinking.orderapplication.OrderTestAccount
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.Order
import com.thinking.orderapplication.domain.model.SupportCase
import com.thinking.orderapplication.domain.model.SupportIssueType
import com.thinking.orderapplication.domain.model.SupportRefund
import com.thinking.orderapplication.domain.repository.SupportRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.math.BigDecimal
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OrderChildViewModelTest {
    @get:Rule val dispatcher = MainDispatcherRule()
    private val support: SupportRepository = mockk(relaxed = true)
    private val account = OrderTestAccount()
    private val order = Order(42, "ORDER-42", "CREATED", BigDecimal.TEN, null, emptyList())

    @Test fun `issue draft survives destination recreation without creating a case`() = runTest {
        val savedState = SavedStateHandle(mapOf("orderId" to 42L))
        val first = draft(savedState)
        first.selectType(SupportIssueType.DAMAGED_ITEM)
        first.selectItem(9)
        first.updateDescription("Packaging was torn")
        first.updateRequestedAmount("125.50")
        runCurrent()
        first.viewModelScope.cancel()
        val restored = draft(savedState)
        runCurrent()

        assertEquals(SupportIssueType.DAMAGED_ITEM, restored.state.value.type)
        assertEquals(9L, restored.state.value.itemId)
        assertEquals("Packaging was torn", restored.state.value.description)
        assertEquals("125.50", restored.state.value.requestedAmount)
        coVerify(exactly = 0) { support.create(any(), any(), any(), any(), any()) }
    }

    @Test fun `late submission cannot navigate after account replacement or route disposal`() = runTest {
        for (dispose in listOf(false, true)) {
            val gate = CompletableDeferred<Unit>()
            coEvery { support.create(42, SupportIssueType.OTHER, null, "Need help", null) } coAnswers {
                withContext(NonCancellable) { gate.await() }
                ApiResult.Success(issue(45, 42))
            }
            val viewModel = draft()
            viewModel.selectType(SupportIssueType.OTHER)
            viewModel.updateDescription("Need help")
            runCurrent()
            viewModel.submit(order)
            runCurrent()
            if (dispose) viewModel.viewModelScope.cancel() else account.replace()
            gate.complete(Unit)
            runCurrent()
            assertNull(viewModel.state.value.createdIssueId)
        }
        coVerify(exactly = 2) { support.create(42, SupportIssueType.OTHER, null, "Need help", null) }
    }

    @Test fun `current submission navigates once and wrong order response is refused`() = runTest {
        coEvery { support.create(42, SupportIssueType.OTHER, null, "Need help", null) } returnsMany listOf(
            ApiResult.Success(issue(45, 20)), ApiResult.Success(issue(45, 42)),
        )
        val viewModel = draft()
        viewModel.selectType(SupportIssueType.OTHER)
        viewModel.updateDescription("Need help")
        runCurrent()
        viewModel.submit(order.copy(id = 20))
        viewModel.submit(order)
        runCurrent()
        assertNull(viewModel.state.value.createdIssueId)
        viewModel.submit(order)
        runCurrent()
        val events = mutableListOf<Long>()
        viewModel.navigateCreatedIssue(events::add)
        viewModel.navigateCreatedIssue(events::add)
        assertEquals(listOf(45L), events)
    }

    @Test fun `refund pagination requires the related order and issue`() = runTest {
        val refund = mockk<SupportRefund> { every { id } returns 81 }
        val firstPage = listOf(issue(44, 21, listOf(refund))) + (1L..49L).map { issue(it, 21) }
        coEvery { support.mine(0, 50) } returns ApiResult.Success(firstPage)
        coEvery { support.mine(1, 50) } returns ApiResult.Success(listOf(issue(45, 42, listOf(refund))))
        val viewModel = RefundDetailsViewModel(support, SavedStateHandle(mapOf(
            "refundId" to 81L, SUPPORT_ORDER_ID to 42L, REFUND_ISSUE_ID to 45L,
        )), account, account.registry)
        runCurrent()
        assertEquals(45L, viewModel.state.value.issue?.id)
        assertEquals(refund, viewModel.state.value.refund)
    }

    @Test fun `logout stops obsolete refund pagination and rejects delayed page errors`() = runTest {
        val gate = CompletableDeferred<Unit>()
        coEvery { support.mine(0, 50) } coAnswers {
            withContext(NonCancellable) { gate.await() }
            ApiResult.Error("Old history error", 503)
        }
        val viewModel = RefundDetailsViewModel(support, SavedStateHandle(mapOf("refundId" to 81L)), account, account.registry)
        runCurrent()
        account.replace(null)
        gate.complete(Unit)
        runCurrent()
        assertEquals(RefundDetailsUiState(), viewModel.state.value)
        coVerify(exactly = 0) { support.mine(1, 50) }
    }

    private fun draft(savedState: SavedStateHandle = SavedStateHandle(mapOf("orderId" to 42L))) =
        IssueDraftViewModel(support, savedState, account, account.registry)

    private fun issue(id: Long, orderId: Long, refunds: List<SupportRefund> = emptyList()): SupportCase = mockk {
        every { this@mockk.id } returns id
        every { this@mockk.orderId } returns orderId
        every { this@mockk.refunds } returns refunds
    }
}
