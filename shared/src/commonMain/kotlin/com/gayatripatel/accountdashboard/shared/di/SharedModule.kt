package com.gayatripatel.accountdashboard.shared.di

import com.gayatripatel.accountdashboard.shared.data.DashboardApi
import com.gayatripatel.accountdashboard.shared.data.DefaultDashboardRepository
import com.gayatripatel.accountdashboard.shared.data.KtorDashboardApi
import com.gayatripatel.accountdashboard.shared.data.createHttpClient
import com.gayatripatel.accountdashboard.shared.domain.DashboardRepository
import com.gayatripatel.accountdashboard.shared.platform.platformLog
import com.gayatripatel.accountdashboard.shared.platform.platformModule
import com.gayatripatel.accountdashboard.shared.presentation.DashboardStore
import kotlinx.coroutines.CoroutineScope
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.module

/** The "server" is a JSON file in this repository, so the app makes a real HTTPS call without needing a backend. */
const val DEFAULT_BASE_URL = "https://raw.githubusercontent.com/gayatripatel10091992/kmp-account-dashboard/main/mock-api"

// Q16. How do you implement dependency injection in KMP?
// In practice: Koin is plain Kotlin, so this module works on both platforms. Shared classes are wired here;
// HttpClientEngine, KeyValueStore and LocationProvider come from platformModule (Q13) in androidMain and iosMain.
//
// Q17. Can Hilt be used directly in commonMain?
// No. Hilt generates code for Android's Application and Activity and needs the Android Gradle plugin, so it cannot build
// for iOS. An existing Hilt app can keep it: an @Provides function in the Android app simply returns the shared class.
fun sharedModule(baseUrl: String): Module = module {
    single { createHttpClient(engine = get(), writeLog = ::platformLog) }
    single<DashboardApi> { KtorDashboardApi(client = get(), baseUrl = baseUrl) }
    single<DashboardRepository> { DefaultDashboardRepository(api = get(), store = get()) }
    // A new store per screen owner. The owner passes its own scope (Q22).
    factory { (scope: CoroutineScope) -> DashboardStore(repository = get(), location = get(), scope = scope) }
}

/** Called once per process: from Application.onCreate on Android, from the App's init on iOS. */
fun startSharedKoin(
    baseUrl: String = DEFAULT_BASE_URL,
    extraModules: List<Module> = emptyList(),
    platformSetup: KoinApplication.() -> Unit = {},
): KoinApplication = startKoin {
    platformSetup()
    modules(listOf(sharedModule(baseUrl), platformModule) + extraModules) // later modules win: used in Q19 and Q25
}
