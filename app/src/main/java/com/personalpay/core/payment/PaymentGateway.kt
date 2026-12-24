package com.personalpay.core.payment

/**
 * Legacy SoftPOS contract retained only for migration history.
 * PersonalPay 0.6.0 no longer invokes this interface. The selected product direction
 * is bank transfer requests followed by a future authorized PSIP integration.
 */
@Deprecated("Replaced by core.bank.BankPaymentGateway")
interface PaymentGateway {
    suspend fun startContactlessPayment(request: PaymentRequest): PaymentResult
}

@Deprecated("Legacy SoftPOS model; use core.bank.BankPaymentGateway")
data class PaymentRequest(
    val amountMinor: Long,
    val currency: String = "CLP",
    val idempotencyKey: String
)

@Deprecated("Legacy SoftPOS model; use core.bank.PsipPaymentResult")
sealed interface PaymentResult {
    data class Approved(val providerTransactionId: String, val authorizationCode: String?) : PaymentResult
    data class Declined(val reason: String?) : PaymentResult
    data class Cancelled(val reason: String? = null) : PaymentResult
    data class Pending(val providerReference: String) : PaymentResult
    data class NotConfigured(val message: String) : PaymentResult
    data class Failed(val message: String) : PaymentResult
}
