package com.gayatripatel.accountdashboard.shared.platform

import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager.PERMISSION_GRANTED
import androidx.core.content.ContextCompat
import com.gayatripatel.accountdashboard.shared.domain.AppError
import com.gayatripatel.accountdashboard.shared.domain.AppException
import com.gayatripatel.accountdashboard.shared.domain.LocationProvider
import com.gayatripatel.accountdashboard.shared.model.GeoPoint
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

// Q14. How do you integrate native Android APIs?
// In practice: the Fused Location Provider lives here, behind the shared LocationProvider interface. The permission DIALOG
// belongs to the UI (ProfileScreen in ui/Screens.kt); this class only checks the result and reports it as an AppError (Q21).
class AndroidLocationProvider(private val context: Context) : LocationProvider {
    private val client by lazy { LocationServices.getFusedLocationProviderClient(context) }

    @SuppressLint("MissingPermission") // checked in the first lines
    override suspend fun current(): GeoPoint {
        val fine = isGranted(ACCESS_FINE_LOCATION)
        // Since Android 12 the user may allow only the approximate location, which is enough for this screen.
        if (!fine && !isGranted(ACCESS_COARSE_LOCATION)) throw AppException(AppError.PermissionDenied)

        val priority = if (fine) Priority.PRIORITY_HIGH_ACCURACY else Priority.PRIORITY_BALANCED_POWER_ACCURACY
        val stop = CancellationTokenSource()
        val place = try {
            withTimeoutOrNull(20_000) { client.getCurrentLocation(priority, stop.token).await() }
        } catch (e: ApiException) {
            throw AppException(AppError.DeviceUnavailable, e) // for example a phone without Google Play services
        } finally {
            stop.cancel() // stop the radio when the user leaves or time runs out
        }
        return place?.let { GeoPoint(it.latitude, it.longitude) } ?: throw AppException(AppError.DeviceUnavailable)
    }

    private fun isGranted(permission: String) = ContextCompat.checkSelfPermission(context, permission) == PERMISSION_GRANTED
}
