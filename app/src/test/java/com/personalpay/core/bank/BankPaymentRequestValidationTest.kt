package com.personalpay.core.bank

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFailsWith
import org.junit.Test

class BankPaymentRequestValidationTest {
    private fun validRequest() = BankPaymentRequest(
        amountClp = 15000L,
        beneficiaryName = "Persona de prueba",
        beneficiaryRut = "11.111.111-1",
        bankName = "Banco de prueba",
        accountType = "Cuenta corriente",
        accountNumber = "12345678",
        referenceCode = "PP-TEST-001",
        createdAtEpochMillis = 1_000L,
        expiresAtEpochMillis = 2_000L
    )

    @Test fun acceptsValidManualRequest() {
        validRequest().validateForStorage()
    }

    @Test fun rejectsZeroOrNegativeAmount() {
        assertFailsWith<IllegalArgumentException> { validRequest().copy(amountClp = 0L).validateForStorage() }
        assertFailsWith<IllegalArgumentException> { validRequest().copy(amountClp = -1L).validateForStorage() }
    }

    @Test fun rejectsBlankRequiredFields() {
        assertFailsWith<IllegalArgumentException> { validRequest().copy(id = " ").validateForStorage() }
        assertFailsWith<IllegalArgumentException> { validRequest().copy(beneficiaryName = " ").validateForStorage() }
        assertFailsWith<IllegalArgumentException> { validRequest().copy(referenceCode = "").validateForStorage() }
    }

    @Test fun rejectsInvalidDatesAndCurrency() {
        assertFailsWith<IllegalArgumentException> { validRequest().copy(createdAtEpochMillis = -1L).validateForStorage() }
        assertFailsWith<IllegalArgumentException> { validRequest().copy(expiresAtEpochMillis = 1_000L).validateForStorage() }
        assertFailsWith<IllegalArgumentException> { validRequest().copy(currency = "USD").validateForStorage() }
    }

    @Test fun bankConfirmedRequiresProviderAndTransactionReferences() {
        assertFailsWith<IllegalArgumentException> {
            validRequest().copy(status = BankPaymentStatus.BANK_CONFIRMED).validateForStorage()
        }
        validRequest().copy(
            status = BankPaymentStatus.BANK_CONFIRMED,
            providerReference = "provider-1",
            bankTransactionReference = "bank-tx-1"
        ).validateForStorage()
    }
}
