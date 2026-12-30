package com.gayatripatel.accountdashboard.shared

import com.gayatripatel.accountdashboard.shared.di.DEFAULT_BASE_URL
import com.gayatripatel.accountdashboard.shared.di.startSharedKoin
import com.gayatripatel.accountdashboard.shared.platform.DeviceInfo
import com.gayatripatel.accountdashboard.shared.platform.deviceInfo
import com.gayatripatel.accountdashboard.shared.presentation.DashboardStore
import com.gayatripatel.accountdashboard.shared.presentation.DashboardUiState
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.koin.core.parameter.parametersOf

/** The small, Swift-friendly door into the shared module. */
object SharedApp {
    /** Q16. iOS starts the same Koin graph Android uses. [baseUrl] is null in normal use; CI passes a broken one. */
    fun start(baseUrl: String?) {
        startSharedKoin(baseUrl = baseUrl ?: DEFAULT_BASE_URL)
    }

    fun device(): DeviceInfo = deviceInfo()
}

class Subscription(private val onCancel: () -> Unit) {
    fun cancel() = onCancel()
}

// Q20. How does iOS read a StateFlow?
// In practice: Swift cannot collect a Flow, so watch() turns it into a callback and Swift wraps that in an AsyncStream
// (DashboardModel.swift). The SKIE plugin generates this bridge for you; here it is written by hand so you can see it.
//
// Q22. The iOS side has no viewModelScope. This class owns a MainScope, and Swift must call close() when it is done.
class IosDashboard : KoinComponent {
    private val scope = MainScope()
    val store: DashboardStore = get { parametersOf(scope) }
    val currentState: DashboardUiState get() = store.state.value

    fun watch(onState: (DashboardUiState) -> Unit): Subscription {
        val job = scope.launch { store.state.collect { onState(it) } }
        return Subscription { job.cancel() }
    }

    fun close() = scope.cancel()
}
