package com.personalpay.core.bank

import org.junit.Assert.fail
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

    private fun assertInvalid(block: () -> Unit) {
        try {
            block()
            fail("Se esperaba IllegalArgumentException")
        } catch (_: IllegalArgumentException) {
            // Expected validation failure.
        }
    }

    @Test fun acceptsValidManualRequest() {
        validRequest().validateForStorage()
    }

    @Test fun rejectsZeroOrNegativeAmount() {
        assertInvalid { validRequest().copy(amountClp = 0L).validateForStorage() }
        assertInvalid { validRequest().copy(amountClp = -1L).validateForStorage() }
    }

    @Test fun rejectsBlankRequiredFields() {
        assertInvalid { validRequest().copy(id = " ").validateForStorage() }
        assertInvalid { validRequest().copy(beneficiaryName = " ").validateForStorage() }
        assertInvalid { validRequest().copy(referenceCode = "").validateForStorage() }
    }

    @Test fun rejectsInvalidDatesAndCurrency() {
        assertInvalid { validRequest().copy(createdAtEpochMillis = -1L).validateForStorage() }
        assertInvalid { validRequest().copy(expiresAtEpochMillis = 1_000L).validateForStorage() }
        assertInvalid { validRequest().copy(currency = "USD").validateForStorage() }
    }

    @Test fun bankConfirmedRequiresProviderAndTransactionReferences() {
        assertInvalid {
            validRequest().copy(status = BankPaymentStatus.BANK_CONFIRMED).validateForStorage()
        }
        validRequest().copy(
            status = BankPaymentStatus.BANK_CONFIRMED,
            providerReference = "provider-1",
            bankTransactionReference = "bank-tx-1"
        ).validateForStorage()
    }
}
