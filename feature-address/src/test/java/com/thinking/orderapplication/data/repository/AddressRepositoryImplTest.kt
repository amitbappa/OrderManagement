package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.data.remote.api.AddressApi
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.AddressInput
import com.thinking.orderapplication.domain.auth.AccountScopedStateRegistry
import com.thinking.orderapplication.domain.auth.AccountSession
import com.thinking.orderapplication.domain.auth.SessionGeneration
import com.thinking.orderapplication.data.remote.dto.AddressResponseDto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class AddressRepositoryImplTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: AddressRepositoryImpl
    private lateinit var accountStateRegistry: AccountScopedStateRegistry
    private lateinit var session: TestAccountSession
    private val first = SessionGeneration("first")
    private val second = SessionGeneration("second")

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val gson = Gson()
        val api = Retrofit.Builder().baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create(gson)).build()
            .create(AddressApi::class.java)
        accountStateRegistry = AccountScopedStateRegistry()
        session = TestAccountSession(accountStateRegistry, first)
        repository = AddressRepositoryImpl(api, gson, accountStateRegistry, session)
    }

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun `list empty create update default and delete refresh authoritative StateFlow`() = runTest {
        server.enqueue(json("[]"))
        assertEquals(emptyList<Any>(), (repository.getAddresses() as ApiResult.Success).data)

        server.enqueue(json("[$ADDRESS_JSON]"))
        assertEquals(3L, (repository.getAddresses() as ApiResult.Success).data.single().id)

        server.enqueue(json(ADDRESS_JSON).setResponseCode(201))
        server.enqueue(json("[$ADDRESS_JSON]"))
        assertEquals(3L, (repository.createAddress(input()) as ApiResult.Success).data.id)

        server.enqueue(json(ADDRESS_JSON))
        server.enqueue(json("[$ADDRESS_JSON]"))
        assertEquals("HOME", (repository.updateAddress(3, input()) as ApiResult.Success).data.type)

        server.enqueue(json(ADDRESS_JSON))
        server.enqueue(json("[$ADDRESS_JSON]"))
        assertTrue((repository.setDefault(3) as ApiResult.Success).data.isDefault)

        server.enqueue(MockResponse().setResponseCode(204))
        server.enqueue(json("[]"))
        repository.deleteAddress(3)
        assertEquals(emptyList<Any>(), repository.addresses.value)
    }

    @Test fun `account switch clears cached addresses immediately`() = runTest {
        server.enqueue(json("[$ADDRESS_JSON]"))
        repository.getAddresses()
        assertEquals(1, repository.addresses.value.size)

        session.replace(null)

        assertTrue(repository.addresses.value.isEmpty())
    }

    @Test
    fun `validation ownership authentication network and malformed responses are safe`() = runTest {
        server.enqueue(error(400, "Full name is required"))
        assertEquals("Full name is required", (repository.createAddress(input()) as ApiResult.Error).message)

        server.enqueue(error(404, "Address not found"))
        assertEquals(404, (repository.getAddress(99) as ApiResult.Error).statusCode)

        server.enqueue(error(401, "Unauthorized"))
        assertEquals(401, (repository.getAddress(3) as ApiResult.Error).statusCode)

        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        assertEquals(
            "Unable to reach the server. Check your connection and try again.",
            (repository.getAddresses() as ApiResult.Error).message,
        )

        server.enqueue(json("{\"id\":\"bad\"}"))
        assertEquals(
            "Something went wrong. Please try again.",
            (repository.getAddress(3) as ApiResult.Error).message,
        )
    }

    @Test
    fun `failed mutations preserve confirmed StateFlow`() = runTest {
        server.enqueue(json("[$ADDRESS_JSON]"))
        repository.getAddresses()
        val confirmed = repository.addresses.value

        server.enqueue(error(500, "Create failed"))
        assertTrue(repository.createAddress(input()) is ApiResult.Error)
        server.enqueue(error(500, "Update failed"))
        assertTrue(repository.updateAddress(3, input()) is ApiResult.Error)
        server.enqueue(error(500, "Delete failed"))
        assertTrue(repository.deleteAddress(3) is ApiResult.Error)

        assertEquals(confirmed, repository.addresses.value)
    }

    @Test
    fun `successful response after logout cannot refill addresses and signed-out reads stay local`() = runTest {
        val api = mockk<AddressApi>()
        val started = CompletableDeferred<Unit>()
        val pending = CompletableDeferred<Response<List<AddressResponseDto>>>()
        coEvery { api.getAddresses(first) } coAnswers { started.complete(Unit); pending.await() }
        val subject = AddressRepositoryImpl(api, Gson(), accountStateRegistry, session)

        val oldRequest = async { subject.getAddresses() }
        started.await()
        session.replace(null)
        assertTrue(subject.addresses.value.isEmpty())
        assertEquals(401, (subject.getAddresses() as ApiResult.Error).statusCode)

        pending.complete(Response.success(listOf(address(3))))
        assertTrue(oldRequest.await() is ApiResult.Error)
        assertTrue(subject.addresses.value.isEmpty())
        coVerify(exactly = 1) { api.getAddresses(any()) }
    }

    @Test
    fun `old list and detail responses cannot win against concurrent replacement account reads`() = runTest {
        val api = mockk<AddressApi>()
        val subject = AddressRepositoryImpl(api, Gson(), accountStateRegistry, session)
        var listCalls = 0
        val oldListStarted = CompletableDeferred<Unit>()
        val oldListResponse = CompletableDeferred<Response<List<AddressResponseDto>>>()
        val oldDetailStarted = CompletableDeferred<Unit>()
        val oldDetailResponse = CompletableDeferred<Response<AddressResponseDto>>()
        coEvery { api.getAddresses(first) } coAnswers {
            if (listCalls++ == 0) Response.success(listOf(address(3)))
            else {
                oldListStarted.complete(Unit)
                oldListResponse.await()
            }
        }
        coEvery { api.getAddress(3, first) } coAnswers {
            oldDetailStarted.complete(Unit)
            oldDetailResponse.await()
        }
        coEvery { api.getAddresses(second) } returns Response.success(listOf(address(7)))
        coEvery { api.getAddress(7, second) } returns Response.success(address(7))
        subject.getAddresses()
        assertEquals(3L, subject.addresses.value.single().id)

        val oldList = async { subject.getAddresses() }
        val oldDetail = async { subject.getAddress(3) }
        oldListStarted.await()
        oldDetailStarted.await()
        session.replace(second)
        assertTrue(subject.addresses.value.isEmpty())

        val newList = async { subject.getAddresses() }
        val newDetail = async { subject.getAddress(7) }
        assertTrue(newList.await() is ApiResult.Success)
        assertEquals(7L, (newDetail.await() as ApiResult.Success).data.id)
        oldListResponse.complete(Response.success(listOf(address(8))))
        oldDetailResponse.complete(Response.success(address(3)))

        assertTrue(oldList.await() is ApiResult.Error)
        assertTrue(oldDetail.await() is ApiResult.Error)
        assertEquals(7L, subject.addresses.value.single().id)
    }

    @Test
    fun `delayed mutation and delete cannot refresh the replacement account`() = runTest {
        val api = mockk<AddressApi>()
        val subject = AddressRepositoryImpl(api, Gson(), accountStateRegistry, session)
        val mutationStarted = CompletableDeferred<Unit>()
        val pendingMutation = CompletableDeferred<Response<AddressResponseDto>>()
        val deleteStarted = CompletableDeferred<Unit>()
        val pendingDelete = CompletableDeferred<Response<Unit>>()
        coEvery { api.setDefault(3, first) } coAnswers {
            mutationStarted.complete(Unit)
            pendingMutation.await()
        }
        coEvery { api.deleteAddress(3, first) } coAnswers {
            deleteStarted.complete(Unit)
            pendingDelete.await()
        }

        val oldMutation = async { subject.setDefault(3) }
        val oldDelete = async { subject.deleteAddress(3) }
        mutationStarted.await()
        deleteStarted.await()
        session.replace(second)
        pendingMutation.complete(Response.success(address(3)))
        pendingDelete.complete(Response.success(Unit))

        assertTrue(oldMutation.await() is ApiResult.Error)
        assertTrue(oldDelete.await() is ApiResult.Error)
        assertTrue(subject.addresses.value.isEmpty())
        coVerify(exactly = 0) { api.getAddresses(any()) }
    }

    @Test
    fun `a successful mutation remains successful if its same session refresh fails`() = runTest {
        server.enqueue(json(ADDRESS_JSON).setResponseCode(201))
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        assertEquals(3L, (repository.createAddress(input()) as ApiResult.Success).data.id)
        assertTrue(repository.addresses.value.isEmpty())
    }

    private fun address(id: Long) = Gson().fromJson(ADDRESS_JSON, AddressResponseDto::class.java).copy(id = id)

    private class TestAccountSession(
        private val registry: AccountScopedStateRegistry,
        private var generation: SessionGeneration?,
    ) : AccountSession {
        private val mutex = Mutex()

        override suspend fun currentGeneration() = mutex.withLock { generation }

        override suspend fun publishIfCurrent(generation: SessionGeneration, update: () -> Unit): Boolean =
            mutex.withLock {
                if (this.generation != generation) return@withLock false
                update()
                true
            }

        suspend fun replace(next: SessionGeneration?) = mutex.withLock {
            registry.clearForAccountSwitch()
            generation = next
        }
    }

    private fun input() = AddressInput("Amit", "9999999999", "Street", null, "Pune", "MH", "411001", "India", "HOME", true)
    private fun json(body: String) = MockResponse().setHeader("Content-Type", "application/json").setBody(body)
    private fun error(code: Int, message: String) = MockResponse().setResponseCode(code)
        .setHeader("Content-Type", "application/json")
        .setBody("""{"message":"$message","status":$code,"timestamp":"2026-07-31T10:00:00"}""")

    private companion object {
        const val ADDRESS_JSON = """{"id":3,"fullName":"Amit","phone":"9999999999","addressLine1":"Street","addressLine2":null,"city":"Pune","state":"MH","postalCode":"411001","country":"India","type":"HOME","defaultAddress":true,"createdAt":"2026-07-30T10:00:00","updatedAt":"2026-07-31T10:00:00"}"""
    }
}
