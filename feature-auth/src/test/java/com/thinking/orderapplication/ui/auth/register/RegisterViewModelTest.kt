package com.thinking.orderapplication.ui.auth.register

import com.thinking.orderapplication.MainDispatcherRule
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.UserProfile
import com.thinking.orderapplication.domain.repository.AuthRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RegisterViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repository: AuthRepository
    private lateinit var viewModel: RegisterViewModel

    @Before
    fun setUp() {
        repository = mockk(relaxed = true)
        viewModel = RegisterViewModel(repository)
    }

    @Test
    fun `backend validation rules are represented`() = runTest {
        viewModel.onNameChanged(" ")
        viewModel.onPhoneChanged("123")
        viewModel.onEmailChanged("invalid")
        viewModel.onPasswordChanged("123")

        viewModel.register()

        val state = viewModel.uiState.value
        assertEquals("Name is required", state.nameError)
        assertEquals("Phone number must be between 10 and 15 digits", state.phoneError)
        assertEquals("Enter a valid email address", state.emailError)
        assertEquals("Password must have at least 6 characters", state.passwordError)
        coVerify(exactly = 0) { repository.register(any(), any(), any(), any()) }
    }

    @Test
    fun `successful registration updates completion state`() = runTest {
        val profile = UserProfile(
            id = 1,
            name = "Test Customer",
            phone = "9876543210",
            email = "customer@example.com",
            role = "USER",
            createdAt = "2026-07-30T20:30:00",
            updatedAt = null,
        )
        coEvery { repository.register(any(), any(), any(), any()) } returns
            ApiResult.Success(profile)
        fillValidForm()

        viewModel.register()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isRegistered)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `duplicate user error is shown`() = runTest {
        coEvery { repository.register(any(), any(), any(), any()) } returns
            ApiResult.Error("Email already registered", 409)
        fillValidForm()

        viewModel.register()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Email already registered", viewModel.uiState.value.errorMessage)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    private fun fillValidForm() {
        viewModel.onNameChanged("Test Customer")
        viewModel.onPhoneChanged("9876543210")
        viewModel.onEmailChanged("customer@example.com")
        viewModel.onPasswordChanged("secret123")
    }
}
