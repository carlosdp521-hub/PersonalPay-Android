package cl.personalpay.psip

/**
 * Server-side provider contract. Implement this with the official API/SDK of the PSIP
 * selected and contractually approved for PersonalPay. Never implement with scraping.
 */
interface PsipProviderAdapter {
    suspend fun createPayment(command: CreateProviderPayment): ProviderPayment
    suspend fun getPayment(providerReference: String): ProviderPayment
    suspend fun verifyWebhook(headers: Map<String, String>, rawBody: ByteArray): VerifiedProviderEvent
    suspend fun reconcile(fromEpochMillis: Long, toEpochMillis: Long): List<ProviderPayment>
}

data class CreateProviderPayment(
    val clientRequestId: String,
    val amountClp: Long,
    val currency: String,
    val beneficiaryReference: String,
    val description: String,
    val idempotencyKey: String
)

data class ProviderPayment(
    val providerReference: String,
    val status: String,
    val authorizationUrl: String?,
    val bankTransactionReference: String?,
    val amountClp: Long,
    val currency: String,
    val beneficiaryReference: String,
    val updatedAtEpochMillis: Long
)

data class VerifiedProviderEvent(
    val eventId: String,
    val providerReference: String,
    val status: String,
    val occurredAtEpochMillis: Long,
    val rawPayloadSha256: String
)
