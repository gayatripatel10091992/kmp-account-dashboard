# Account Dashboard · Kotlin Multiplatform

[![CI](https://github.com/gayatripatel10091992/kmp-account-dashboard/actions/workflows/ci.yml/badge.svg)](https://github.com/gayatripatel10091992/kmp-account-dashboard/actions/workflows/ci.yml)
![Kotlin](https://img.shields.io/badge/Kotlin-2.1-7F52FF?logo=kotlin&logoColor=white)
![Android](https://img.shields.io/badge/Android-Jetpack%20Compose-3DDC84?logo=android&logoColor=white)
![iOS](https://img.shields.io/badge/iOS-SwiftUI-000000?logo=apple&logoColor=white)

A small account dashboard with **one shared Kotlin core and two native UIs**: Jetpack Compose on Android and SwiftUI on iOS.

It is also a **study project**. It answers 17 Kotlin Multiplatform interview questions with working code. Search the
project for a question number, such as `Q13`, to see where that idea is used and why.

> Demo project. The people, accounts and amounts are fictional.

## Screenshots

Taken by CI from the running apps: an Android emulator and an iPhone simulator.

| | Overview | Activity | Profile | Dark | Offline |
|---|---|---|---|---|---|
| **Android** | <img src="docs/screenshots/android/01_overview.png" width="150"/> | <img src="docs/screenshots/android/02_activity.png" width="150"/> | <img src="docs/screenshots/android/03_profile.png" width="150"/> | <img src="docs/screenshots/android/04_overview_dark.png" width="150"/> | <img src="docs/screenshots/android/05_offline.png" width="150"/> |
| **iOS** | <img src="docs/screenshots/ios/01_overview.png" width="150"/> | <img src="docs/screenshots/ios/02_activity.png" width="150"/> | <img src="docs/screenshots/ios/03_profile.png" width="150"/> | <img src="docs/screenshots/ios/04_overview_dark.png" width="150"/> | <img src="docs/screenshots/ios/05_offline.png" width="150"/> |

## What it does

- Loads accounts and transactions over HTTPS from [`mock-api/dashboard.json`](mock-api/dashboard.json) in this repository
- Shows the total balance, money in and out, and spending by category
- Searches transactions by merchant or category
- Edits the profile with shared validation
- Shows the device name and an approximate location through native APIs
- Works offline with the last saved data, and says so

## How it fits together

```mermaid
graph TD
    compose["androidApp<br/>Jetpack Compose"] --> vm["DashboardViewModel<br/>viewModelScope"]
    swift["iosApp<br/>SwiftUI"] --> model["DashboardModel + IosDashboard<br/>MainScope"]
    vm --> store
    model --> store
    subgraph shared ["shared · commonMain"]
        store["DashboardStore<br/>StateFlow"] --> usecases["Use cases<br/>summary, search, validation"]
        store --> repo["DashboardRepository<br/>network first, saved copy second"]
        repo --> api["DashboardApi<br/>Ktor"]
        store --> loc["LocationProvider"]
        repo --> kv["KeyValueStore"]
    end
    android["androidMain<br/>OkHttp, Fused Location, SharedPreferences"] -.implements.-> shared
    ios["iosMain<br/>Darwin, CoreLocation, NSUserDefaults"] -.implements.-> shared
```

## Interview questions, answered in code

Paths starting with `…` are inside `shared/src/<source set>/kotlin/com/gayatripatel/accountdashboard/shared/`.

| # | Question | Short answer | Where to look |
|---|---|---|---|
| Q9 | What is Kotlin Multiplatform? | One module, compiled for each platform | [`shared/build.gradle.kts`](shared/build.gradle.kts) |
| Q10 | commonMain, androidMain, iosMain? | Shared code, Android SDK code, Apple code | [`shared/src`](shared/src) |
| Q11 | KMP or Compose Multiplatform? | Share logic, or share the UI too. This app shares logic | [`MainActivity.kt`](androidApp/src/main/kotlin/com/gayatripatel/accountdashboard/MainActivity.kt), [`RootView.swift`](iosApp/iosApp/RootView.swift) |
| Q12 | What belongs in commonMain? | Models, rules, contracts, repository logic | `…/model`, `…/domain`, `…/data` in commonMain |
| Q13 | What is expect/actual? | A promise the compiler checks on every target | `…/platform/Platform.kt`, `.android.kt`, `.ios.kt` |
| Q14 | Using native Android APIs? | Interface in common, Fused Location in androidMain | `…/platform/AndroidLocationProvider.kt` |
| Q15 | Using native iOS APIs? | CoreLocation called directly from Kotlin | `…/platform/IosLocationProvider.kt` |
| Q16 | Dependency injection? | Koin, with one module per platform | `…/di/SharedModule.kt` |
| Q17 | Hilt in commonMain? | No, it only builds for Android | `…/di/SharedModule.kt` |
| Q18 | Networking? | Ktor, with OkHttp and Darwin engines | `…/data/DashboardApi.kt` |
| Q19 | Can Retrofit be shared? | No. Keep it in the Android layer while you migrate | [`RetrofitDashboardApi.kt`](androidApp/src/main/kotlin/com/gayatripatel/accountdashboard/legacy/RetrofitDashboardApi.kt) |
| Q20 | StateFlow in KMP? | Private mutable, public read-only, bridged to Swift | `…/presentation/DashboardStore.kt`, [`DashboardModel.swift`](iosApp/iosApp/DashboardModel.swift) |
| Q21 | Errors across platforms? | Native exceptions become one sealed `AppError` | `…/domain/AppError.kt`, `…/data/DashboardApi.kt` |
| Q22 | Lifecycle differences? | Shared code is given a scope and knows no lifecycle | [`DashboardViewModel.kt`](androidApp/src/main/kotlin/com/gayatripatel/accountdashboard/DashboardViewModel.kt), `…/IosDashboard.kt` |
| Q23 | Debugging? | Tests first, then Logcat or the Xcode console | [Debugging](#debugging-q23) |
| Q24 | Testing shared logic? | `commonTest` with fakes, run on both targets | [`shared/src/commonTest`](shared/src/commonTest) |
| Q25 | Migrating an Android app? | Small, reversible steps behind interfaces | [`docs/MIGRATION.md`](docs/MIGRATION.md) |

## Run it

**Android:** open the project in Android Studio and run `androidApp`, or:

```bash
./gradlew :androidApp:installDebug                       # Ktor client
./gradlew :androidApp:installDebug -PlegacyNetwork=true  # the old Retrofit client (Q19, Q25)
```

**iOS** (macOS, Xcode 16):

```bash
brew install xcodegen
cd iosApp && xcodegen generate && open iosApp.xcodeproj
```

Xcode builds the Kotlin framework in a build phase, so there is no separate step.

**Tests:**

```bash
./gradlew :shared:testDebugUnitTest          # on the JVM
./gradlew :shared:iosSimulatorArm64Test      # on the iOS simulator (Apple silicon)
./gradlew :shared:iosX64Test                 # on the iOS simulator (Intel)
```

## Debugging (Q23)

| Problem in | Start with |
|---|---|
| Shared rules | A failing test in `commonTest`, then a breakpoint in Android Studio |
| Network | The shared Ktor log: Logcat `tag:AccountDashboard`, or the Xcode console |
| Android only | Logcat, Profiler, Layout Inspector |
| iOS only | Xcode debugger, Instruments. Run `:shared:compileKotlinIosX64` alone to see the first Kotlin error |

## Choices and limits

- **The server is a static JSON file.** Reads are real HTTPS calls. Profile edits are saved on the device only.
- **Saved data is not encrypted**, because it is fictional. Real account data needs a Keystore or Keychain key.
- **The Swift bridge is hand-written** so the idea is visible. In a larger app, consider the SKIE plugin.
- **Location is rounded** to about 1 km, and is never stored or sent.

## License

[MIT](LICENSE)
