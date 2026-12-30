package com.gayatripatel.accountdashboard.shared.model

import kotlin.math.abs

// Q12. What should be inside commonMain?
// In practice: domain models like these. They import nothing from Android or iOS, so both apps speak the same language
// and a rule such as "money is stored in cents" can never differ between platforms.

/** Money in minor units (cents). Never a Double: 0.1 + 0.2 must not become 0.30000000000000004. */
data class Money(val cents: Long, val currency: String = "USD") {
    /** One formatter for both apps, so Android and iOS always show the same text. */
    fun formatted(): String {
        val symbol = if (currency == "USD") "$" else "$currency "
        val whole = (abs(cents) / 100).toString().reversed().chunked(3).joinToString(",").reversed()
        val fraction = (abs(cents) % 100).toString().padStart(2, '0')
        return (if (cents < 0) "-" else "") + symbol + whole + "." + fraction
    }
}

data class Profile(val name: String, val email: String) {
    val initials: String
        get() = name.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
}

enum class AccountType(val label: String) { CHECKING("Checking"), SAVINGS("Savings"), CREDIT("Credit card") }

data class Account(val id: String, val name: String, val type: AccountType, val lastFour: String, val balance: Money)

/** Called AccountTransaction because SwiftUI already has a type named Transaction. Shared names must suit both sides. */
data class AccountTransaction(
    val id: String,
    val merchant: String,
    val category: String,
    val date: String,
    val amount: Money,
) {
    val isIncome: Boolean get() = amount.cents > 0
}

data class Dashboard(val profile: Profile, val accounts: List<Account>, val transactions: List<AccountTransaction>)

data class GeoPoint(val latitude: Double, val longitude: Double)
