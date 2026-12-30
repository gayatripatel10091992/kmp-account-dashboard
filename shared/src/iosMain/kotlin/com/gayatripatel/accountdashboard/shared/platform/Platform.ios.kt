package com.gayatripatel.accountdashboard.shared.platform

import com.gayatripatel.accountdashboard.shared.domain.KeyValueStore
import com.gayatripatel.accountdashboard.shared.domain.LocationProvider
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSUserDefaults
import platform.UIKit.UIDevice

// Q13. The iOS half of expect/actual. UIDevice is Apple's class, called straight from Kotlin.
actual fun deviceInfo() = DeviceInfo(
    model = UIDevice.currentDevice.model,
    system = "${UIDevice.currentDevice.systemName} ${UIDevice.currentDevice.systemVersion}",
)

// Q23. println from Kotlin/Native appears in the Xcode console.
actual fun platformLog(message: String) = println("AccountDashboard: $message")

// Q16 + Q18. iOS supplies the Darwin engine (NSURLSession) and the Foundation-based classes.
actual val platformModule: Module = module {
    single<HttpClientEngine> { Darwin.create() }
    single<KeyValueStore> { IosKeyValueStore() }
    single<LocationProvider> { IosLocationProvider() }
}

// Q10. iosMain may use Foundation, in the same way androidMain may use Context.
class IosKeyValueStore : KeyValueStore {
    private val defaults = NSUserDefaults.standardUserDefaults
    override fun read(key: String): String? = defaults.stringForKey(key)
    override fun write(key: String, value: String) = defaults.setObject(value, forKey = key)
}
