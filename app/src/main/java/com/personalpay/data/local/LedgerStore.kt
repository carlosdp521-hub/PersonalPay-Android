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
import com.personalpay.core.ledger.LedgerEntry
import com.personalpay.core.ledger.LedgerType
import com.personalpay.core.ledger.validateForStorage

/** Encrypted on-device ledger. Entries are personal records, not bank-confirmed balances. */
class LedgerStore(context: Context) {
    private val prefs = context.getSharedPreferences("personalpay_ledger", Context.MODE_PRIVATE)

    fun getAll(): List<LedgerEntry> {
        val encoded = prefs.getString(KEY_ENTRIES, null) ?: return emptyList()
        return try {
            val bytes = Base64.decode(encoded, Base64.NO_WRAP)
            require(bytes.size > IV_LENGTH) { "Contenido cifrado incompleto" }
            val iv = bytes.copyOfRange(0, IV_LENGTH)
            val cipherText = bytes.copyOfRange(IV_LENGTH, bytes.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            val array = JSONArray(String(cipher.doFinal(cipherText), Charsets.UTF_8))
            (0 until array.length()).map { index -> fromJson(array.getJSONObject(index)).also { it.validateForStorage() } }
                .sortedByDescending { it.createdAtEpochMillis }
        } catch (error: Exception) {
            throw IllegalStateException("No se pudo leer el libro financiero. Los datos originales se conservaron y se bloquearon las escrituras para evitar sobrescribirlos.", error)
        }
    }

    @Synchronized
    fun save(entry: LedgerEntry) {
        entry.validateForStorage()
        val entries = getAll().filterNot { it.id == entry.id } + entry
        val array = JSONArray()
        entries.forEach { array.put(toJson(it)) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.iv + cipher.doFinal(array.toString().toByteArray(Charsets.UTF_8))
        if (!prefs.edit().putString(KEY_ENTRIES, Base64.encodeToString(encrypted, Base64.NO_WRAP)).commit()) {
            throw IllegalStateException("No se pudo confirmar la escritura del almacenamiento local.")
        }
    }

    @Synchronized
    fun delete(id: String) {
        val array = JSONArray()
        getAll().filterNot { it.id == id }.forEach { array.put(toJson(it)) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.iv + cipher.doFinal(array.toString().toByteArray(Charsets.UTF_8))
        if (!prefs.edit().putString(KEY_ENTRIES, Base64.encodeToString(encrypted, Base64.NO_WRAP)).commit()) {
            throw IllegalStateException("No se pudo confirmar la escritura del almacenamiento local.")
        }
    }

    private fun toJson(entry: LedgerEntry) = JSONObject().apply {
        put("id", entry.id)
        put("type", entry.type.name)
        put("amountClp", entry.amountClp)
        put("category", entry.category)
        put("description", entry.description)
        put("createdAtEpochMillis", entry.createdAtEpochMillis)
    }

    private fun fromJson(json: JSONObject) = LedgerEntry(
        id = json.getString("id"),
        type = LedgerType.valueOf(json.getString("type")),
        amountClp = json.getLong("amountClp"),
        category = json.getString("category"),
        description = json.optString("description", ""),
        createdAtEpochMillis = json.getLong("createdAtEpochMillis")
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
        private const val KEY_ENTRIES = "entries_encrypted"
        private const val KEY_ALIAS = "personalpay_ledger_key"
        private const val IV_LENGTH = 12
    }
}
