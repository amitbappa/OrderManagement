package com.thinking.orderapplication.ui.navigation

import com.thinking.orderapplication.MainDispatcherRule
import com.thinking.orderapplication.data.local.TokenStorage
import com.thinking.orderapplication.data.remote.interceptor.AuthInterceptor
import com.thinking.orderapplication.domain.auth.AccountLocalStateReset
import com.thinking.orderapplication.domain.repository.AuthRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SessionViewModelTest {
    @get:Rule val dispatcherRule = MainDispatcherRule()

    @Test fun `token presence selects authenticated and signed out root destinations`() = runTest {
        val storage = FakeTokenStorage("abc123")
        val vm = SessionViewModel(storage, mockk(relaxed = true))
        val collection = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.sessionState.collect {}
        }
        advanceUntilIdle()
        assertEquals(SessionState.SignedIn, vm.sessionState.value)
        assertEquals(AppRoute.STORES, vm.sessionState.value.rootDestination())

        storage.clearToken()
        advanceUntilIdle()
        assertEquals(SessionState.SignedOut, vm.sessionState.value)
        assertEquals(AppRoute.LOGIN, vm.sessionState.value.rootDestination())
        collection.cancel()
    }

    @Test fun `manual logout clears token and signs root out`() = runTest {
        val storage = FakeTokenStorage("abc123")
        val auth = mockk<AuthRepository>()
        coEvery { auth.logout() } coAnswers { storage.clearToken() }
        val vm = SessionViewModel(storage, auth)
        val collection = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.sessionState.collect {}
        }
        advanceUntilIdle()
        assertEquals(SessionState.SignedIn, vm.sessionState.value)

        vm.logout()
        advanceUntilIdle()

        assertEquals(null, storage.value)
        assertEquals(SessionState.SignedOut, vm.sessionState.value)
        collection.cancel()
    }

    @Test fun `real HTTP 401 interceptor path signs root out`() = runTest {
        val storage = FakeTokenStorage("abc123")
        val vm = SessionViewModel(storage, mockk(relaxed = true))
        val collection = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.sessionState.collect {}
        }
        advanceUntilIdle()
        assertEquals(SessionState.SignedIn, vm.sessionState.value)
        val server = MockWebServer()
        server.start()
        try {
            server.enqueue(MockResponse().setResponseCode(401))
            val client = OkHttpClient.Builder()
                .addInterceptor(AuthInterceptor(storage, AccountLocalStateReset { _ -> storage.clearToken() }))
                .build()
            client.newCall(Request.Builder().url(server.url("/api/profile")).build()).execute().use {
                assertEquals(401, it.code)
            }
            advanceUntilIdle()
            assertEquals(SessionState.SignedOut, vm.sessionState.value)
            assertEquals(AppRoute.LOGIN, vm.sessionState.value.rootDestination())
        } finally {
            server.shutdown()
            collection.cancel()
        }
    }

    private class FakeTokenStorage(initial: String?) : TokenStorage {
        private val state = MutableStateFlow(initial)
        val value get() = state.value
        override val token: Flow<String?> = state
        override suspend fun currentToken(): String? = state.value
        override suspend fun saveToken(token: String) { state.value = token }
        override suspend fun clearToken() { state.value = null }
    }
}
