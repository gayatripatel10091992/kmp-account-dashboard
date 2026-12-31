package com.gayatripatel.accountdashboard.shared

import com.gayatripatel.accountdashboard.shared.data.AccountDto
import com.gayatripatel.accountdashboard.shared.data.DashboardApi
import com.gayatripatel.accountdashboard.shared.data.DashboardDto
import com.gayatripatel.accountdashboard.shared.data.ProfileDto
import com.gayatripatel.accountdashboard.shared.data.TransactionDto
import com.gayatripatel.accountdashboard.shared.domain.KeyValueStore
import com.gayatripatel.accountdashboard.shared.domain.LocationProvider
import com.gayatripatel.accountdashboard.shared.model.GeoPoint

// Q24. How do you test shared KMP business logic?
// In practice: hand-written fakes, because MockK and Mockito need the JVM and would not run on the iOS simulator.

class FakeApi(var answer: suspend () -> DashboardDto = { sample }) : DashboardApi {
    var calls = 0
    override suspend fun dashboard(): DashboardDto {
        calls++
        return answer()
    }
}

class FakeStore : KeyValueStore {
    val values = mutableMapOf<String, String>()
    var failWrites = false
    override fun read(key: String) = values[key]
    override fun write(key: String, value: String) {
        check(!failWrites) { "storage is full" }
        values[key] = value
    }
}

class FakeLocation(var answer: suspend () -> GeoPoint = { GeoPoint(37.7749, -122.4194) }) : LocationProvider {
    override suspend fun current() = answer()
}

val sample = DashboardDto(
    profile = ProfileDto("Maya Rivera", "maya@example.com"),
    accounts = listOf(
        AccountDto("a1", "Everyday", "checking", "1111", 100_000),
        AccountDto("a2", "Card", "credit", "2222", -25_050),
    ),
    transactions = listOf(
        TransactionDto("t1", "Corner Grocery", "Food", "2026-12-20", -6_000),
        TransactionDto("t2", "Salary", "Income", "2026-12-28", 500_000),
        TransactionDto("t3", "City Metro", "Travel", "2026-12-22", -2_000),
    ),
)
