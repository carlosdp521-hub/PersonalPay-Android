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
import com.personalpay.core.ledger.MonthlyBudget

/** Encrypted local storage for the user's monthly category limits. */
class MonthlyBudgetStore(context: Context) {
    private val prefs = context.getSharedPreferences("personalpay_monthly_budgets", Context.MODE_PRIVATE)

    fun getAll(): List<MonthlyBudget> {
        val encoded = prefs.getString(KEY_BUDGETS, null) ?: return emptyList()
        return try {
            val bytes = Base64.decode(encoded, Base64.NO_WRAP)
            require(bytes.size > IV_LENGTH) { "Contenido cifrado incompleto" }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(),
                GCMParameterSpec(128, bytes.copyOfRange(0, IV_LENGTH)))
            val array = JSONArray(String(cipher.doFinal(bytes.copyOfRange(IV_LENGTH, bytes.size)), Charsets.UTF_8))
            (0 until array.length()).map { i ->
                val item = array.getJSONObject(i)
                MonthlyBudget(item.getString("category"), item.getLong("limitClp")).also {
                    require(it.category.isNotBlank() && it.limitClp > 0L)
                }
            }.sortedBy { it.category }
        } catch (error: Exception) {
            throw IllegalStateException("No se pudieron leer los presupuestos. Los datos originales se conservaron y se bloquearon las escrituras para evitar sobrescribirlos.", error)
        }
    }

    @Synchronized
    fun save(budget: MonthlyBudget) {
        require(budget.category.isNotBlank() && budget.limitClp > 0L)
        val all = getAll().filterNot { it.category == budget.category } + budget
        persist(all)
    }

    @Synchronized
    fun delete(category: String) {
        persist(getAll().filterNot { it.category == category })
    }

    private fun persist(items: List<MonthlyBudget>) {
        val array = JSONArray()
        items.forEach { item ->
            array.put(JSONObject().put("category", item.category).put("limitClp", item.limitClp))
        }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val payload = cipher.iv + cipher.doFinal(array.toString().toByteArray(Charsets.UTF_8))
        if (!prefs.edit().putString(KEY_BUDGETS, Base64.encodeToString(payload, Base64.NO_WRAP)).commit()) {
            throw IllegalStateException("No se pudo confirmar la escritura de los presupuestos.")
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(
            KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256).build())
        return generator.generateKey()
    }

    companion object {
        private const val KEY_BUDGETS = "budgets_encrypted"
        private const val KEY_ALIAS = "personalpay_monthly_budgets_key"
        private const val IV_LENGTH = 12
    }
}
