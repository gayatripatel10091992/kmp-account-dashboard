package com.gayatripatel.accountdashboard.shared.data

import com.gayatripatel.accountdashboard.shared.domain.AppException
import com.gayatripatel.accountdashboard.shared.domain.DashboardRepository
import com.gayatripatel.accountdashboard.shared.domain.DashboardSnapshot
import com.gayatripatel.accountdashboard.shared.domain.KeyValueStore
import com.gayatripatel.accountdashboard.shared.model.Profile

// Q12. Repository LOGIC is shared too, not only the interface: "network first, saved copy when offline" is a business
// decision, so both apps behave the same way in a lift with no signal.
class DefaultDashboardRepository(
    private val api: DashboardApi,
    private val store: KeyValueStore,
) : DashboardRepository {

    override suspend fun load(): DashboardSnapshot {
        val snapshot = try {
            val fresh = api.dashboard()
            store.write(DASHBOARD_KEY, appJson.encodeToString(DashboardDto.serializer(), fresh))
            DashboardSnapshot(fresh.toDomain())
        } catch (e: AppException) {
            val saved = savedDashboard() ?: throw e
            DashboardSnapshot(saved.toDomain(), staleBecause = e.error)
        }
        // The demo server is a static file, so profile edits stay on the device and win over the server's copy.
        val edited = savedProfile() ?: return snapshot
        return snapshot.copy(dashboard = snapshot.dashboard.copy(profile = edited))
    }

    override suspend fun saveProfile(profile: Profile) =
        store.write(PROFILE_KEY, appJson.encodeToString(ProfileDto.serializer(), ProfileDto(profile.name, profile.email)))

    // A saved copy from an older app version may not parse any more: treat it as missing, do not crash.
    private fun savedDashboard(): DashboardDto? =
        store.read(DASHBOARD_KEY)?.let { runCatching { appJson.decodeFromString(DashboardDto.serializer(), it) }.getOrNull() }

    private fun savedProfile(): Profile? =
        store.read(PROFILE_KEY)?.let { runCatching { appJson.decodeFromString(ProfileDto.serializer(), it).toDomain() }.getOrNull() }

    private companion object {
        const val DASHBOARD_KEY = "dashboard_v1"
        const val PROFILE_KEY = "profile_v1"
    }
}
