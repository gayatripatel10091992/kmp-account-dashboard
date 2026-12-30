package com.gayatripatel.accountdashboard.shared.platform

import com.gayatripatel.accountdashboard.shared.domain.AppError
import com.gayatripatel.accountdashboard.shared.domain.AppException
import com.gayatripatel.accountdashboard.shared.domain.LocationProvider
import com.gayatripatel.accountdashboard.shared.model.GeoPoint
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLAuthorizationStatusDenied
import platform.CoreLocation.kCLAuthorizationStatusNotDetermined
import platform.CoreLocation.kCLAuthorizationStatusRestricted
import platform.Foundation.NSError
import platform.darwin.NSObject

// Q15. How do you integrate native iOS APIs?
// In practice: Kotlin/Native calls CoreLocation directly, with no Swift wrapper. Apple answers through a delegate, and this
// class turns that callback into a suspend function, so shared code sees the same interface as on Android.
// (A Swift-only library works the other way round: a Swift class implements LocationProvider and is passed into Koin.)
class IosLocationProvider : LocationProvider {

    // CLLocationManager must be created and used on the main thread.
    override suspend fun current(): GeoPoint = withContext(Dispatchers.Main) {
        val manager = CLLocationManager()
        val delegate = Delegate()
        manager.delegate = delegate // a weak reference in Objective-C: `delegate` must stay alive until we finish
        try {
            withTimeoutOrNull(30_000) { delegate.answer.await() } ?: throw AppException(AppError.DeviceUnavailable)
        } finally {
            manager.stopUpdatingLocation()
            manager.delegate = null
        }
    }

    private class Delegate : NSObject(), CLLocationManagerDelegateProtocol {
        val answer = CompletableDeferred<GeoPoint>()

        // iOS calls this once when the delegate is set, and again after the user answers the permission question.
        override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) {
            when (manager.authorizationStatus) {
                kCLAuthorizationStatusNotDetermined -> manager.requestWhenInUseAuthorization()
                kCLAuthorizationStatusDenied, kCLAuthorizationStatusRestricted ->
                    answer.completeExceptionally(AppException(AppError.PermissionDenied))
                else -> manager.startUpdatingLocation()
            }
        }

        @OptIn(ExperimentalForeignApi::class)
        override fun locationManager(manager: CLLocationManager, didUpdateLocations: List<*>) {
            val place = didUpdateLocations.lastOrNull() as? CLLocation ?: return
            place.coordinate.useContents { answer.complete(GeoPoint(latitude, longitude)) }
        }

        // Q21. NSError becomes the same AppError that Android reports.
        override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) {
            platformLog("CoreLocation: ${didFailWithError.localizedDescription}") // often temporary, so keep waiting
        }
    }
}
