package com.personalpay.core.bank

/**
 * App-to-PersonalPay-backend contract.
 * The backend is responsible for communicating with a contracted PSIP provider.
 */
interface BankPaymentGateway {
    suspend fun createPaymentIntent(request: BankPaymentRequest): BackendPaymentResult
    suspend fun getPaymentStatus(requestId: String): BackendPaymentResult
    suspend fun reconcile(requestId: String): BackendPaymentResult
}

/** Safe default until backend URL, authentication and an approved provider are configured. */
class UnconfiguredPsipGateway : BankPaymentGateway {
    override suspend fun createPaymentIntent(request: BankPaymentRequest): BackendPaymentResult =
        BackendPaymentResult.NotConfigured

    override suspend fun getPaymentStatus(requestId: String): BackendPaymentResult =
        BackendPaymentResult.NotConfigured

    override suspend fun reconcile(requestId: String): BackendPaymentResult =
        BackendPaymentResult.NotConfigured
}
