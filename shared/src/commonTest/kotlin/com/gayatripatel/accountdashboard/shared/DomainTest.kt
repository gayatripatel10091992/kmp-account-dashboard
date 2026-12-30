package com.gayatripatel.accountdashboard.shared

import com.gayatripatel.accountdashboard.shared.data.toDomain
import com.gayatripatel.accountdashboard.shared.domain.SearchTransactions
import com.gayatripatel.accountdashboard.shared.domain.SummariseDashboard
import com.gayatripatel.accountdashboard.shared.domain.ValidateProfile
import com.gayatripatel.accountdashboard.shared.model.Money
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

// Q24. Written once in commonTest, run on the JVM (testDebugUnitTest) and on the iOS simulator (iosX64Test).
class DomainTest {
    @Test
    fun moneyIsFormattedTheSameOnEveryPlatform() {
        assertEquals("$0.00", Money(0).formatted())
        assertEquals("$0.05", Money(5).formatted())
        assertEquals("-$250.50", Money(-25_050).formatted())
        assertEquals("$1,234,567.89", Money(123_456_789).formatted())
    }

    @Test
    fun summaryAddsAccountsAndRanksSpending() {
        val summary = SummariseDashboard()(sample.toDomain())
        assertEquals(74_950, summary.total.cents)
        assertEquals(500_000, summary.income.cents)
        assertEquals(8_000, summary.spent.cents)
        assertEquals(listOf("Food", "Travel"), summary.byCategory.map { it.category })
        assertEquals(0.75f, summary.byCategory.first().share)
    }

    @Test
    fun summaryWithNoSpendingDoesNotDivideByZero() {
        val summary = SummariseDashboard()(sample.toDomain().copy(transactions = emptyList()))
        assertTrue(summary.byCategory.isEmpty())
    }

    @Test
    fun searchMatchesMerchantAndCategory() {
        val items = sample.toDomain().transactions
        assertEquals(listOf("t1"), SearchTransactions()(items, " grocery ").map { it.id })
        assertEquals(listOf("t3"), SearchTransactions()(items, "TRAVEL").map { it.id })
        assertEquals(3, SearchTransactions()(items, "").size)
    }

    @Test
    fun profileValidation() {
        val validate = ValidateProfile()
        assertTrue(validate("Maya Rivera", "maya@example.com").isValid)
        assertNotNull(validate(" ", "maya@example.com").name)
        listOf("", "maya", "maya@", "maya@example", "ma ya@example.com", "a@b..c").forEach {
            assertNotNull(validate("Maya", it).email, "should reject '$it'")
        }
    }
}
