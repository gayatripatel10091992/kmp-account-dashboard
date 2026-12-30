package com.gayatripatel.accountdashboard.shared.domain

import com.gayatripatel.accountdashboard.shared.model.Dashboard
import com.gayatripatel.accountdashboard.shared.model.GeoPoint
import com.gayatripatel.accountdashboard.shared.model.Profile

// Q12. commonMain holds repository INTERFACES. The domain says what it needs; the data layer decides how.

/** What a load returned: fresh data, or saved data plus the reason the network failed. */
data class DashboardSnapshot(val dashboard: Dashboard, val staleBecause: AppError? = null)

interface DashboardRepository {
    /** Network first, saved copy second. Throws [AppException] only when there is nothing at all to show. */
    suspend fun load(): DashboardSnapshot
    suspend fun saveProfile(profile: Profile)
}

// Q14 + Q15. How do you use native Android and iOS APIs from shared code?
// In practice: shared code owns this small interface. androidMain implements it with Fused Location, iosMain with
// CoreLocation, and tests with a two-line fake. DashboardStore never learns which one it is talking to.
interface LocationProvider {
    /** One position, or [AppException] with a reason both apps understand. */
    suspend fun current(): GeoPoint
}

/** Small saved values: SharedPreferences on Android, NSUserDefaults on iOS. */
interface KeyValueStore {
    fun read(key: String): String?
    fun write(key: String, value: String)
}
