package com.gayatripatel.accountdashboard

import android.app.Application
import com.gayatripatel.accountdashboard.legacy.legacyNetworkModule
import com.gayatripatel.accountdashboard.shared.di.startSharedKoin
import org.koin.android.ext.koin.androidContext

class DashboardApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Q16. The Android composition root: start the shared graph and hand it the Context androidMain needs.
        startSharedKoin(
            extraModules = if (BuildConfig.LEGACY_NETWORK) listOf(legacyNetworkModule) else emptyList(), // Q19, Q25
        ) {
            androidContext(this@DashboardApplication)
        }
    }
}
