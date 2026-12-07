package com.example.finman.presentation.home

import com.example.finman.data.local.db.TransactionEntity
import com.example.finman.data.model.TransactionCategory
import com.example.finman.data.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CategorySpendTest {

    private fun tx(
        amount: Double,
        category: TransactionCategory,
        type: TransactionType = TransactionType.DEBIT,
        id: Long = 0
    ) = TransactionEntity(
        id = id,
        amount = amount,
        type = type,
        merchant = null,
        note = null,
        category = category,
        sourcePackage = "com.android.shell",
        timestamp = 1_700_000_000_000
    )

    @Test
    fun groupsByCategoryBiggestFirst() {
        val slices = categorySpend(
            listOf(
                tx(100.0, TransactionCategory.FOOD, id = 1),
                tx(50.0, TransactionCategory.FOOD, id = 2),
                tx(400.0, TransactionCategory.BILLS, id = 3),
                tx(25.0, TransactionCategory.TRAVEL, id = 4)
            )
        )

        assertEquals(listOf("BILLS", "FOOD", "TRAVEL"), slices.map { it.category })
        assertEquals(400.0, slices[0].amount, 0.001)
        assertEquals(150.0, slices[1].amount, 0.001)
        assertEquals(2, slices[1].count)
    }

    @Test
    fun creditsAreExcludedAndSharesCoverTheSpend() {
        val slices = categorySpend(
            listOf(
                tx(300.0, TransactionCategory.SHOPPING, id = 1),
                tx(100.0, TransactionCategory.FOOD, id = 2),
                tx(5000.0, TransactionCategory.TRANSFER, TransactionType.CREDIT, id = 3)
            )
        )

        assertEquals(2, slices.size)
        assertEquals(1.0f, slices.sumOf { it.share.toDouble() }.toFloat(), 0.001f)
        assertEquals(0.75f, slices[0].share, 0.001f)
    }

    @Test
    fun emptyWhenOnlyCreditsOrNothing() {
        assertTrue(categorySpend(emptyList()).isEmpty())
        assertTrue(
            categorySpend(
                listOf(tx(1000.0, TransactionCategory.TRANSFER, TransactionType.CREDIT))
            ).isEmpty()
        )
    }
}
