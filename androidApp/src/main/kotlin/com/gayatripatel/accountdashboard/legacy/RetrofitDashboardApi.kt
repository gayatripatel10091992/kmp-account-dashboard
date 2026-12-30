package com.gayatripatel.accountdashboard.legacy

import com.gayatripatel.accountdashboard.shared.data.DashboardApi
import com.gayatripatel.accountdashboard.shared.data.DashboardDto
import com.gayatripatel.accountdashboard.shared.di.DEFAULT_BASE_URL
import com.gayatripatel.accountdashboard.shared.domain.AppError
import com.gayatripatel.accountdashboard.shared.domain.AppException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import org.koin.core.module.Module
import org.koin.dsl.module
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET
import java.io.IOException

internal interface DashboardService {
    @GET("dashboard.json")
    suspend fun dashboard(): DashboardDto
}

// Q19. Can Retrofit be shared between Android and iOS?
// No: Retrofit depends on Java reflection and OkHttp, so it only runs on the JVM and Android. That is why this file is in
// androidApp and not in commonMain.
//
// Q25. How do you migrate an existing Android app to KMP?
// In practice: one replaceable piece at a time. The old client first implements the NEW shared interface. Everything else
// can then move to shared code while the app keeps shipping with Retrofit, and one flag switches to Ktor (or back).
class RetrofitDashboardApi(baseUrl: String) : DashboardApi {
    private val service = Retrofit.Builder()
        .baseUrl("${baseUrl.trimEnd('/')}/")
        .addConverterFactory(Json { ignoreUnknownKeys = true }.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(DashboardService::class.java)

    // Q21. The old client must report the same shared errors as the new one.
    override suspend fun dashboard(): DashboardDto = try {
        service.dashboard()
    } catch (e: HttpException) {
        throw AppException(AppError.Server(e.code()), e)
    } catch (e: SerializationException) {
        throw AppException(AppError.BadData, e)
    } catch (e: IOException) {
        throw AppException(AppError.Network, e)
    }
}

/** Loaded after the shared module, so its DashboardApi replaces the Ktor one. */
val legacyNetworkModule: Module = module {
    single<DashboardApi> { RetrofitDashboardApi(DEFAULT_BASE_URL) }
}
