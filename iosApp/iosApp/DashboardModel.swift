import Foundation
import Shared

// Q20. StateFlow on iOS.
// In practice: the shared store does all the work. This class only republishes its states so SwiftUI can redraw.
//
// Q22. The iOS half of the lifecycle answer. `observe()` runs inside SwiftUI's .task, which cancels it when the view goes
// away; cancelling ends the stream, which cancels the Kotlin collector. deinit then closes the Kotlin scope.
@MainActor
final class DashboardModel: ObservableObject {
    @Published private(set) var state: DashboardUiState
    private let dashboard: IosDashboard

    var store: DashboardStore { dashboard.store }

    init() {
        let dashboard = IosDashboard()
        self.dashboard = dashboard
        self.state = dashboard.currentState
        dashboard.store.load()
    }

    func observe() async {
        let dashboard = self.dashboard
        let states = AsyncStream<DashboardUiState> { continuation in
            let subscription = dashboard.watch { state in continuation.yield(state) }
            continuation.onTermination = { _ in subscription.cancel() }
        }
        for await state in states { self.state = state }
    }

    deinit { dashboard.close() }
}
