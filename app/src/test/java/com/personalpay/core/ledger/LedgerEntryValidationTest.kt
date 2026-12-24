package com.personalpay.core.ledger

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class LedgerEntryValidationTest {
    private fun entry(
        amount: Long = 1000L,
        category: String = "Alimentación",
        id: String = "entry-1",
        createdAt: Long = 1L
    ) = LedgerEntry(
        id = id, type = LedgerType.EXPENSE, amountClp = amount,
        category = category, createdAtEpochMillis = createdAt
    )

    @Test fun acceptsValidPositiveClpEntry() {
        val value = entry()
        value.validateForStorage()
        assertEquals(1000L, value.amountClp)
    }

    @Test fun rejectsZeroOrNegativeAmount() {
        assertThrows(IllegalArgumentException::class.java) { entry(amount = 0L).validateForStorage() }
        assertThrows(IllegalArgumentException::class.java) { entry(amount = -1L).validateForStorage() }
    }

    @Test fun rejectsBlankCategoryAndId() {
        assertThrows(IllegalArgumentException::class.java) { entry(category = "  ").validateForStorage() }
        assertThrows(IllegalArgumentException::class.java) { entry(id = "").validateForStorage() }
    }

    @Test fun rejectsNegativeTimestamp() {
        assertThrows(IllegalArgumentException::class.java) { entry(createdAt = -1L).validateForStorage() }
    }
}
