package com.gayatripatel.accountdashboard.shared.domain

// Q21. How do you handle exceptions across platforms?
// In practice: OkHttp, NSURLSession, Fused Location and CoreLocation all fail in their own way. Each one is translated
// at the edge into this ONE list, so screens and tests deal with six cases instead of dozens of native exceptions.
sealed class AppError(val userMessage: String) {
    data object Network : AppError("You are offline. Check your connection.")
    data class Server(val code: Int) : AppError("Our server has a problem ($code). Please try again.")
    data object BadData : AppError("We received something unexpected. Please update the app.")
    data object PermissionDenied : AppError("Location permission is off. You can enable it in Settings.")
    data object DeviceUnavailable : AppError("This device could not give a location.")
    data object Unknown : AppError("Something went wrong. Please try again.")
}

/** Carries an [AppError] through suspend functions. The original exception stays in [cause] for logs. */
class AppException(val error: AppError, cause: Throwable? = null) : Exception(error.userMessage, cause)
