package com.thinking.orderapplication.ui.address

import com.thinking.orderapplication.MainDispatcherRule
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.Address
import com.thinking.orderapplication.domain.repository.AddressRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AddressRetryTest {
    @get:Rule val dispatcher = MainDispatcherRule()
    private val repository = mockk<AddressRepository>()
    private val addresses = MutableStateFlow<List<Address>>(emptyList())

    @Before fun setUp() {
        every { repository.addresses } returns addresses
    }

    @Test fun `initial success retains server default and does not refetch on Home Retry`() = runTest {
        val serverAddresses = listOf(address(1, false), address(2, true))
        coEvery { repository.getAddresses() } coAnswers { publish(serverAddresses) }
        val vm = AddressListViewModel(repository)
        runCurrent()

        assertEquals(2L, vm.uiState.value.addresses.single { it.isDefault }.id)
        assertFalse(vm.uiState.value.isLoading)
        vm.retryFailedLoad()
        vm.retryFailedLoad()
        runCurrent()

        assertEquals(serverAddresses, vm.uiState.value.addresses)
        coVerify(exactly = 1) { repository.getAddresses() }
        coVerify(exactly = 0) { repository.setDefault(any()) }
    }

    @Test fun `failed first load retries and publishes recovered addresses`() = runTest {
        val recovered = listOf(address(2, true))
        coEvery { repository.getAddresses() } returns ApiResult.Error("Offline") andThenAnswer { publish(recovered) }
        val vm = AddressListViewModel(repository)
        runCurrent()
        assertEquals("Offline", vm.uiState.value.errorMessage)
        assertFalse(vm.uiState.value.isLoading)
        assertTrue(vm.uiState.value.addresses.isEmpty())

        vm.retryFailedLoad()
        assertTrue(vm.uiState.value.isLoading)
        assertNull(vm.uiState.value.errorMessage)
        runCurrent()

        assertEquals(recovered, vm.uiState.value.addresses)
        assertFalse(vm.uiState.value.isLoading)
        assertNull(vm.uiState.value.errorMessage)
        coVerify(exactly = 2) { repository.getAddresses() }
    }

    @Test fun `repeated Retry and explicit reload share one in flight address request`() = runTest {
        val pending = CompletableDeferred<ApiResult<List<Address>>>()
        coEvery { repository.getAddresses() } returns ApiResult.Error("Offline")
        val vm = AddressListViewModel(repository)
        runCurrent()
        coEvery { repository.getAddresses() } coAnswers { pending.await() }

        vm.retryFailedLoad()
        vm.retryFailedLoad()
        vm.loadAddresses(refresh = true)
        runCurrent()
        vm.retryFailedLoad()
        runCurrent()
        assertTrue(vm.uiState.value.isLoading)
        coVerify(exactly = 2) { repository.getAddresses() }

        pending.complete(publish(listOf(address(2, true))))
        runCurrent()
        vm.retryFailedLoad()
        runCurrent()
        coVerify(exactly = 2) { repository.getAddresses() }
        assertEquals(2L, vm.uiState.value.addresses.single().id)
    }

    @Test fun `Retry during initial loading does not duplicate the initial read`() = runTest {
        val pending = CompletableDeferred<ApiResult<List<Address>>>()
        coEvery { repository.getAddresses() } coAnswers { pending.await() }
        val vm = AddressListViewModel(repository)
        vm.retryFailedLoad()
        vm.loadAddresses()
        runCurrent()
        coVerify(exactly = 1) { repository.getAddresses() }
        pending.complete(ApiResult.Success(emptyList()))
        runCurrent()
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test fun `failed refresh preserves default address then successful Retry replaces stale text`() = runTest {
        val previous = address(2, true)
        val refreshed = previous.copy(addressLine1 = "Updated delivery street")
        addresses.value = listOf(previous)
        coEvery { repository.getAddresses() } returns ApiResult.Success(listOf(previous)) andThen ApiResult.Error("Offline") andThenAnswer {
            publish(listOf(refreshed))
        }
        val vm = AddressListViewModel(repository)
        runCurrent()
        vm.loadAddresses(refresh = true)
        runCurrent()
        assertEquals(previous, vm.uiState.value.addresses.single())
        assertEquals("Offline", vm.uiState.value.errorMessage)

        vm.retryFailedLoad()
        assertEquals(previous, vm.uiState.value.addresses.single())
        runCurrent()
        assertEquals(refreshed, vm.uiState.value.addresses.single())
        assertTrue(vm.uiState.value.addresses.single().isDefault)
        assertEquals(previous.latitude, vm.uiState.value.addresses.single().latitude)
        assertEquals(previous.longitude, vm.uiState.value.addresses.single().longitude)
        coVerify(exactly = 0) { repository.setDefault(any()) }
    }

    @Test fun `failed Retry remains retryable until a later successful response`() = runTest {
        coEvery { repository.getAddresses() } returns ApiResult.Error("Offline") andThen ApiResult.Error("Still offline") andThenAnswer {
            publish(listOf(address(2, true)))
        }
        val vm = AddressListViewModel(repository)
        runCurrent()
        vm.retryFailedLoad()
        runCurrent()
        assertEquals("Still offline", vm.uiState.value.errorMessage)
        vm.retryFailedLoad()
        runCurrent()
        assertNull(vm.uiState.value.errorMessage)
        assertEquals(2L, vm.uiState.value.addresses.single().id)
        coVerify(exactly = 3) { repository.getAddresses() }
    }

    @Test fun `successful empty address list does not retry as a failure`() = runTest {
        coEvery { repository.getAddresses() } returns ApiResult.Success(emptyList())
        val vm = AddressListViewModel(repository)
        runCurrent()
        vm.retryFailedLoad()
        runCurrent()
        coVerify(exactly = 1) { repository.getAddresses() }
        assertTrue(vm.uiState.value.addresses.isEmpty())
        assertNull(vm.uiState.value.errorMessage)
    }

    @Test fun `address mutation error is not treated as a failed address read`() = runTest {
        coEvery { repository.getAddresses() } coAnswers { publish(listOf(address(2, true))) }
        coEvery { repository.setDefault(2) } returns ApiResult.Error("Default update failed")
        val vm = AddressListViewModel(repository)
        runCurrent()
        vm.setDefault(2)
        runCurrent()
        vm.retryFailedLoad()
        runCurrent()
        assertEquals("Default update failed", vm.uiState.value.errorMessage)
        coVerify(exactly = 1) { repository.getAddresses() }
    }

    @Test fun `a delayed result cannot restore Home delivery context after cache teardown`() = runTest {
        val oldAddress = address(2, true)
        val pending = CompletableDeferred<ApiResult<List<Address>>>()
        coEvery { repository.getAddresses() } coAnswers { publish(listOf(oldAddress)) }
        val vm = AddressListViewModel(repository)
        runCurrent()
        assertEquals(oldAddress, vm.uiState.value.addresses.single())
        vm.requestDelete(oldAddress)

        coEvery { repository.getAddresses() } coAnswers { pending.await() }
        vm.loadAddresses(refresh = true)
        runCurrent()
        addresses.value = emptyList()
        pending.complete(ApiResult.Success(listOf(oldAddress)))
        runCurrent()

        assertTrue(vm.uiState.value.addresses.isEmpty())
        assertFalse(vm.uiState.value.isRefreshing)
        assertNull(vm.uiState.value.pendingDelete)
    }

    private fun publish(list: List<Address>): ApiResult<List<Address>> {
        addresses.value = list
        return ApiResult.Success(list)
    }

    private fun address(id: Long, default: Boolean) = Address(
        id, "QA customer", "0000000000", "Delivery street $id", null, "QA City", "QA State",
        "000000", "India", "HOME", default, null, null, latitude = 12.0, longitude = 77.0,
    )
}
