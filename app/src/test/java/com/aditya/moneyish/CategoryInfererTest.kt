package com.aditya.moneyish

import com.aditya.moneyish.core.database.CategoryEntity
import com.aditya.moneyish.core.database.RecentNote
import com.aditya.moneyish.core.money.TransactionType
import com.aditya.moneyish.core.notifications.CategoryInferer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CategoryInfererTest {

    @Test
    fun wordBoundaryPreventsSubstringFalsePositives() {
        // "vi" must not match names/words like Ravi, Shivam, Movie
        assertNull(CategoryInferer.infer("Ravi", "Paid ₹250 to Ravi"))
        assertNull(CategoryInferer.infer("Shivam", "Paid ₹100 to Shivam"))
        assertEquals(2L, CategoryInferer.infer("Movie", "Paid ₹400 for Movie"))

        // "bus" must not match "Business"
        assertNull(CategoryInferer.infer("Business", "Paid ₹500 to Business"))

        // "bar" must not match "Barber"
        assertNull(CategoryInferer.infer("Barber", "Paid ₹200 to Barber"))

        // "care" / "med" must not falsely trigger on unrelated strings like Careem
        assertNull(CategoryInferer.infer("Careem", "Paid ₹150 to Careem"))

        // "City Taxi" must match Transport ("taxi" -> 3L), not Financial ("tax" -> 7L)
        assertEquals(3L, CategoryInferer.infer("City Taxi", "Paid ₹320 to City Taxi"))
    }

    @Test
    fun infersStarterIndianAndGlobalMerchants() {
        assertEquals(1L, CategoryInferer.infer("Swiggy", "Paid ₹350 to Swiggy"))
        assertEquals(5L, CategoryInferer.infer("Blinkit", "Paid ₹240 to Blinkit"))
        assertEquals(5L, CategoryInferer.infer("DMart", "Paid ₹1200 at DMart"))
        assertEquals(6L, CategoryInferer.infer("Bescom", "Paid ₹1450 to Bescom"))
        assertEquals(7L, CategoryInferer.infer("Zerodha", "Paid ₹5000 to Zerodha"))
        assertEquals(2L, CategoryInferer.infer("Netflix", "Paid ₹649 to Netflix"))
        assertEquals(4L, CategoryInferer.infer("Apollo Pharmacy", "Paid ₹410 to Apollo Pharmacy"))
        assertEquals(3L, CategoryInferer.infer("Uber", "Paid ₹199 to Uber"))
        assertNull(CategoryInferer.infer("Nitish Singg", "Paid ₹500 to Nitish Singg"))
    }

    @Test
    fun prioritizesHistoricalMerchantMatchesWithTokenOverlap() {
        val history = listOf(
            RecentNote(note = "Swiggy", categoryId = 1L, type = TransactionType.EXPENSE.name, lastUsed = 1_000L),
            RecentNote(note = "Blue Tokai Coffee", categoryId = 1L, type = TransactionType.EXPENSE.name, lastUsed = 900L),
            RecentNote(note = "Sneha", categoryId = 100L, type = TransactionType.INCOME.name, lastUsed = 800L),
        )

        // Exact normalized match
        assertEquals(
            1L,
            CategoryInferer.infer("swiggy", "Paid ₹200 to swiggy", emptyList(), history),
        )

        // Token overlap match ("Blue Tokai" matches "Blue Tokai Coffee")
        assertEquals(
            1L,
            CategoryInferer.infer("Blue Tokai", "Paid ₹280 to Blue Tokai", emptyList(), history),
        )

        // Income history does not hijack expense matching
        assertNull(
            CategoryInferer.infer("Sneha", "Paid ₹300 to Sneha", emptyList(), history),
        )
    }

    @Test
    fun matchesUserCreatedCustomCategoriesBeforeFallback() {
        val categories = listOf(
            CategoryEntity(id = 201L, name = "Coffee", type = TransactionType.EXPENSE.name, isUserCreated = true),
            CategoryEntity(id = 202L, name = "Pet Care", type = TransactionType.EXPENSE.name, isUserCreated = true),
            CategoryEntity(id = 203L, name = "Freelance", type = TransactionType.INCOME.name, isUserCreated = true),
        )

        assertEquals(
            201L,
            CategoryInferer.infer("Third Wave Coffee", "Paid ₹250 to Third Wave Coffee", categories, emptyList()),
        )
        assertEquals(
            202L,
            CategoryInferer.infer("Pet Care Clinic", "Paid ₹900 to Pet Care Clinic", categories, emptyList()),
        )
        // Income custom category shouldn't match for expense inference
        assertNull(
            CategoryInferer.infer("Freelance", "Paid ₹500 to Freelance", categories, emptyList()),
        )
    }
}
