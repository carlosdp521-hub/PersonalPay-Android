package com.personalpay.core.bank

import java.util.UUID

enum class BankPaymentStatus {
    CREATED,
    AWAITING_TRANSFER,
    REPORTED_BY_PAYER,
    MANUALLY_VERIFIED,
    AWAITING_AUTHORIZATION,
    PROCESSING,
    BANK_CONFIRMED,
    REJECTED,
    UNKNOWN,
    EXPIRED
}

data class BankPaymentRequest(
    val id: String = UUID.randomUUID().toString(),
    val amountClp: Long,
    val currency: String = "CLP",
    val beneficiaryName: String,
    val beneficiaryRut: String,
    val bankName: String,
    val accountType: String,
    val accountNumber: String,
    val referenceCode: String,
    val createdAtEpochMillis: Long = System.currentTimeMillis(),
    val expiresAtEpochMillis: Long = System.currentTimeMillis() + 24L * 60L * 60L * 1000L,
    val status: BankPaymentStatus = BankPaymentStatus.AWAITING_TRANSFER,
    val manuallyVerifiedAtEpochMillis: Long? = null,
    val verificationNote: String? = null,
    val providerReference: String? = null,
    val authorizationUrl: String? = null,
    val bankTransactionReference: String? = null,
    val providerUpdatedAtEpochMillis: Long? = null
)

/**
 * Plain UTF-8 text for ordinary QR-reader applications.
 * This is NOT a bank payment QR standard and cannot launch or prefill a bank app.
 */
fun BankPaymentRequest.toQrPayload(): String = buildString {
    append("PERSONALPAY - TRANSFERENCIA MANUAL\n")
    append("REFERENCIA: ").append(referenceCode).append('\n')
    append("MONTO CLP: ").append(amountClp).append('\n')
    append("BENEFICIARIO: ").append(beneficiaryName).append('\n')
    append("RUT: ").append(beneficiaryRut).append('\n')
    append("BANCO: ").append(bankName).append('\n')
    append("TIPO CUENTA: ").append(accountType).append('\n')
    append("NUMERO CUENTA: ").append(accountNumber)
}
