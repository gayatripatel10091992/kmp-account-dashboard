package com.gayatripatel.accountdashboard.shared.presentation

import com.gayatripatel.accountdashboard.shared.domain.AppError
import com.gayatripatel.accountdashboard.shared.domain.AppException
import com.gayatripatel.accountdashboard.shared.domain.DashboardRepository
import com.gayatripatel.accountdashboard.shared.domain.LocationProvider
import com.gayatripatel.accountdashboard.shared.domain.ProfileErrors
import com.gayatripatel.accountdashboard.shared.domain.SearchTransactions
import com.gayatripatel.accountdashboard.shared.domain.SummariseDashboard
import com.gayatripatel.accountdashboard.shared.domain.Summary
import com.gayatripatel.accountdashboard.shared.domain.ValidateProfile
import com.gayatripatel.accountdashboard.shared.model.AccountTransaction
import com.gayatripatel.accountdashboard.shared.model.Dashboard
import com.gayatripatel.accountdashboard.shared.model.Profile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Everything the screens draw, in one immutable object. */
data class DashboardUiState(
    val isLoading: Boolean = false,
    val dashboard: Dashboard? = null,
    val summary: Summary? = null,
    val visibleTransactions: List<AccountTransaction> = emptyList(),
    val query: String = "",
    /** With a dashboard: "showing saved data". Without one: the full-screen error. */
    val error: AppError? = null,
    val profileErrors: ProfileErrors = ProfileErrors(),
    val profileSaved: Boolean = false,
    /** Separate from [error], whose banner means "showing saved data" and whose retry reloads the dashboard. */
    val profileSaveError: AppError? = null,
    val locationText: String = "Not shared yet",
    val isLocating: Boolean = false,
)

// Q20. How do you implement StateFlow in KMP?
// In practice: state is private and mutable inside, public and read-only outside. Compose collects this StateFlow
// directly; SwiftUI receives the very same states through IosDashboard.watch().
//
// Q22. How do you manage Android and iOS lifecycle differences?
// In practice: this class knows NO lifecycle. It is given a CoroutineScope: viewModelScope on Android (survives rotation)
// and a MainScope closed from Swift's deinit on iOS. Whoever owns the screen decides when the work stops.
class DashboardStore(
    private val repository: DashboardRepository,
    private val location: LocationProvider,
    private val scope: CoroutineScope,
    private val summarise: SummariseDashboard = SummariseDashboard(),
    private val searchTransactions: SearchTransactions = SearchTransactions(),
    private val validateProfile: ValidateProfile = ValidateProfile(),
) {
    private val _state = MutableStateFlow(DashboardUiState())
    val state: StateFlow<DashboardUiState> = _state.asStateFlow()
    private var loading: Job? = null

    fun load() {
        if (loading?.isActive == true) return // a double tap on refresh must not start two requests
        loading = scope.launch {
            _state.update { it.copy(isLoading = true) }
            try {
                val snapshot = repository.load()
                _state.update { it.showing(snapshot.dashboard).copy(isLoading = false, error = snapshot.staleBecause) }
            } catch (e: CancellationException) {
                throw e // Q20. rethrow first: CancellationException is an Exception too
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, error = e.toAppError()) }
            }
        }
    }

    fun search(query: String) = _state.update {
        it.copy(query = query, visibleTransactions = searchTransactions(it.dashboard?.transactions.orEmpty(), query))
    }

    fun saveProfile(name: String, email: String) {
        val errors = validateProfile(name, email)
        _state.update { it.copy(profileErrors = errors, profileSaved = false, profileSaveError = null) }
        if (!errors.isValid) return
        scope.launch {
            val profile = Profile(name.trim(), email.trim())
            try {
                repository.saveProfile(profile)
                _state.update { it.copy(dashboard = it.dashboard?.copy(profile = profile), profileSaved = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(profileSaveError = e.toAppError()) }
            }
        }
    }

    // Q14 + Q15. Shared code asks for "a location". Fused Location or CoreLocation answers.
    fun locate() {
        if (_state.value.isLocating) return
        scope.launch {
            _state.update { it.copy(isLocating = true) }
            val text = try {
                val point = location.current()
                "${point.latitude.rounded()}, ${point.longitude.rounded()}"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e.toAppError().userMessage
            }
            _state.update { it.copy(isLocating = false, locationText = text) }
        }
    }

    private fun DashboardUiState.showing(dashboard: Dashboard) = copy(
        dashboard = dashboard,
        summary = summarise(dashboard),
        visibleTransactions = searchTransactions(dashboard.transactions, query),
    )

    private fun Exception.toAppError() = (this as? AppException)?.error ?: AppError.Unknown

    /** Two decimals (about 1 km): enough to show a city, without showing an exact address. */
    private fun Double.rounded(): Double = kotlin.math.round(this * 100) / 100
}
