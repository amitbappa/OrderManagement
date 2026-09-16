package com.thinking.orderapplication.ui.order.details

import androidx.lifecycle.SavedStateHandle
import com.thinking.orderapplication.MainDispatcherRule
import com.thinking.orderapplication.domain.model.SupportIssueType
import com.thinking.orderapplication.domain.repository.SupportRepository
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class OrderChildViewModelTest {
    @get:Rule val dispatcher = MainDispatcherRule()
    private val support: SupportRepository = mockk(relaxed = true)

    @Test fun `issue draft survives destination recreation without creating a case`() {
        val savedState = SavedStateHandle(mapOf("orderId" to 42L))
        val first = IssueDraftViewModel(support, savedState)
        first.selectType(SupportIssueType.DAMAGED_ITEM)
        first.selectItem(9)
        first.updateDescription("Packaging was torn")
        first.updateRequestedAmount("125.50")

        val restored = IssueDraftViewModel(support, savedState)

        assertEquals(SupportIssueType.DAMAGED_ITEM, restored.state.value.type)
        assertEquals(9L, restored.state.value.itemId)
        assertEquals("Packaging was torn", restored.state.value.description)
        assertEquals("125.50", restored.state.value.requestedAmount)
    }
}
