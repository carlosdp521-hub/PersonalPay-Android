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

/** Validate a locally stored manual payment request without implying bank settlement. */
fun BankPaymentRequest.validateForStorage() {
    require(id.isNotBlank()) { "El identificador de la solicitud no puede estar vacío." }
    require(amountClp > 0L) { "El monto debe ser mayor que cero." }
    require(currency == "CLP") { "La moneda de la solicitud debe ser CLP." }
    require(beneficiaryName.isNotBlank()) { "El nombre del beneficiario no puede estar vacío." }
    require(beneficiaryRut.isNotBlank()) { "El RUT del beneficiario no puede estar vacío." }
    require(bankName.isNotBlank()) { "El banco no puede estar vacío." }
    require(accountType.isNotBlank()) { "El tipo de cuenta no puede estar vacío." }
    require(accountNumber.isNotBlank()) { "El número de cuenta no puede estar vacío." }
    require(referenceCode.isNotBlank()) { "La referencia no puede estar vacía." }
    require(createdAtEpochMillis >= 0L) { "La fecha de creación no es válida." }
    require(expiresAtEpochMillis > createdAtEpochMillis) { "La fecha de expiración debe ser posterior a la creación." }
    require(manuallyVerifiedAtEpochMillis == null || manuallyVerifiedAtEpochMillis >= 0L) {
        "La fecha de verificación manual no es válida."
    }
    require(providerUpdatedAtEpochMillis == null || providerUpdatedAtEpochMillis >= 0L) {
        "La fecha de actualización del proveedor no es válida."
    }
    if (status == BankPaymentStatus.BANK_CONFIRMED) {
        require(!providerReference.isNullOrBlank() && !bankTransactionReference.isNullOrBlank()) {
            "Una confirmación bancaria requiere referencias verificables del proveedor y de la transacción."
        }
    }
}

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
