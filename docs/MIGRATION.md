# Q25. Moving an existing Android app to KMP

The rule: **one small, reversible step at a time, and the Android app can ship after every step.**

| Step | What to do | Where this project shows it |
|---|---|---|
| 1 | Look at the current app and list its dependencies | Retrofit is JVM only, so it must stay in Android code for now |
| 2 | Find logic that does not touch Android | `SummariseDashboard`, `SearchTransactions`, `ValidateProfile` |
| 3 | Agree on shared models and contracts | `Models.kt`, `DashboardRepository`, `DashboardApi` |
| 4 | Add a KMP module next to the app | `shared/`, used by `androidApp` like any library |
| 5 | Move the logic, with tests first | `commonMain` and `commonTest` |
| 6 | Hide Android-only classes behind interfaces | `LocationProvider`, `KeyValueStore` |
| 7 | Let the old client implement the new contract | `RetrofitDashboardApi` implements `DashboardApi` |
| 8 | Add the shared replacement behind a switch | `KtorDashboardApi`, with `-PlegacyNetwork=true` to go back |
| 9 | Add the iOS implementations and app | `iosMain`, `iosApp` |
| 10 | Release, watch crashes and speed, then delete the old code | CI builds both clients until then |

## What often goes wrong

- **It compiles on Android and fails on iOS.** A `java.*` class or a JVM-only library has entered `commonMain`.
- **Migrating and redesigning together.** If something breaks, you cannot tell which change caused it.
- **Starting with hardware or UI.** Pure rules are easier to move and prove the setup first.
