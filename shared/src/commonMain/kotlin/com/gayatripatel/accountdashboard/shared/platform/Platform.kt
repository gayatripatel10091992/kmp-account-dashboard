package com.gayatripatel.accountdashboard.shared.platform

import org.koin.core.module.Module

// Q13. What is expect/actual?
// In practice: "I expect every platform to tell me the device name." The compiler refuses to build a target that has no
// `actual`. Good for small values and factories like these three. For a service with behaviour (location, storage) this
// project uses an interface plus DI instead, because an interface can be replaced by a fake in tests.
data class DeviceInfo(val model: String, val system: String)

expect fun deviceInfo(): DeviceInfo

/** Q23. Logcat on Android, NSLog (Xcode console and Console.app) on iOS. */
expect fun platformLog(message: String)

/** Q16. The dependencies only a platform can create. See di/SharedModule.kt. */
expect val platformModule: Module
