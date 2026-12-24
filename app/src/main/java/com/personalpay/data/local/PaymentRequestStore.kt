package com.personalpay.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import com.personalpay.core.bank.BankPaymentRequest
import com.personalpay.core.bank.BankPaymentStatus
import com.personalpay.core.bank.validateForStorage

/** Encrypted local prototype storage. Production must use an authenticated backend and audit log. */
class PaymentRequestStore(context: Context) {
    private val prefs = context.getSharedPreferences("personalpay_payment_requests", Context.MODE_PRIVATE)

    @Synchronized
    fun getAll(): List<BankPaymentRequest> {
        val encrypted = prefs.getString(KEY_REQUESTS, null) ?: return emptyList()
        return try {
            val payload = Base64.decode(encrypted, Base64.NO_WRAP)
            require(payload.size > IV_LENGTH) { "Contenido cifrado incompleto" }
            val iv = payload.copyOfRange(0, IV_LENGTH)
            val cipherText = payload.copyOfRange(IV_LENGTH, payload.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            val array = JSONArray(String(cipher.doFinal(cipherText), Charsets.UTF_8))
            (0 until array.length()).map { index ->
                fromJson(array.getJSONObject(index)).also { it.validateForStorage() }
            }.sortedByDescending { it.createdAtEpochMillis }
        } catch (error: Exception) {
            throw IllegalStateException("No se pudieron leer las solicitudes de pago. Los datos originales se conservaron y se bloquearon las escrituras para evitar sobrescribirlos.", error)
        }
    }

    @Synchronized
    fun save(request: BankPaymentRequest) {
        request.validateForStorage()
        val current = getAll().filterNot { it.id == request.id }.toMutableList()
        current.add(request)
        val array = JSONArray()
        current.forEach { it.validateForStorage(); array.put(toJson(it)) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.iv + cipher.doFinal(array.toString().toByteArray(Charsets.UTF_8))
        if (!prefs.edit().putString(KEY_REQUESTS, Base64.encodeToString(encrypted, Base64.NO_WRAP)).commit()) {
            throw IllegalStateException("No se pudo confirmar la escritura del almacenamiento local.")
        }
    }

    private fun toJson(item: BankPaymentRequest) = JSONObject().apply {
        put("id", item.id)
        put("amountClp", item.amountClp)
        put("currency", item.currency)
        put("beneficiaryName", item.beneficiaryName)
        put("beneficiaryRut", item.beneficiaryRut)
        put("bankName", item.bankName)
        put("accountType", item.accountType)
        put("accountNumber", item.accountNumber)
        put("referenceCode", item.referenceCode)
        put("createdAtEpochMillis", item.createdAtEpochMillis)
        put("expiresAtEpochMillis", item.expiresAtEpochMillis)
        put("status", item.status.name)
        put("manuallyVerifiedAtEpochMillis", item.manuallyVerifiedAtEpochMillis ?: JSONObject.NULL)
        put("verificationNote", item.verificationNote ?: JSONObject.NULL)
        put("providerReference", item.providerReference ?: JSONObject.NULL)
        put("authorizationUrl", item.authorizationUrl ?: JSONObject.NULL)
        put("bankTransactionReference", item.bankTransactionReference ?: JSONObject.NULL)
        put("providerUpdatedAtEpochMillis", item.providerUpdatedAtEpochMillis ?: JSONObject.NULL)
    }

    private fun fromJson(json: JSONObject) = BankPaymentRequest(
        id = json.getString("id"),
        amountClp = json.getLong("amountClp"),
        currency = json.optString("currency", "CLP"),
        beneficiaryName = json.getString("beneficiaryName"),
        beneficiaryRut = json.getString("beneficiaryRut"),
        bankName = json.getString("bankName"),
        accountType = json.getString("accountType"),
        accountNumber = json.getString("accountNumber"),
        referenceCode = json.getString("referenceCode"),
        createdAtEpochMillis = json.getLong("createdAtEpochMillis"),
        expiresAtEpochMillis = json.getLong("expiresAtEpochMillis"),
        status = BankPaymentStatus.valueOf(json.getString("status")),
        manuallyVerifiedAtEpochMillis = if (json.isNull("manuallyVerifiedAtEpochMillis")) null else json.getLong("manuallyVerifiedAtEpochMillis"),
        verificationNote = if (json.isNull("verificationNote")) null else json.getString("verificationNote"),
        providerReference = if (json.isNull("providerReference")) null else json.getString("providerReference"),
        authorizationUrl = if (json.isNull("authorizationUrl")) null else json.getString("authorizationUrl"),
        bankTransactionReference = if (json.isNull("bankTransactionReference")) null else json.getString("bankTransactionReference"),
        providerUpdatedAtEpochMillis = if (json.isNull("providerUpdatedAtEpochMillis")) null else json.getLong("providerUpdatedAtEpochMillis")
    )

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    companion object {
        private const val KEY_REQUESTS = "requests_encrypted"
        private const val KEY_ALIAS = "personalpay_payment_requests_key"
        private const val IV_LENGTH = 12
    }
}
