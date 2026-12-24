package com.personalpay.core.bank

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URI
import java.net.URLEncoder

/**
 * Android client for PersonalPay's own backend.
 *
 * The backend, not this app, holds provider credentials and talks to the regulated PSIP.
 * Empty baseUrl intentionally disables real payments.
 */
class BackendPsipGateway(
    private val baseUrl: String,
    private val accessToken: suspend () -> String?
) : BankPaymentGateway {
    override suspend fun createPaymentIntent(request: BankPaymentRequest): BackendPaymentResult =
        withContext(Dispatchers.IO) {
            if (!isConfigured()) return@withContext BackendPaymentResult.NotConfigured
            val token = accessToken() ?: return@withContext BackendPaymentResult.Unauthorized
            val body = JSONObject().apply {
                put("clientRequestId", request.id)
                put("amount", request.amountClp)
                put("currency", "CLP")
                put("beneficiary", JSONObject().apply {
                    put("bankName", request.bankName)
                    put("accountType", request.accountType)
                    put("accountNumber", request.accountNumber)
                    put("holderName", request.beneficiaryName)
                    put("holderRut", request.beneficiaryRut)
                })
                put("description", "PersonalPay ${request.referenceCode}")
            }
            execute("POST", "/v1/payment-intents", token, body)
        }

    override suspend fun getPaymentStatus(requestId: String): BackendPaymentResult =
        withContext(Dispatchers.IO) {
            if (!isConfigured()) return@withContext BackendPaymentResult.NotConfigured
            val token = accessToken() ?: return@withContext BackendPaymentResult.Unauthorized
            execute("GET", "/v1/payment-intents/${encode(requestId)}", token, null)
        }

    override suspend fun reconcile(requestId: String): BackendPaymentResult =
        withContext(Dispatchers.IO) {
            if (!isConfigured()) return@withContext BackendPaymentResult.NotConfigured
            val token = accessToken() ?: return@withContext BackendPaymentResult.Unauthorized
            execute("POST", "/v1/payment-intents/${encode(requestId)}/reconcile", token, JSONObject())
        }

    private fun isConfigured(): Boolean = runCatching {
        val uri = URI(baseUrl.trim())
        uri.scheme.equals("https", ignoreCase = true) &&
            !uri.host.isNullOrBlank() &&
            uri.rawUserInfo == null &&
            uri.rawQuery == null &&
            uri.rawFragment == null &&
            !uri.host.equals("YOUR_BACKEND", ignoreCase = true)
    }.getOrDefault(false)

    private fun execute(
        method: String,
        path: String,
        token: String,
        body: JSONObject?
    ): BackendPaymentResult {
        var connection: HttpURLConnection? = null
        return try {
            require(token.isNotBlank() && token.length <= 8_192) { "Token de acceso no válido" }
            connection = (URL(baseUrl.trimEnd('/') + path).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = 10_000
                readTimeout = 15_000
                instanceFollowRedirects = false
                useCaches = false
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Cache-Control", "no-store")
                setRequestProperty("Authorization", "Bearer $token")
                setRequestProperty("X-Request-Source", "PersonalPay-Android")
                if (body != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                }
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val raw = stream?.use { input ->
                val output = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8_192)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    require(total <= MAX_RESPONSE_BYTES) { "Respuesta demasiado grande" }
                    output.write(buffer, 0, count)
                }
                String(output.toByteArray(), Charsets.UTF_8)
            }.orEmpty()
            if (code == 401 || code == 403) return BackendPaymentResult.Unauthorized
            if (code in 300..399) return BackendPaymentResult.Failure("El backend rechazó una redirección por seguridad.")
            if (code !in 200..299) return BackendPaymentResult.Failure("Backend respondió HTTP $code.")
            require(raw.isNotBlank()) { "Respuesta vacía del backend" }
            val json = JSONObject(raw)
            BackendPaymentResult.Success(
                requestId = json.optString("clientRequestId").takeIf { it.isNotBlank() },
                providerReference = json.optString("providerReference").takeIf { it.isNotBlank() },
                authorizationUrl = json.optString("authorizationUrl").takeIf { it.startsWith("https://") },
                status = json.optString("status", "UNKNOWN"),
                bankTransactionReference = json.optString("bankTransactionReference").takeIf { it.isNotBlank() },
                updatedAtEpochMillis = json.optLong("updatedAtEpochMillis").takeIf { it > 0L },
                message = json.optString("message").takeIf { it.isNotBlank() }
            )
        } catch (_: Exception) {
            BackendPaymentResult.Failure("No fue posible comunicarse con el backend de PersonalPay.")
        } finally {
            connection?.disconnect()
        }
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, Charsets.UTF_8.name()).replace("+", "%20")

    private companion object {
        const val MAX_RESPONSE_BYTES = 1_048_576
    }
}

sealed interface BackendPaymentResult {
    data object NotConfigured : BackendPaymentResult
    data object Unauthorized : BackendPaymentResult
    data class Failure(val message: String) : BackendPaymentResult
    data class Success(
        val requestId: String?,
        val providerReference: String?,
        val authorizationUrl: String?,
        val status: String,
        val bankTransactionReference: String?,
        val updatedAtEpochMillis: Long?,
        val message: String?
    ) : BackendPaymentResult
}
