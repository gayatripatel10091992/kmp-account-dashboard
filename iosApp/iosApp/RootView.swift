import SwiftUI
import Shared

// Q11. Kotlin Multiplatform with NATIVE UI: these are ordinary SwiftUI views reading the same DashboardUiState that
// Jetpack Compose reads on Android.
struct RootView: View {
    @StateObject private var model = DashboardModel()
    @State var startTab: Tab
    let locateOnStart: Bool

    var body: some View {
        TabView(selection: $startTab) {
            screen("Overview") { OverviewView(dashboard: $0, summary: model.state.summary) }
                .tabItem { Label("Overview", systemImage: "house") }.tag(Tab.overview)
            screen("Activity") { _ in ActivityView(state: model.state, onSearch: { model.store.search(query: $0) }) }
                .tabItem { Label("Activity", systemImage: "list.bullet") }.tag(Tab.activity)
            screen("Profile") { ProfileView(state: model.state, profile: $0.profile, store: model.store, locateOnStart: locateOnStart) }
                .tabItem { Label("Profile", systemImage: "person") }.tag(Tab.profile)
        }
        // Q22. SwiftUI starts this with the view and cancels it with the view: the twin of collectAsStateWithLifecycle.
        .task { await model.observe() }
    }

    private func screen<Content: View>(_ title: String, @ViewBuilder content: @escaping (Dashboard) -> Content) -> some View {
        NavigationView {
            Group {
                if let dashboard = model.state.dashboard {
                    VStack(spacing: 0) {
                        // Q21. The same AppError drives the banner here and the full-screen message below.
                        if let error = model.state.error { StaleBanner(message: error.userMessage) { model.store.load() } }
                        content(dashboard)
                    }
                } else if let error = model.state.error {
                    VStack(spacing: 12) {
                        Text("Could not load your accounts").font(.headline)
                        Text(error.userMessage).foregroundColor(.secondary)
                        Button("Try again") { model.store.load() }.buttonStyle(.borderedProminent)
                    }.padding()
                } else {
                    ProgressView()
                }
            }
            .navigationTitle(title)
            .toolbar {
                Button { model.store.load() } label: { Image(systemName: "arrow.clockwise") }
                    .disabled(model.state.isLoading)
                    .accessibilityLabel("Refresh")
            }
        }
        .navigationViewStyle(.stack)
    }
}

private struct StaleBanner: View {
    let message: String
    let onRetry: () -> Void

    var body: some View {
        Button(action: onRetry) {
            VStack(alignment: .leading, spacing: 2) {
                Text("Showing saved data").fontWeight(.semibold)
                Text("\(message) Tap to retry.").font(.footnote)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.horizontal, 20).padding(.vertical, 12)
            .background(Color.yellow.opacity(0.25), ignoresSafeAreaEdges: [])
        }
        .foregroundColor(.primary)
    }
}
