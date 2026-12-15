package com.thinking.orderapplication.ui.address

import androidx.lifecycle.SavedStateHandle
import com.thinking.orderapplication.MainDispatcherRule
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.Address
import com.thinking.orderapplication.domain.repository.AddressRepository
import io.mockk.*
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.*
import org.junit.Assert.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class AddressViewModelTest {
    @get:Rule val rule = MainDispatcherRule()
    private val repository: AddressRepository = mockk()
    private val flow = MutableStateFlow<List<Address>>(emptyList())
    @Before fun setup() { every { repository.addresses } returns flow }

    @Test fun `list loads empty success error and retry`() = runTest {
        coEvery { repository.getAddresses() } returns ApiResult.Error("Network") andThenAnswer {
            flow.value = listOf(address())
            ApiResult.Success(flow.value)
        }
        val vm = AddressListViewModel(repository); rule.testDispatcher.scheduler.advanceUntilIdle(); assertEquals("Network", vm.uiState.value.errorMessage)
        vm.loadAddresses(); rule.testDispatcher.scheduler.advanceUntilIdle(); assertEquals(listOf(address()), vm.uiState.value.addresses)
    }

    @Test fun `delete prevents duplicates and last deletion becomes empty`() = runTest {
        flow.value = listOf(address()); coEvery { repository.getAddresses() } returns ApiResult.Success(flow.value)
        val release = CompletableDeferred<Unit>(); coEvery { repository.deleteAddress(3) } coAnswers { release.await(); flow.value = emptyList(); ApiResult.Success(Unit) }
        val vm = AddressListViewModel(repository); rule.testDispatcher.scheduler.advanceUntilIdle(); vm.requestDelete(address()); vm.confirmDelete(); vm.confirmDelete(); runCurrent(); coVerify(exactly = 1) { repository.deleteAddress(3) }; release.complete(Unit); rule.testDispatcher.scheduler.advanceUntilIdle(); Assert.assertTrue(vm.uiState.value.addresses.isEmpty())
    }

    @Test fun `editor validates and creates with backend fields`() = runTest {
        val vm = AddressEditorViewModel(SavedStateHandle(mapOf("addressId" to -1L)), repository); vm.save(); assertEquals("Full name is required.", vm.uiState.value.validationError)
        fill(vm); coEvery { repository.createAddress(any()) } returns ApiResult.Success(address()); coEvery { repository.getAddress(3) } returns ApiResult.Success(address()); vm.save(); rule.testDispatcher.scheduler.advanceUntilIdle(); assertEquals(address(), vm.uiState.value.savedAddress)
    }

    @Test fun `captured location is saved with editable address text`() = runTest {
        val vm = AddressEditorViewModel(SavedStateHandle(mapOf("addressId" to -1L)), repository)
        fill(vm)
        vm.beginLocationCapture()
        Assert.assertTrue(vm.uiState.value.isLocating)
        vm.setLocation(12.9715987, 77.594566)
        Assert.assertFalse(vm.uiState.value.isLocating)
        vm.update("line1", "Updated Street")
        val captured = slot<com.thinking.orderapplication.domain.model.AddressInput>()
        val saved = address().copy(latitude = 12.9715987, longitude = 77.594566)
        coEvery { repository.createAddress(capture(captured)) } returns ApiResult.Success(saved)
        coEvery { repository.getAddress(3) } returns ApiResult.Success(saved)
        vm.save()
        rule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(12.9715987, captured.captured.latitude)
        assertEquals(77.594566, captured.captured.longitude)
        assertEquals("Updated Street", captured.captured.addressLine1)
        Assert.assertTrue(vm.uiState.value.coordinatesPersisted)
        assertEquals(saved, vm.uiState.value.savedAddress)
    }

    @Test fun `address cannot save while one-time GPS capture is pending`() = runTest {
        val vm = AddressEditorViewModel(SavedStateHandle(mapOf("addressId" to -1L)), repository)
        fill(vm)
        vm.beginLocationCapture()
        vm.save()
        rule.testDispatcher.scheduler.advanceUntilIdle()
        coVerify(exactly = 0) { repository.createAddress(any()) }
        vm.locationUnavailable("Location timed out")
        coEvery { repository.createAddress(any()) } returns ApiResult.Success(address())
        coEvery { repository.getAddress(3) } returns ApiResult.Success(address())
        vm.save()
        rule.testDispatcher.scheduler.advanceUntilIdle()
        coVerify(exactly = 1) { repository.createAddress(any()) }
    }

    @Test fun `editing address retains coordinates until a new fix replaces both`() = runTest {
        val original = address().copy(latitude = 12.9715987, longitude = 77.594566)
        coEvery { repository.getAddress(3) } returns ApiResult.Success(original)
        val captured = mutableListOf<com.thinking.orderapplication.domain.model.AddressInput>()
        coEvery { repository.updateAddress(3, capture(captured)) } returns ApiResult.Success(original)
        coEvery { repository.getAddress(3) } returnsMany listOf(ApiResult.Success(original), ApiResult.Success(original), ApiResult.Success(original), ApiResult.Success(original.copy(latitude = 13.0, longitude = 78.0)))
        val retained = AddressEditorViewModel(SavedStateHandle(mapOf("addressId" to 3L)), repository)
        rule.testDispatcher.scheduler.advanceUntilIdle()
        retained.update("line1", "Updated Street")
        retained.save()
        rule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(12.9715987, captured[0].latitude)
        assertEquals(77.594566, captured[0].longitude)

        val replaced = AddressEditorViewModel(SavedStateHandle(mapOf("addressId" to 3L)), repository)
        rule.testDispatcher.scheduler.advanceUntilIdle()
        replaced.setLocation(13.0, 78.0)
        replaced.save()
        rule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(13.0, captured[1].latitude)
        assertEquals(78.0, captured[1].longitude)
        Assert.assertTrue(replaced.uiState.value.coordinatesPersisted)
    }

    @Test fun `location denial keeps address form usable`() = runTest {
        val vm = AddressEditorViewModel(SavedStateHandle(mapOf("addressId" to -1L)), repository)
        vm.locationUnavailable("Precise location permission was denied")
        fill(vm)
        coEvery { repository.createAddress(any()) } returns ApiResult.Success(address())
        coEvery { repository.getAddress(3) } returns ApiResult.Success(address())
        vm.save()
        rule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(null, vm.uiState.value.latitude)
        assertEquals(address(), vm.uiState.value.savedAddress)
    }

    @Test fun `editor loads owned address updates and reports ownership not found`() = runTest {
        coEvery { repository.getAddress(3) } returnsMany listOf(ApiResult.Success(address()), ApiResult.Success(address().copy(city = "Mumbai"))); coEvery { repository.updateAddress(3, any()) } returns ApiResult.Success(address().copy(city = "Mumbai"))
        val vm = AddressEditorViewModel(SavedStateHandle(mapOf("addressId" to 3L)), repository); rule.testDispatcher.scheduler.advanceUntilIdle(); assertEquals("Amit", vm.uiState.value.fullName); vm.update("city", "Mumbai"); vm.save(); rule.testDispatcher.scheduler.advanceUntilIdle(); assertEquals("Mumbai", vm.uiState.value.savedAddress?.city)
        coEvery { repository.getAddress(99) } returns ApiResult.Error("Address not found", 404); val missing = AddressEditorViewModel(SavedStateHandle(mapOf("addressId" to 99L)), repository); rule.testDispatcher.scheduler.advanceUntilIdle(); assertEquals("Address not found", missing.uiState.value.errorMessage)
    }

    @Test fun `set default refresh result is represented`() = runTest {
        flow.value = listOf(address().copy(isDefault = false)); coEvery { repository.getAddresses() } returns ApiResult.Success(flow.value); coEvery { repository.setDefault(3) } coAnswers { flow.value = listOf(address()); ApiResult.Success(address()) }
        val vm = AddressListViewModel(repository); rule.testDispatcher.scheduler.advanceUntilIdle(); vm.setDefault(3); rule.testDispatcher.scheduler.advanceUntilIdle(); Assert.assertTrue(vm.uiState.value.addresses.single().isDefault)
    }

    @Test fun `delete and default failures preserve confirmed list`() = runTest {
        flow.value = listOf(address())
        coEvery { repository.getAddresses() } returns ApiResult.Success(flow.value)
        coEvery { repository.deleteAddress(3) } returns ApiResult.Error("Delete failed", 500)
        coEvery { repository.setDefault(3) } returns ApiResult.Error("Default failed", 500)
        val vm = AddressListViewModel(repository)
        rule.testDispatcher.scheduler.advanceUntilIdle()

        vm.requestDelete(address())
        vm.confirmDelete()
        rule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(listOf(address()), vm.uiState.value.addresses)
        assertEquals("Delete failed", vm.uiState.value.errorMessage)

        vm.setDefault(3)
        rule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(listOf(address()), vm.uiState.value.addresses)
        assertEquals("Default failed", vm.uiState.value.errorMessage)
    }

    @Test fun `create and update failures never report saved address`() = runTest {
        val create = AddressEditorViewModel(SavedStateHandle(mapOf("addressId" to -1L)), repository)
        fill(create)
        coEvery { repository.createAddress(any()) } returns ApiResult.Error("Create failed", 500)
        create.save()
        rule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(null, create.uiState.value.savedAddress)
        assertEquals("Create failed", create.uiState.value.errorMessage)

        coEvery { repository.getAddress(3) } returns ApiResult.Success(address())
        coEvery { repository.updateAddress(3, any()) } returns ApiResult.Error("Update failed", 500)
        val update = AddressEditorViewModel(SavedStateHandle(mapOf("addressId" to 3L)), repository)
        rule.testDispatcher.scheduler.advanceUntilIdle()
        update.update("city", "Mumbai")
        update.save()
        rule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(null, update.uiState.value.savedAddress)
        assertEquals("Update failed", update.uiState.value.errorMessage)
    }

    @Test fun `backend null coordinates render not added and clear a previous edit state`() = runTest {
        val withCoordinates = address().copy(latitude = 12.9715987, longitude = 77.594566)
        coEvery { repository.getAddress(3) } returnsMany listOf(
            ApiResult.Success(withCoordinates),
            ApiResult.Success(address().copy(latitude = null, longitude = null)),
        )
        val vm = AddressEditorViewModel(SavedStateHandle(mapOf("addressId" to 3L)), repository)
        rule.testDispatcher.scheduler.advanceUntilIdle()
        Assert.assertTrue(vm.uiState.value.coordinatesPersisted)
        assertEquals("✓ Precise location added", preciseLocationStatus(vm.uiState.value))
        vm.setLocation(13.0, 78.0)
        assertEquals("Precise location captured", preciseLocationStatus(vm.uiState.value))
        vm.loadAddress()
        rule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(null, vm.uiState.value.latitude)
        assertEquals(null, vm.uiState.value.longitude)
        Assert.assertFalse(vm.uiState.value.coordinatesPersisted)
        assertEquals("Precise location not added", preciseLocationStatus(vm.uiState.value))
        assertEquals("Use current location", locationActionLabel(vm.uiState.value))
    }

    @Test fun `failed capture on address without coordinates does not show added`() = runTest {
        coEvery { repository.getAddress(3) } returns ApiResult.Success(address())
        val vm = AddressEditorViewModel(SavedStateHandle(mapOf("addressId" to 3L)), repository)
        rule.testDispatcher.scheduler.advanceUntilIdle()
        vm.beginLocationCapture()
        vm.locationUnavailable("Location timed out")
        assertEquals("Precise location not added", preciseLocationStatus(vm.uiState.value))
        Assert.assertFalse(vm.uiState.value.coordinatesPersisted)
    }

    @Test fun `save response without coordinates is not trusted until readback confirms request`() = runTest {
        val requested = address().copy(latitude = 12.9715987, longitude = 77.594566)
        val vm = AddressEditorViewModel(SavedStateHandle(mapOf("addressId" to -1L)), repository)
        fill(vm)
        vm.setLocation(requested.latitude!!, requested.longitude!!)
        coEvery { repository.createAddress(any()) } returns ApiResult.Success(address())
        coEvery { repository.getAddress(3) } returns ApiResult.Success(address())
        vm.save()
        rule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(null, vm.uiState.value.savedAddress)
        Assert.assertFalse(vm.uiState.value.coordinatesPersisted)
        assertEquals("Precise location not confirmed", preciseLocationStatus(vm.uiState.value))
        Assert.assertTrue(vm.uiState.value.errorMessage?.contains("could not be confirmed") == true)
    }

    @Test fun `failed save keeps captured pair as an unsaved draft and reports error`() = runTest {
        val vm = AddressEditorViewModel(SavedStateHandle(mapOf("addressId" to -1L)), repository)
        fill(vm)
        vm.setLocation(12.9715987, 77.594566)
        coEvery { repository.createAddress(any()) } returns ApiResult.Error("Save failed", 500)
        vm.save()
        rule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(12.9715987, vm.uiState.value.latitude)
        assertEquals(77.594566, vm.uiState.value.longitude)
        Assert.assertFalse(vm.uiState.value.coordinatesPersisted)
        assertEquals("Precise location captured", preciseLocationStatus(vm.uiState.value))
        assertEquals("Save failed", vm.uiState.value.errorMessage)
    }

    private fun fill(vm: AddressEditorViewModel) { vm.update("fullName", "Amit"); vm.update("phone", "9999999999"); vm.update("line1", "Street"); vm.update("city", "Pune"); vm.update("state", "MH"); vm.update("postal", "411001"); vm.update("country", "India") }
    private fun address() = Address(3, "Amit", "9999999999", "Street", null, "Pune", "MH", "411001", "India", "HOME", true, null, null)
}
