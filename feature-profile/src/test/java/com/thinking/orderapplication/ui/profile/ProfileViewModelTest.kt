package com.thinking.orderapplication.ui.profile

import com.thinking.orderapplication.MainDispatcherRule
import com.thinking.orderapplication.domain.model.UserProfile
import com.thinking.orderapplication.domain.repository.ProfileRepository
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.auth.AccountLocalStateReset
import com.thinking.orderapplication.domain.auth.clearAccountState
import io.mockk.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.*
import org.junit.Assert.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {
    @get:Rule val rule = MainDispatcherRule()
    private val repository: ProfileRepository = mockk()
    private val reset: AccountLocalStateReset = mockk(relaxed = true)

    @Before fun setup() { every { repository.profile } returns MutableStateFlow(null) }

    @Test fun `profile loading success error refresh and retry`() = runTest {
        coEvery { repository.getProfile() } returnsMany listOf(ApiResult.Error("Network"), ApiResult.Success(profile()))
        val vm = ProfileViewModel(repository, reset); rule.testDispatcher.scheduler.advanceUntilIdle(); assertEquals("Network", vm.uiState.value.errorMessage)
        vm.loadProfile(true); Assert.assertTrue(vm.uiState.value.isRefreshing); rule.testDispatcher.scheduler.advanceUntilIdle(); assertEquals(profile(), vm.uiState.value.profile)
    }

    @Test fun `validation prevents save and update preserves input on conflict`() = runTest {
        coEvery { repository.getProfile() } returns ApiResult.Success(profile())
        coEvery { repository.updateProfile(any(), any(), any()) } returns ApiResult.Error("Email is already in use", 409)
        val vm = ProfileViewModel(repository, reset); rule.testDispatcher.scheduler.advanceUntilIdle(); vm.startEditing(); vm.updateEmail("bad"); vm.saveProfile(); assertEquals("Email should be valid.", vm.uiState.value.emailError); coVerify(exactly = 0) { repository.updateProfile(any(), any(), any()) }
        vm.updateEmail("new@example.com"); vm.saveProfile(); rule.testDispatcher.scheduler.advanceUntilIdle(); assertEquals("Email is already in use", vm.uiState.value.errorMessage); assertEquals("new@example.com", vm.uiState.value.email)
    }

    @Test fun `successful profile update closes editor`() = runTest {
        coEvery { repository.getProfile() } returns ApiResult.Success(profile())
        coEvery { repository.updateProfile("New Name", "a@b.com", "9999999999") } returns ApiResult.Success(profile().copy(name = "New Name"))
        val vm = ProfileViewModel(repository, reset); rule.testDispatcher.scheduler.advanceUntilIdle(); vm.startEditing(); vm.updateName("New Name"); vm.saveProfile(); rule.testDispatcher.scheduler.advanceUntilIdle(); Assert.assertFalse(vm.uiState.value.isEditing); assertEquals("Profile updated.", vm.uiState.value.successMessage)
    }

    @Test fun `deletion validates password prevents duplicates and resets all local account state`() = runTest {
        coEvery { repository.getProfile() } returns ApiResult.Success(profile())
        coEvery { repository.deleteAccount("correct") } coAnswers { kotlinx.coroutines.delay(10); ApiResult.Success(Unit) }
        val vm = ProfileViewModel(repository, reset); rule.testDispatcher.scheduler.advanceUntilIdle()
        vm.beginAccountDeletion(); vm.deleteAccount(""); assertEquals("Current password is required.", vm.uiState.value.deletionError)
        vm.deleteAccount("correct"); vm.deleteAccount("correct")
        rule.testDispatcher.scheduler.advanceUntilIdle()
        coVerify(exactly = 1) { repository.deleteAccount("correct") }
        coVerify(exactly = 1) { reset.clearAccountState() }
        assertEquals(AccountDeletionUiState.Success, vm.uiState.value.deletionState)
    }

    @Test fun `wrong password returns to confirmation without resetting local state`() = runTest {
        coEvery { repository.getProfile() } returns ApiResult.Success(profile())
        coEvery { repository.deleteAccount("wrong") } returns ApiResult.Error("Current password is incorrect.", 400)
        val vm = ProfileViewModel(repository, reset); rule.testDispatcher.scheduler.advanceUntilIdle()
        vm.beginAccountDeletion(); vm.deleteAccount("wrong"); rule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(AccountDeletionUiState.Confirming, vm.uiState.value.deletionState)
        assertEquals("Current password is incorrect.", vm.uiState.value.deletionError)
        coVerify(exactly = 0) { reset.clearAccountState() }
    }

    private fun profile() = UserProfile(2, "Amit", "a@b.com", "9999999999", "USER", null, null)
}
