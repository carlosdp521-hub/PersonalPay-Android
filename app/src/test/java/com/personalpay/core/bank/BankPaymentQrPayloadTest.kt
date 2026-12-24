package com.personalpay.core.bank

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BankPaymentQrPayloadTest {
    @Test fun payloadContainsTransferDetailsAndIsExplicitlyManual() {
        val request = BankPaymentRequest(
            id = "qr-test",
            amountClp = 25_000L,
            beneficiaryName = "Persona de prueba",
            beneficiaryRut = "11.111.111-1",
            bankName = "Banco de prueba",
            accountType = "Cuenta vista",
            accountNumber = "123456789",
            referenceCode = "PP-ABC123"
        )

        val payload = request.toQrPayload()

        assertTrue(payload.startsWith("PERSONALPAY - TRANSFERENCIA MANUAL"))
        assertTrue(payload.contains("REFERENCIA: PP-ABC123"))
        assertTrue(payload.contains("MONTO CLP: 25000"))
        assertTrue(payload.contains("BENEFICIARIO: Persona de prueba"))
        assertTrue(payload.contains("RUT: 11.111.111-1"))
        assertTrue(payload.contains("BANCO: Banco de prueba"))
        assertTrue(payload.contains("TIPO CUENTA: Cuenta vista"))
        assertTrue(payload.contains("NUMERO CUENTA: 123456789"))
        assertFalse(payload.contains("https://"))
    }
}
