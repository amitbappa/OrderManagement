package com.thinking.orderapplication.ui.auth.login

import com.thinking.orderapplication.MainDispatcherRule
import com.thinking.orderapplication.domain.repository.AuthRepository
import com.thinking.orderapplication.domain.common.ApiResult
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
class LoginViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repository: AuthRepository
    private lateinit var viewModel: LoginViewModel

    @Before
    fun setUp() {
        repository = mockk(relaxed = true)
        viewModel = LoginViewModel(repository)
    }

    @Test
    fun `initial state is signed out and idle`() {
        assertFalse(viewModel.uiState.value.isAuthenticated)
        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(null, viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `invalid fields do not call repository`() = runTest {
        viewModel.onEmailChanged("not-an-email")
        viewModel.login()

        assertEquals("Enter a valid email address", viewModel.uiState.value.emailError)
        assertEquals("Password is required", viewModel.uiState.value.passwordError)
        coVerify(exactly = 0) { repository.login(any(), any()) }
    }

    @Test
    fun `successful login updates authenticated state`() = runTest {
        coEvery { repository.login("customer@example.com", "secret123") } returns
            ApiResult.Success(Unit)
        viewModel.onEmailChanged("customer@example.com")
        viewModel.onPasswordChanged("secret123")

        viewModel.login()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isAuthenticated)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `login error is shown and loading ends`() = runTest {
        coEvery { repository.login(any(), any()) } returns
            ApiResult.Error("Something went wrong", 500)
        viewModel.onEmailChanged("customer@example.com")
        viewModel.onPasswordChanged("wrong-password")

        viewModel.login()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Something went wrong", viewModel.uiState.value.errorMessage)
        assertFalse(viewModel.uiState.value.isLoading)
        assertFalse(viewModel.uiState.value.isAuthenticated)
    }
}
