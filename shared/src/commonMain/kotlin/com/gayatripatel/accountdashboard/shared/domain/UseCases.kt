package com.gayatripatel.accountdashboard.shared.domain

import com.gayatripatel.accountdashboard.shared.model.AccountTransaction
import com.gayatripatel.accountdashboard.shared.model.Dashboard
import com.gayatripatel.accountdashboard.shared.model.Money

// Q6. Why choose Kotlin Multiplatform over two separate native apps?
// In practice: every rule in this file exists ONCE. With two native apps, "how is the total calculated?" and "is this
// email valid?" would be written, tested and fixed twice, and would slowly drift apart.

data class CategorySpend(val category: String, val spent: Money, /** 0..1 of all spending */ val share: Float)

data class Summary(val total: Money, val income: Money, val spent: Money, val byCategory: List<CategorySpend>)

class SummariseDashboard {
    operator fun invoke(dashboard: Dashboard): Summary {
        val out = dashboard.transactions.filter { it.amount.cents < 0 }
        val spent = out.sumOf { -it.amount.cents }
        val categories = out.groupBy { it.category }
            .map { (category, items) ->
                val cents = items.sumOf { -it.amount.cents }
                CategorySpend(category, Money(cents), cents.toFloat() / spent)
            }
            .sortedByDescending { it.spent.cents }
        return Summary(
            total = Money(dashboard.accounts.sumOf { it.balance.cents }),
            income = Money(dashboard.transactions.filter { it.isIncome }.sumOf { it.amount.cents }),
            spent = Money(spent),
            byCategory = categories,
        )
    }
}

class SearchTransactions {
    operator fun invoke(items: List<AccountTransaction>, query: String): List<AccountTransaction> {
        val text = query.trim()
        if (text.isEmpty()) return items
        return items.filter { it.merchant.contains(text, ignoreCase = true) || it.category.contains(text, ignoreCase = true) }
    }
}

data class ProfileErrors(val name: String? = null, val email: String? = null) {
    val isValid: Boolean get() = name == null && email == null
}

/** Q12. Shared validation: the same message appears under the same field on both platforms. */
class ValidateProfile {
    private val emailPattern = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s.]{2,}$")

    operator fun invoke(name: String, email: String) = ProfileErrors(
        name = if (name.trim().length < 2) "Enter your full name" else null,
        email = if (!emailPattern.matches(email.trim())) "Enter a valid email, like name@example.com" else null,
    )
}
