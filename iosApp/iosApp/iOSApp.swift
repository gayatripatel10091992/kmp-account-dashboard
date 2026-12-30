import SwiftUI
import Shared

@main
struct iOSApp: App {
    // `-scene 03_profile` and `-baseUrl https://...` on the launch command line land in UserDefaults. CI uses them.
    private let scene = UserDefaults.standard.string(forKey: "scene") ?? ""

    init() {
        // Q16. The iOS composition root: the same Koin graph as Android, started from Swift.
        SharedApp.shared.start(baseUrl: UserDefaults.standard.string(forKey: "baseUrl"))
    }

    var body: some SwiftUI.Scene {
        WindowGroup {
            RootView(startTab: Tab.from(scene: scene), locateOnStart: scene.contains("profile"))
                .tint(.brand)
        }
    }
}

enum Tab: String, CaseIterable {
    case overview, activity, profile

    static func from(scene: String) -> Tab { allCases.first { scene.contains($0.rawValue) } ?? .overview }
}

extension Color {
    static let brand = Color(UIColor { $0.userInterfaceStyle == .dark
        ? UIColor(red: 0.50, green: 0.82, blue: 0.73, alpha: 1)
        : UIColor(red: 0.06, green: 0.36, blue: 0.30, alpha: 1) })
}
