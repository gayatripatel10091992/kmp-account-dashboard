package com.gayatripatel.accountdashboard.shared.data

import com.gayatripatel.accountdashboard.shared.domain.AppError
import com.gayatripatel.accountdashboard.shared.domain.AppException
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.request.get
import io.ktor.http.ContentType
import io.ktor.serialization.ContentConvertException
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Q19. This interface is also what lets an old Retrofit client and the new Ktor client replace each other. */
interface DashboardApi {
    suspend fun dashboard(): DashboardDto
}

val appJson = Json { ignoreUnknownKeys = true }

// Q18. How do you implement networking in KMP?
// In practice: ONE client setup in commonMain (JSON, timeout, retry, logging). Only the engine differs, and it is passed
// in: OkHttp on Android, Darwin (NSURLSession) on iOS, MockEngine in tests.
fun createHttpClient(engine: HttpClientEngine, writeLog: (String) -> Unit = {}): HttpClient {
    val setup: HttpClientConfig<*>.() -> Unit = {
        expectSuccess = true // a 4xx or 5xx reply becomes an exception, translated below (Q21)
        install(ContentNegotiation) {
            json(appJson)
            json(appJson, ContentType.Text.Plain) // GitHub serves raw JSON files as text/plain
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 15_000
            connectTimeoutMillis = 10_000
        }
        install(HttpRequestRetry) {
            retryOnServerErrors(maxRetries = 2)
            exponentialDelay()
        }
        // Q23. How do you debug a KMP app? One network log for both platforms: Logcat on Android, the Xcode console on
        // iOS. INFO logs the URL and status only, so no personal data reaches the logs.
        install(Logging) {
            level = LogLevel.INFO
            logger = object : Logger {
                override fun log(message: String) = writeLog(message)
            }
        }
    }
    return HttpClient(engine, setup)
}

class KtorDashboardApi(private val client: HttpClient, private val baseUrl: String) : DashboardApi {
    override suspend fun dashboard(): DashboardDto = translatingErrors {
        client.get("${baseUrl.trimEnd('/')}/dashboard.json").body()
    }
}

/** Q21. The single place where network exceptions become [AppError]. */
private suspend fun <T> translatingErrors(block: suspend () -> T): T = try {
    block()
} catch (e: CancellationException) {
    throw e // Q20. never swallow cancellation: the user simply left the screen
} catch (e: ResponseException) {
    throw AppException(AppError.Server(e.response.status.value), e)
} catch (e: ContentConvertException) {
    throw AppException(AppError.BadData, e)
} catch (e: SerializationException) {
    throw AppException(AppError.BadData, e)
} catch (e: IOException) {
    throw AppException(AppError.Network, e) // no internet, DNS failure or timeout, on both engines
}
