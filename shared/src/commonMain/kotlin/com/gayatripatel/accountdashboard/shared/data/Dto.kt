package com.gayatripatel.accountdashboard.shared.data

import com.gayatripatel.accountdashboard.shared.model.Account
import com.gayatripatel.accountdashboard.shared.model.AccountTransaction
import com.gayatripatel.accountdashboard.shared.model.AccountType
import com.gayatripatel.accountdashboard.shared.model.Dashboard
import com.gayatripatel.accountdashboard.shared.model.Money
import com.gayatripatel.accountdashboard.shared.model.Profile
import kotlinx.serialization.Serializable

// Q12 + Q18. kotlinx.serialization is multiplatform, so the JSON models live in commonMain.
// (Gson and Moshi are JVM libraries: they would compile for Android and break the iOS target. See Q86.)
@Serializable
data class DashboardDto(val profile: ProfileDto, val accounts: List<AccountDto>, val transactions: List<TransactionDto>)

@Serializable
data class ProfileDto(val name: String, val email: String)

@Serializable
data class AccountDto(val id: String, val name: String, val type: String, val lastFour: String, val balanceCents: Long)

@Serializable
data class TransactionDto(val id: String, val merchant: String, val category: String, val date: String, val amountCents: Long)

/** The server's shape stops here. If a field is renamed, only this file changes. */
fun DashboardDto.toDomain() = Dashboard(
    profile = profile.toDomain(),
    accounts = accounts.map {
        Account(it.id, it.name, AccountType.entries.firstOrNull { t -> t.name.equals(it.type, true) } ?: AccountType.CHECKING, it.lastFour, Money(it.balanceCents))
    },
    transactions = transactions.map { AccountTransaction(it.id, it.merchant, it.category, it.date, Money(it.amountCents)) }
        .sortedByDescending { it.date },
)

fun ProfileDto.toDomain() = Profile(name, email)
