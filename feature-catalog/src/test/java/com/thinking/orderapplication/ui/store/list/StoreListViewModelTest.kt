package com.thinking.orderapplication.ui.store.list

import com.thinking.orderapplication.MainDispatcherRule
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.model.Store
import com.thinking.orderapplication.domain.model.StoreType
import com.thinking.orderapplication.domain.repository.StoreRepository
import com.thinking.orderapplication.domain.common.ApiResult
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class StoreListViewModelTest {
    @get:Rule val dispatcher = MainDispatcherRule()
    private val repository: StoreRepository = mockk()

    @Test fun `loads stores and retries after failure`() = runTest {
        coEvery { repository.getStores(OrderChannel.MARKET) } returnsMany listOf(
            ApiResult.Error("Offline"), ApiResult.Success(listOf(store())),
        )
        val viewModel = StoreListViewModel(repository)
        dispatcher.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals("Offline", viewModel.uiState.value.errorMessage)

        viewModel.loadStores()
        dispatcher.testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(1L, viewModel.uiState.value.stores.single().id)
    }

    private fun store() = Store(
        1, "MARKET", "Market", StoreType.MARKET, "MARKET", null, null, true, true,
        BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, 10, null, null,
    )
}
