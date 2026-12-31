package com.gayatripatel.accountdashboard.shared

import com.gayatripatel.accountdashboard.shared.data.DefaultDashboardRepository
import com.gayatripatel.accountdashboard.shared.domain.AppError
import com.gayatripatel.accountdashboard.shared.domain.AppException
import com.gayatripatel.accountdashboard.shared.presentation.DashboardStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Q20 + Q22 + Q24. No Activity, ViewModel or SwiftUI is needed: the test simply passes its own scope.
class DashboardStoreTest {
    private val api = FakeApi()
    private val location = FakeLocation()
    private val storage = FakeStore()

    private fun TestScope.store(scope: CoroutineScope = this) =
        DashboardStore(DefaultDashboardRepository(api, storage), location, scope)

    @Test
    fun loadGoesFromLoadingToData() = runTest {
        val store = store()
        store.load()
        testScheduler.runCurrent()
        advanceUntilIdle()
        val state = store.state.value
        assertFalse(state.isLoading)
        assertEquals("t2", state.visibleTransactions.first().id) // newest first
        assertNotNull(state.summary)
        assertNull(state.error)
    }

    @Test
    fun doubleTapStartsOneRequest() = runTest {
        val store = store()
        store.load()
        store.load()
        advanceUntilIdle()
        assertEquals(1, api.calls)
    }

    @Test
    fun failureIsShownAndRetryRecovers() = runTest {
        api.answer = { throw AppException(AppError.Network) }
        val store = store()
        store.load()
        advanceUntilIdle()
        assertEquals(AppError.Network, store.state.value.error)

        api.answer = { sample }
        store.load()
        advanceUntilIdle()
        assertNull(store.state.value.error)
        assertNotNull(store.state.value.dashboard)
    }

    @Test
    fun closingTheScreenCancelsTheRequestWithoutAnError() = runTest {
        api.answer = { awaitCancellation() }
        val screen = CoroutineScope(StandardTestDispatcher(testScheduler) + Job())
        val store = store(screen)
        store.load()
        testScheduler.runCurrent()
        assertTrue(store.state.value.isLoading)

        screen.cancel() // onCleared() on Android, deinit on iOS
        advanceUntilIdle()
        assertNull(store.state.value.error)
    }

    @Test
    fun invalidProfileIsNotSaved() = runTest {
        val store = store()
        store.load()
        advanceUntilIdle()
        store.saveProfile("Maya", "wrong")
        advanceUntilIdle()
        assertNotNull(store.state.value.profileErrors.email)
        assertEquals("maya@example.com", store.state.value.dashboard?.profile?.email)

        store.saveProfile("Maya", "right@example.com")
        advanceUntilIdle()
        assertTrue(store.state.value.profileSaved)
        assertEquals("right@example.com", store.state.value.dashboard?.profile?.email)
    }

    @Test
    fun failedProfileSaveIsShownAndRetryRecovers() = runTest {
        val store = store()
        store.load()
        advanceUntilIdle()

        storage.failWrites = true
        store.saveProfile("Maya", "new@example.com")
        advanceUntilIdle()
        assertEquals(AppError.Unknown, store.state.value.profileSaveError)
        assertFalse(store.state.value.profileSaved)
        assertNull(store.state.value.error) // the offline banner stays hidden
        assertEquals("maya@example.com", store.state.value.dashboard?.profile?.email)

        storage.failWrites = false
        store.saveProfile("Maya", "new@example.com")
        advanceUntilIdle()
        assertNull(store.state.value.profileSaveError)
        assertTrue(store.state.value.profileSaved)
    }

    @Test
    fun locationIsRoundedAndErrorsAreReadable() = runTest {
        val store = store()
        store.locate()
        advanceUntilIdle()
        assertEquals("37.77, -122.42", store.state.value.locationText)

        location.answer = { throw AppException(AppError.PermissionDenied) }
        store.locate()
        advanceUntilIdle()
        assertEquals(AppError.PermissionDenied.userMessage, store.state.value.locationText)
        assertFalse(store.state.value.isLocating)
    }
}
