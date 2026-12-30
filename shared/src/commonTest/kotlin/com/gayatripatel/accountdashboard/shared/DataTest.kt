package com.gayatripatel.accountdashboard.shared

import com.gayatripatel.accountdashboard.shared.data.DefaultDashboardRepository
import com.gayatripatel.accountdashboard.shared.data.KtorDashboardApi
import com.gayatripatel.accountdashboard.shared.data.createHttpClient
import com.gayatripatel.accountdashboard.shared.domain.AppError
import com.gayatripatel.accountdashboard.shared.domain.AppException
import com.gayatripatel.accountdashboard.shared.model.Profile
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

// Q18 + Q21 + Q24. The REAL client setup is tested; only the engine is swapped for Ktor's MockEngine.
class DataTest {
    private val json = """{"profile":{"name":"Maya","email":"m@example.com"},"accounts":[],"transactions":[],"newField":1}"""

    private fun api(status: HttpStatusCode, body: String, type: String = "application/json") = KtorDashboardApi(
        createHttpClient(MockEngine { respond(body, status, headersOf(HttpHeaders.ContentType, type)) }),
        "https://example.com/",
    )

    @Test
    fun readsJsonAndIgnoresUnknownFields() = runTest {
        assertEquals("Maya", api(HttpStatusCode.OK, json).dashboard().profile.name)
    }

    @Test
    fun readsJsonServedAsPlainText() = runTest {
        assertEquals("Maya", api(HttpStatusCode.OK, json, "text/plain; charset=utf-8").dashboard().profile.name)
    }

    @Test
    fun httpErrorBecomesServerError() = runTest {
        val e = assertFailsWith<AppException> { api(HttpStatusCode.NotFound, "").dashboard() }
        assertEquals(AppError.Server(404), e.error)
    }

    @Test
    fun brokenJsonBecomesBadData() = runTest {
        val e = assertFailsWith<AppException> { api(HttpStatusCode.OK, "{oops").dashboard() }
        assertEquals(AppError.BadData, e.error)
    }

    @Test
    fun connectionFailureBecomesNetworkError() = runTest {
        val api = KtorDashboardApi(createHttpClient(MockEngine { throw IOException("no route") }), "https://example.com")
        assertEquals(AppError.Network, assertFailsWith<AppException> { api.dashboard() }.error)
    }

    @Test
    fun offlineLoadReturnsTheSavedCopyWithTheReason() = runTest {
        val api = FakeApi()
        val repository = DefaultDashboardRepository(api, FakeStore())
        assertNull(repository.load().staleBecause)

        api.answer = { throw AppException(AppError.Network) }
        val offline = repository.load()
        assertEquals(AppError.Network, offline.staleBecause)
        assertEquals(2, offline.dashboard.accounts.size)
    }

    @Test
    fun offlineWithNothingSavedFails() = runTest {
        val repository = DefaultDashboardRepository(FakeApi { throw AppException(AppError.Network) }, FakeStore())
        assertFailsWith<AppException> { repository.load() }
    }

    @Test
    fun damagedSavedCopyIsIgnored() = runTest {
        val store = FakeStore().apply { write("dashboard_v1", "{oops") }
        val repository = DefaultDashboardRepository(FakeApi { throw AppException(AppError.Network) }, store)
        assertFailsWith<AppException> { repository.load() }
    }

    @Test
    fun editedProfileSurvivesARefresh() = runTest {
        val repository = DefaultDashboardRepository(FakeApi(), FakeStore())
        repository.saveProfile(Profile("Maya R.", "new@example.com"))
        assertEquals("new@example.com", repository.load().dashboard.profile.email)
    }
}
