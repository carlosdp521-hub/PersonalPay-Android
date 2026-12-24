package com.personalpay.core.bank

import java.util.Locale

/**
 * Maps authenticated backend results into local states.
 * A client-side "success" or payer screenshot is never enough to mark BANK_CONFIRMED.
 */
object ProviderStatusMapper {
    fun apply(
        request: BankPaymentRequest,
        result: BackendPaymentResult.Success
    ): BankPaymentRequest {
        require(!result.requestId.isNullOrBlank()) {
            "La respuesta del backend no incluye el identificador de solicitud."
        }
        require(result.requestId == request.id) {
            "La respuesta del backend no corresponde a esta solicitud."
        }

        val normalized = result.status.trim().uppercase(Locale.ROOT)
        val mapped = when (normalized) {
            "CREATED", "AWAITING_AUTHORIZATION" -> BankPaymentStatus.AWAITING_AUTHORIZATION
            "PROCESSING", "PENDING" -> BankPaymentStatus.PROCESSING
            "CONFIRMED", "SETTLED" -> {
                if (!result.bankTransactionReference.isNullOrBlank() &&
                    !result.providerReference.isNullOrBlank()
                ) BankPaymentStatus.BANK_CONFIRMED else BankPaymentStatus.UNKNOWN
            }
            "REJECTED", "DECLINED", "FAILED" -> BankPaymentStatus.REJECTED
            "EXPIRED" -> BankPaymentStatus.EXPIRED
            else -> BankPaymentStatus.UNKNOWN
        }
        return request.copy(
            status = mapped,
            providerReference = result.providerReference ?: request.providerReference,
            authorizationUrl = result.authorizationUrl ?: request.authorizationUrl,
            bankTransactionReference = if (mapped == BankPaymentStatus.BANK_CONFIRMED)
                result.bankTransactionReference else request.bankTransactionReference,
            providerUpdatedAtEpochMillis = result.updatedAtEpochMillis
        )
    }
}
