package com.gayatripatel.accountdashboard.shared.platform

import android.os.Build
import android.util.Log
import com.gayatripatel.accountdashboard.shared.domain.KeyValueStore
import com.gayatripatel.accountdashboard.shared.domain.LocationProvider
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

// Q13. The Android half of expect/actual. android.os.Build is available because this file is in androidMain.
actual fun deviceInfo() = DeviceInfo(
    model = "${Build.MANUFACTURER} ${Build.MODEL}",
    system = "Android ${Build.VERSION.RELEASE}",
)

// Q23. Filter Logcat with: tag:AccountDashboard
actual fun platformLog(message: String) {
    Log.d("AccountDashboard", message)
}

// Q16 + Q18. Android supplies the OkHttp engine and the Context-based classes.
actual val platformModule: Module = module {
    single<HttpClientEngine> { OkHttp.create() }
    single<KeyValueStore> { AndroidKeyValueStore(androidContext()) }
    single<LocationProvider> { AndroidLocationProvider(androidContext()) }
}
