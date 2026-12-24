package com.personalpay.core.bank

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProviderStatusMapperTest {
    private val request = BankPaymentRequest(
        id = "request-1",
        amountClp = 15_000L,
        beneficiaryName = "Titular de prueba",
        beneficiaryRut = "11.111.111-1",
        bankName = "Banco de prueba",
        accountType = "Cuenta corriente",
        accountNumber = "12345678",
        referenceCode = "PP-TEST123"
    )

    private fun result(
        status: String,
        providerReference: String? = null,
        bankTransactionReference: String? = null,
        requestId: String? = request.id
    ) = BackendPaymentResult.Success(
        requestId = requestId,
        providerReference = providerReference,
        authorizationUrl = null,
        status = status,
        bankTransactionReference = bankTransactionReference,
        updatedAtEpochMillis = 1234L,
        message = null
    )


    @Test fun mismatchedRequestIdIsRejected() {
        val error = org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            ProviderStatusMapper.apply(request, result("PENDING", requestId = "another-request"))
        }
        assertEquals(
            "La respuesta del backend no corresponde a esta solicitud.",
            error.message
        )
    }

    @Test fun missingRequestIdIsRejected() {
        val error = org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            ProviderStatusMapper.apply(request, result("PENDING", requestId = null))
        }
        assertEquals(
            "La respuesta del backend no incluye el identificador de solicitud.",
            error.message
        )
    }

    @Test fun pendingStatusMapsToProcessing() {
        val mapped = ProviderStatusMapper.apply(request, result("pending"))
        assertEquals(BankPaymentStatus.PROCESSING, mapped.status)
    }

    @Test fun confirmedWithoutBothReferencesDoesNotConfirmPayment() {
        val mapped = ProviderStatusMapper.apply(
            request,
            result("CONFIRMED", providerReference = "provider-1")
        )
        assertEquals(BankPaymentStatus.UNKNOWN, mapped.status)
        assertNull(mapped.bankTransactionReference)
    }

    @Test fun confirmedWithBothReferencesMapsToBankConfirmed() {
        val mapped = ProviderStatusMapper.apply(
            request,
            result("SETTLED", providerReference = "provider-1", bankTransactionReference = "bank-1")
        )
        assertEquals(BankPaymentStatus.BANK_CONFIRMED, mapped.status)
        assertEquals("provider-1", mapped.providerReference)
        assertEquals("bank-1", mapped.bankTransactionReference)
    }

    @Test fun failedStatusMapsToRejected() {
        assertEquals(
            BankPaymentStatus.REJECTED,
            ProviderStatusMapper.apply(request, result("FAILED")).status
        )
    }

    @Test fun unknownStatusRemainsUnknown() {
        assertEquals(
            BankPaymentStatus.UNKNOWN,
            ProviderStatusMapper.apply(request, result("NEW_PROVIDER_STATE")).status
        )
    }
}
