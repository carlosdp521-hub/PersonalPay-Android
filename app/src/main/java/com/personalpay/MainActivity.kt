package com.personalpay

import android.content.Context
import android.content.ClipData
import android.content.ClipboardManager
import android.os.Bundle
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.content.Intent
import android.net.Uri
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import java.text.NumberFormat
import java.util.Locale
import java.util.UUID
import com.personalpay.core.bank.BankPaymentRequest
import com.personalpay.core.bank.BankPaymentStatus
import com.personalpay.core.bank.QrCodeGenerator
import com.personalpay.core.bank.toQrPayload
import com.personalpay.data.local.PaymentRequestStore
import com.personalpay.data.local.LedgerStore
import com.personalpay.core.ledger.LedgerEntry
import com.personalpay.core.ledger.LedgerType
import com.personalpay.core.ledger.MonthlyBudget
import com.personalpay.data.local.MonthlyBudgetStore

private const val PREFS = "personalpay_secure_profile"
private const val KEY_ALIAS = "personalpay_bank_profile_key"

data class BankProfile(
    val holder: String,
    val rut: String,
    val bank: String,
    val accountType: String,
    val accountNumber: String
)

class SecureProfileStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun saveBank(profile: BankProfile) {
        val json = JSONObject().apply {
            put("holder", profile.holder)
            put("rut", profile.rut)
            put("bank", profile.bank)
            put("accountType", profile.accountType)
            put("accountNumber", profile.accountNumber)
        }.toString()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(json.toByteArray(Charsets.UTF_8))
        prefs.edit().putString(
            "encrypted_profile",
            Base64.encodeToString(cipher.iv + encrypted, Base64.NO_WRAP)
        ).commit().also { saved ->
            check(saved) { "No se pudo guardar el perfil bancario." }
        }
    }

    fun loadBank(): BankProfile? {
        val payload = prefs.getString("encrypted_profile", null) ?: return null
        return try {
            val bytes = Base64.decode(payload, Base64.NO_WRAP)
            require(bytes.size > 12) { "Perfil cifrado incompleto" }
            val iv = bytes.copyOfRange(0, 12)
            val cipherText = bytes.copyOfRange(12, bytes.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            val json = JSONObject(String(cipher.doFinal(cipherText), Charsets.UTF_8))
            BankProfile(
                json.getString("holder"), json.getString("rut"),
                json.getString("bank"), json.getString("accountType"),
                json.getString("accountNumber")
            )
        } catch (error: Exception) {
            throw IllegalStateException("No se pudo descifrar el perfil bancario. Los datos originales se conservaron y no se debe volver a configurar ni sobrescribir el perfil.", error)
        }
    }

    fun savePin(pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = derivePinHash(pin, salt)
        prefs.edit()
            .putString("pin_salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString("pin_hash", Base64.encodeToString(hash, Base64.NO_WRAP))
            .commit().also { saved ->
                check(saved) { "No se pudo guardar el PIN de acceso." }
            }
    }

    fun verifyPin(pin: String): Boolean {
        val saltText = prefs.getString("pin_salt", null) ?: return false
        val hashText = prefs.getString("pin_hash", null) ?: return false
        return try {
            val salt = Base64.decode(saltText, Base64.NO_WRAP)
            val expected = Base64.decode(hashText, Base64.NO_WRAP)
            MessageDigest.isEqual(expected, derivePinHash(pin, salt))
        } catch (_: Exception) { false }
    }

    /** Persists failed attempts and a progressive lockout across process restarts. */
    @Synchronized
    fun recordFailedPinAttempt(now: Long = System.currentTimeMillis()): Long {
        val attempts = prefs.getInt("pin_failed_attempts", 0) + 1
        var level = prefs.getInt("pin_lockout_level", 0)
        var until = prefs.getLong("pin_lockout_until", 0L)
        if (attempts >= 5) {
            level = (level + 1).coerceAtMost(5)
            val duration = (30_000L shl (level - 1)).coerceAtMost(15 * 60_000L)
            until = now + duration
            prefs.edit().putInt("pin_failed_attempts", 0)
                .putInt("pin_lockout_level", level).putLong("pin_lockout_until", until).commit()
        } else {
            prefs.edit().putInt("pin_failed_attempts", attempts).commit()
        }
        return (until - now).coerceAtLeast(0L)
    }

    fun pinLockoutUntil(): Long = prefs.getLong("pin_lockout_until", 0L)

    @Synchronized
    fun clearPinFailures() {
        prefs.edit().remove("pin_failed_attempts").remove("pin_lockout_until")
            .remove("pin_lockout_level").commit()
    }

    fun hasPin(): Boolean = prefs.contains("pin_hash")
    fun biometricEnabled(): Boolean = prefs.getBoolean("biometric_enabled", false)
    fun setBiometricEnabled(enabled: Boolean) {
        check(prefs.edit().putBoolean("biometric_enabled", enabled).commit()) {
            "No se pudo guardar la preferencia biométrica."
        }
    }

    private fun derivePinHash(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, 120_000, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(spec).encoded.also { spec.clearPassword() }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256).build()
        )
        return generator.generateKey()
    }
}

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = SecureProfileStore(this)
        setContent { PersonalPayApp(store, this) }
    }
}

private data class InitialSnapshot(
    val budgets: List<MonthlyBudget>,
    val ledgerEntries: List<LedgerEntry>,
    val paymentRequests: List<BankPaymentRequest>,
    val bankProfile: BankProfile?
)

@Composable
private fun PersonalPayApp(store: SecureProfileStore, activity: FragmentActivity) {
    val context = LocalContext.current
    val paymentStore = remember { PaymentRequestStore(context) }
    val ledgerStore = remember { LedgerStore(context) }
    val budgetStore = remember { MonthlyBudgetStore(context) }
    val initialSnapshot = remember {
        runCatching {
            InitialSnapshot(
                budgets = budgetStore.getAll(),
                ledgerEntries = ledgerStore.getAll(),
                paymentRequests = paymentStore.getAll(),
                bankProfile = store.loadBank()
            )
        }
    }
    var storageError by remember { mutableStateOf(initialSnapshot.exceptionOrNull()?.message) }
    val snapshot = initialSnapshot.getOrNull()
    var budgets by remember { mutableStateOf(snapshot?.budgets.orEmpty()) }
    var ledgerEntries by remember { mutableStateOf(snapshot?.ledgerEntries.orEmpty()) }
    var paymentRequests by remember { mutableStateOf(snapshot?.paymentRequests.orEmpty()) }
    var bankProfile by remember { mutableStateOf(snapshot?.bankProfile) }
    var authenticated by remember { mutableStateOf(false) }
    var pinSetupComplete by remember { mutableStateOf(store.hasPin()) }
    var editBank by remember { mutableStateOf(false) }

    DisposableEffect(activity) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) authenticated = false
        }
        activity.lifecycle.addObserver(observer)
        onDispose { activity.lifecycle.removeObserver(observer) }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFF42D6A4),
        onPrimary = Color(0xFF06251C),
        secondary = Color(0xFF8CB7FF),
        onSecondary = Color(0xFF10233F),
        background = Color(0xFF0B1220),
        onBackground = Color(0xFFF3F6FC),
        surface = Color(0xFF162235),
        onSurface = Color(0xFFF3F6FC),
        surfaceVariant = Color(0xFF223149),
        onSurfaceVariant = Color(0xFFB8C5D8),
        error = Color(0xFFFF7B86)
    )) {
        when {
            storageError != null -> StorageRecoveryScreen(storageError!!)
            bankProfile == null || editBank -> BankSetupScreen(bankProfile) { profile ->
                runCatching { store.saveBank(profile) }
                    .onSuccess {
                        bankProfile = profile
                        editBank = false
                        storageError = null
                    }
                    .onFailure { storageError = "No se pudieron guardar los datos bancarios. Los datos anteriores se conservaron. Revisa el almacenamiento del dispositivo." }
            }
            !pinSetupComplete -> PinSetupScreen { pin, biometric ->
                store.savePin(pin)
                store.setBiometricEnabled(biometric)
                pinSetupComplete = true
                authenticated = true
            }
            !authenticated -> LockScreen(
                store = store,
                activity = activity,
                onSuccess = { authenticated = true }
            )
            else -> HomeScreen(
                profile = bankProfile!!,
                requests = paymentRequests,
                ledgerEntries = ledgerEntries,
                budgets = budgets,
                onSaveBudget = { budget ->
                    runCatching { budgetStore.save(budget); budgetStore.getAll() }
                        .onSuccess { budgets = it }
                        .onFailure { storageError = "No se pudo guardar el presupuesto. Comprueba el espacio disponible y vuelve a intentarlo." }
                },
                onDeleteBudget = { category ->
                    runCatching { budgetStore.delete(category); budgetStore.getAll() }
                        .onSuccess { budgets = it }
                        .onFailure { storageError = "No se pudo eliminar el presupuesto. Los datos existentes se conservaron." }
                },
                onSaveLedgerEntry = { entry ->
                    runCatching { ledgerStore.save(entry); ledgerStore.getAll() }
                        .onSuccess { ledgerEntries = it }
                        .onFailure { storageError = "No se pudo guardar el movimiento. Los datos existentes se conservaron." }
                },
                onDeleteLedgerEntry = { id ->
                    runCatching { ledgerStore.delete(id); ledgerStore.getAll() }
                        .onSuccess { ledgerEntries = it }
                        .onFailure { storageError = "No se pudo eliminar el movimiento. Los datos existentes se conservaron." }
                },
                onCreateRequest = { amountValue ->
                    val profile = bankProfile!!
                    val request = BankPaymentRequest(
                        amountClp = amountValue,
                        beneficiaryName = profile.holder,
                        beneficiaryRut = profile.rut,
                        bankName = profile.bank,
                        accountType = profile.accountType,
                        accountNumber = profile.accountNumber,
                        referenceCode = "PP-${UUID.randomUUID().toString().take(8).uppercase(Locale.ROOT)}"
                    )
                    runCatching { paymentStore.save(request); paymentStore.getAll() }
                        .onSuccess { paymentRequests = it }
                        .onFailure { storageError = "No se pudo guardar la solicitud. Los datos anteriores se conservaron." }
                },
                onUpdateRequest = { updated ->
                    runCatching { paymentStore.save(updated); paymentStore.getAll() }
                        .onSuccess { paymentRequests = it }
                        .onFailure { storageError = "No se pudo actualizar la solicitud. Los datos anteriores se conservaron." }
                },
                onEditBank = { editBank = true },
                onLock = { authenticated = false }
            )
        }
    }
}

@Composable
private fun BrandMark() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(shape = RoundedCornerShape(16.dp), color = Color(0xFF13D6A0), modifier = Modifier.size(54.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Text("P", color = Color(0xFF06251C), fontSize = 34.sp, fontWeight = FontWeight.Black)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text("PersonalPay", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Text("Tu billetera personal", color = Color(0xFF9DB1C9), fontSize = 12.sp)
        }
    }
}

@Composable
private fun StorageRecoveryScreen(message: String) {
    Surface(Modifier.fillMaxSize(), color = Color(0xFF101820)) {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("PersonalPay", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(20.dp))
            Text("No se pudo verificar el almacenamiento", color = Color(0xFFFFCC80), fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(12.dp))
            Text(message, color = Color.White)
            Spacer(Modifier.height(16.dp))
            Text(
                "Por seguridad, PersonalPay bloqueó las modificaciones para evitar reemplazar registros que podrían seguir almacenados. No borres los datos de la aplicación ni la reinstales. Conserva el dispositivo y solicita una revisión antes de intentar recuperar la información.",
                color = Color.LightGray
            )
        }
    }
}

@Composable
private fun PinSetupScreen(onComplete: (String, Boolean) -> Unit) {
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var enableBio by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val context = LocalContext.current
    val canBio = BiometricManager.from(context).canAuthenticate(
        BiometricManager.Authenticators.BIOMETRIC_STRONG
    ) == BiometricManager.BIOMETRIC_SUCCESS

    Surface(Modifier.fillMaxSize(), color = Color(0xFF101820)) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            BrandMark()
            Text("Crea tu PIN de acceso", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            Text("Este PIN se solicitará al abrir la aplicación. Usa 6 dígitos y evita fechas o secuencias fáciles.", color = Color.LightGray)
            PinField("Nuevo PIN de 6 dígitos", pin) { pin = it.filter(Char::isDigit).take(6) }
            PinField("Confirma tu PIN", confirm) { confirm = it.filter(Char::isDigit).take(6) }
            if (canBio) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = enableBio, onCheckedChange = { enableBio = it })
                    Column {
                        Text("Habilitar huella o biometría", color = Color.White)
                        Text("Podrás desbloquear usando la autenticación del dispositivo.", color = Color.LightGray, fontSize = 12.sp)
                    }
                }
            } else {
                Text("La biometría fuerte no está disponible o configurada en este dispositivo. Podrás usar tu PIN.", color = Color.LightGray, fontSize = 12.sp)
            }
            if (error.isNotBlank()) Text(error, color = Color(0xFFFF8A80))
            Button(
                onClick = {
                    error = when {
                        pin.length != 6 -> "El PIN debe tener exactamente 6 dígitos."
                        pin != confirm -> "Los PIN no coinciden."
                        pin.all { it == pin.first() } -> "Elige un PIN menos predecible."
                        else -> ""
                    }
                    if (error.isBlank()) onComplete(pin, enableBio && canBio)
                },
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) { Text("GUARDAR PIN") }
        }
    }
}

@Composable
private fun LockScreen(store: SecureProfileStore, activity: FragmentActivity, onSuccess: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var lockoutUntil by remember { mutableLongStateOf(store.pinLockoutUntil()) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var biometricPromptStarted by remember { mutableStateOf(false) }

    LaunchedEffect(lockoutUntil) {
        while (now < lockoutUntil) {
            delay(1_000)
            now = System.currentTimeMillis()
        }
    }

    val biometricAllowed = store.biometricEnabled() &&
        BiometricManager.from(activity).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
        BiometricManager.BIOMETRIC_SUCCESS

    fun launchBiometric() {
        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }
                override fun onAuthenticationError(code: Int, message: CharSequence) {
                    // Cancelar o elegir "Usar PIN" deja disponible el acceso alternativo.
                    error = if (code == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                        code == BiometricPrompt.ERROR_USER_CANCELED ||
                        code == BiometricPrompt.ERROR_CANCELED) {
                        "Puedes desbloquear con tu PIN."
                    } else {
                        "$message. También puedes usar tu PIN."
                    }
                }
                override fun onAuthenticationFailed() {
                    error = "No se reconoció la huella. Intenta nuevamente o usa tu PIN."
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Desbloquear PersonalPay")
            .setSubtitle("Confirma tu identidad para continuar")
            .setNegativeButtonText("Usar PIN")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .build()
        prompt.authenticate(info)
    }

    // Al entrar en la pantalla de bloqueo, solicita biometría automáticamente una vez.
    LaunchedEffect(biometricAllowed) {
        if (biometricAllowed && !biometricPromptStarted) {
            biometricPromptStarted = true
            launchBiometric()
        }
    }

    Surface(Modifier.fillMaxSize(), color = Color(0xFF101820)) {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BrandMark()
            Spacer(Modifier.height(18.dp))
            Text("Desbloquea tu aplicación", color = Color.LightGray)
            Spacer(Modifier.height(24.dp))
            if (biometricAllowed) {
                Text("Verificación biométrica automática", color = Color(0xFF55D6A2), fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { error = ""; launchBiometric() },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("INTENTAR HUELLA NUEVAMENTE") }
                Spacer(Modifier.height(12.dp))
            }
            PinField("PIN de 6 dígitos", pin) { pin = it.filter(Char::isDigit).take(6) }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    if (now >= lockoutUntil) {
                        if (store.verifyPin(pin)) {
                            store.clearPinFailures()
                            lockoutUntil = 0L
                            error = ""
                            onSuccess()
                        } else {
                            pin = ""
                            val remaining = store.recordFailedPinAttempt()
                            lockoutUntil = store.pinLockoutUntil()
                            error = if (remaining > 0L)
                                "Demasiados intentos. Acceso bloqueado temporalmente."
                            else "PIN incorrecto. Se registró el intento fallido."
                        }
                    }
                },
                enabled = pin.length == 6 && now >= lockoutUntil,
                modifier = Modifier.fillMaxWidth()
            ) { Text("DESBLOQUEAR CON PIN") }
            if (error.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(error, color = Color(0xFFFF8A80))
            }
            if (now < lockoutUntil) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Bloqueo de seguridad activo. Podrás intentar nuevamente en ${((lockoutUntil - now + 999) / 1000)} segundos.",
                    color = Color(0xFFFFCC80), fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun PinField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = onChange, modifier = Modifier.fillMaxWidth(),
        label = { Text(label) }, singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White, unfocusedTextColor = Color.White,
            focusedBorderColor = Color(0xFF55D6A2), unfocusedBorderColor = Color.Gray
        )
    )
}

@Composable
private fun BankSetupScreen(initial: BankProfile?, onSave: (BankProfile) -> Unit) {
    var holder by remember { mutableStateOf(initial?.holder ?: "") }
    var rut by remember { mutableStateOf(initial?.rut ?: "") }
    var bank by remember { mutableStateOf(initial?.bank ?: "") }
    var accountType by remember { mutableStateOf(initial?.accountType ?: "Cuenta corriente") }
    var accountNumber by remember { mutableStateOf(initial?.accountNumber ?: "") }
    var error by remember { mutableStateOf("") }
    val banks = listOf("BancoEstado", "Banco de Chile", "Santander", "BCI", "Scotiabank", "Itaú", "Otro")
    Surface(Modifier.fillMaxSize(), color = Color(0xFF101820)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BrandMark()
            Text(if (initial == null) "Registra tu cuenta bancaria" else "Actualizar cuenta bancaria", color = Color.White, fontSize = 21.sp)
            Text("Los datos se guardarán cifrados en este dispositivo. El proveedor de pagos deberá verificar la cuenta para abonos reales.", color = Color.LightGray, fontSize = 13.sp)
            FormField("Titular de la cuenta", holder, { holder = it }, "Nombre y apellidos")
            FormField("RUT del titular", rut, { rut = it }, "12.345.678-9")
            var bankExpanded by remember { mutableStateOf(false) }
            Box {
                OutlinedButton(onClick = { bankExpanded = true }, modifier = Modifier.fillMaxWidth()) { Text(bank.ifBlank { "Seleccionar banco" }) }
                DropdownMenu(expanded = bankExpanded, onDismissRequest = { bankExpanded = false }) {
                    banks.forEach { DropdownMenuItem(text = { Text(it) }, onClick = { bank = it; bankExpanded = false }) }
                }
            }
            var typeExpanded by remember { mutableStateOf(false) }
            Box {
                OutlinedButton(onClick = { typeExpanded = true }, modifier = Modifier.fillMaxWidth()) { Text(accountType) }
                DropdownMenu(expanded = typeExpanded, onDismissRequest = { typeExpanded = false }) {
                    listOf("Cuenta corriente", "Cuenta vista", "Cuenta RUT").forEach {
                        DropdownMenuItem(text = { Text(it) }, onClick = { accountType = it; typeExpanded = false })
                    }
                }
            }
            FormField("Número de cuenta", accountNumber, { accountNumber = it.filter(Char::isDigit).take(24) }, "Número de cuenta", KeyboardType.Number)
            if (error.isNotBlank()) Text(error, color = Color(0xFFFF8A80))
            Button(onClick = {
                error = when {
                    holder.isBlank() -> "Ingresa el titular."
                    rut.isBlank() -> "Ingresa el RUT."
                    bank.isBlank() -> "Selecciona el banco."
                    accountNumber.isBlank() -> "Ingresa el número de cuenta."
                    else -> ""
                }
                if (error.isBlank()) onSave(BankProfile(holder.trim(), rut.trim(), bank, accountType, accountNumber))
            }, modifier = Modifier.fillMaxWidth().height(54.dp)) { Text("GUARDAR CUENTA") }
        }
    }
}

@Composable
private fun FormField(label: String, value: String, onChange: (String) -> Unit, placeholder: String, keyboard: KeyboardType = KeyboardType.Text) {
    OutlinedTextField(
        value = value, onValueChange = onChange, modifier = Modifier.fillMaxWidth(),
        label = { Text(label) }, placeholder = { Text(placeholder) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        visualTransformation = if (label == "Número de cuenta") PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF55D6A2), unfocusedBorderColor = Color.Gray)
    )
}

@Composable
private fun SectionHeading(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = Color(0xFF91A6BF), fontSize = 11.sp)
    }
}

@Composable
private fun QuickAction(symbol: String, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = modifier.height(82.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF142A40))
    ) {
        Column(
            Modifier.fillMaxSize().padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(symbol, color = Color(0xFF42D6A4), fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(3.dp))
            Text(label, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun HomeScreen(
    profile: BankProfile,
    requests: List<BankPaymentRequest>,
    ledgerEntries: List<LedgerEntry>,
    budgets: List<MonthlyBudget>,
    onSaveBudget: (MonthlyBudget) -> Unit,
    onDeleteBudget: (String) -> Unit,
    onSaveLedgerEntry: (LedgerEntry) -> Unit,
    onDeleteLedgerEntry: (String) -> Unit,
    onCreateRequest: (Long) -> Unit,
    onUpdateRequest: (BankPaymentRequest) -> Unit,
    onEditBank: () -> Unit,
    onLock: () -> Unit
) {
    val context = LocalContext.current
    var neatOpenError by remember { mutableStateOf(false) }
    var selectedRequest by remember { mutableStateOf<BankPaymentRequest?>(null) }
    var showHistory by remember { mutableStateOf(true) }
    var amount by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var showLedgerDialog by remember { mutableStateOf(false) }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var editingBudget by remember { mutableStateOf<MonthlyBudget?>(null) }
    var ledgerType by remember { mutableStateOf(LedgerType.EXPENSE) }
    val totalIncome = ledgerEntries.filter { it.type == LedgerType.INCOME }.sumOf { it.amountClp }
    val totalExpense = ledgerEntries.filter { it.type == LedgerType.EXPENSE }.sumOf { it.amountClp }
    val personalBalance = totalIncome - totalExpense
    val currentCalendar = java.util.Calendar.getInstance()
    val currentMonthEntries = ledgerEntries.filter { entry ->
        val entryCalendar = java.util.Calendar.getInstance().apply { timeInMillis = entry.createdAtEpochMillis }
        entry.type == LedgerType.EXPENSE &&
            entryCalendar.get(java.util.Calendar.YEAR) == currentCalendar.get(java.util.Calendar.YEAR) &&
            entryCalendar.get(java.util.Calendar.MONTH) == currentCalendar.get(java.util.Calendar.MONTH)
    }
    val monthSpentByCategory = currentMonthEntries.groupBy { it.category }
        .mapValues { (_, entries) -> entries.sumOf { it.amountClp } }
    val formatted = NumberFormat.getCurrencyInstance(Locale("es", "CL")).format(amount.toLongOrNull() ?: 0L)

    Surface(Modifier.fillMaxSize(), color = Color(0xFF071426)) {
        Column(
            Modifier.fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF071426), Color(0xFF0B1D32), Color(0xFF071426))))
                .verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(14.dp), color = Color(0xFF13D6A0), modifier = Modifier.size(46.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("P", color = Color(0xFF06251C), fontSize = 29.sp, fontWeight = FontWeight.Black)
                    }
                }
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("PersonalPay", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("Tu dinero, organizado", color = Color(0xFF9DB1C9), fontSize = 12.sp)
                }
                TextButton(onClick = onLock) { Text("Bloquear", color = Color(0xFF62E7BC)) }
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Hola, ${profile.holder.substringBefore(' ').ifBlank { "bienvenido" }} 👋", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Text("Este es el resumen de tus finanzas", color = Color(0xFF9DB1C9), fontSize = 13.sp)
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    Modifier.fillMaxWidth()
                        .background(Brush.linearGradient(listOf(Color(0xFF123E55), Color(0xFF087F78), Color(0xFF12B98D))))
                        .padding(21.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("SALDO DISPONIBLE · REGISTROS PERSONALES", color = Color(0xFFD0FFF0), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(NumberFormat.getCurrencyInstance(Locale("es", "CL")).format(personalBalance), color = Color.White, fontSize = 31.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Balance calculado con tus registros manuales; no representa el saldo bancario.", color = Color(0xFFE0FFF6), fontSize = 10.sp)
                    Divider(color = Color.White.copy(alpha = 0.22f))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("↑ Ingresos", color = Color(0xFFD0FFF0), fontSize = 12.sp)
                            Text(NumberFormat.getCurrencyInstance(Locale("es", "CL")).format(totalIncome), color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("↓ Gastos", color = Color(0xFFFFE2E2), fontSize = 12.sp)
                            Text(NumberFormat.getCurrencyInstance(Locale("es", "CL")).format(totalExpense), color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.fillMaxWidth()) {
                QuickAction("＋", "Ingreso", Modifier.weight(1f)) { ledgerType = LedgerType.INCOME; showLedgerDialog = true }
                QuickAction("−", "Gasto", Modifier.weight(1f)) { ledgerType = LedgerType.EXPENSE; showLedgerDialog = true }
                QuickAction("▦", "Presupuesto", Modifier.weight(1f)) { editingBudget = null; showBudgetDialog = true }
            }
            SectionHeading("Presupuestos del mes", "Controla tus límites")
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1B2835))) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("PRESUPUESTOS DEL MES", color = Color(0xFF62E7BC), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        TextButton(onClick = { editingBudget = null; showBudgetDialog = true }) { Text("+ AÑADIR") }
                    }
                    Text("Límites mensuales por categoría. El consumo se calcula con tus gastos registrados este mes.", color = Color.LightGray, fontSize = 11.sp)
                    if (budgets.isEmpty()) {
                        Text("Todavía no configuraste presupuestos.", color = Color.LightGray, fontSize = 12.sp)
                    } else {
                        budgets.forEach { budget ->
                            val spent = monthSpentByCategory[budget.category] ?: 0L
                            val progress = (spent.toFloat() / budget.limitClp.toFloat()).coerceIn(0f, 1f)
                            val exceeded = spent > budget.limitClp
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(budget.category, color = Color.White, fontWeight = FontWeight.SemiBold)
                                        Text("${NumberFormat.getCurrencyInstance(Locale("es", "CL")).format(spent)} de ${NumberFormat.getCurrencyInstance(Locale("es", "CL")).format(budget.limitClp)}", color = Color.LightGray, fontSize = 11.sp)
                                    }
                                    TextButton(onClick = { editingBudget = budget; showBudgetDialog = true }) { Text("Editar") }
                                    TextButton(onClick = { onDeleteBudget(budget.category) }) { Text("×") }
                                }
                                LinearProgressIndicator(
                                    progress = progress,
                                    modifier = Modifier.fillMaxWidth(),
                                    color = if (exceeded) Color(0xFFFF8A80) else Color(0xFF55D6A2),
                                    trackColor = Color.Gray.copy(alpha = 0.25f)
                                )
                                if (exceeded) Text("Presupuesto superado por ${NumberFormat.getCurrencyInstance(Locale("es", "CL")).format(spent - budget.limitClp)}", color = Color(0xFFFF8A80), fontSize = 11.sp)
                                else Text("Disponible: ${NumberFormat.getCurrencyInstance(Locale("es", "CL")).format(budget.limitClp - spent)}", color = Color.LightGray, fontSize = 11.sp)
                            }
                            Divider(color = Color.Gray.copy(alpha = 0.25f))
                        }
                    }
                }
            }
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1B2835))) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("PAGO A TU CUENTA CON TARJETA", color = Color(0xFF62E7BC), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Servicio externo opcional: la otra persona puede revisar si Neat permite enviar una transferencia a tu cuenta usando su propia tarjeta. No es un cobro NFC en tu Xiaomi ni una integración dentro de PersonalPay.",
                        color = Color.LightGray, fontSize = 12.sp
                    )
                    Text(
                        "Neat aplica sus propias condiciones, validaciones, límites, comisiones y plazos. Revisa que el motivo del pago sea permitido antes de usarlo. PersonalPay no procesa ni confirma esta operación.",
                        color = Color(0xFFFFCC80), fontSize = 11.sp
                    )
                    if (neatOpenError) {
                        Text("No se pudo abrir el sitio. Comprueba que tengas un navegador instalado y conexión a internet.", color = Color(0xFFFF8A80), fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            neatOpenError = false
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://www.neatpagos.com/cuentas/pagar-a-una-persona-o-empresa")
                                    )
                                )
                            }.onFailure { neatOpenError = true }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("CONSULTAR PAGO CON TARJETA EN NEAT") }
                }
            }
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1B2835))) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("NUEVA SOLICITUD", color = Color(0xFF62E7BC), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it.filter(Char::isDigit).take(9); error = "" },
                        modifier = Modifier.fillMaxWidth(), label = { Text("Monto en CLP") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true
                    )
                    Text("Vista previa: $formatted", color = Color.LightGray, fontSize = 12.sp)
                    if (error.isNotBlank()) Text(error, color = Color(0xFFFF8A80), fontSize = 12.sp)
                    Button(
                        onClick = {
                            val value = amount.toLongOrNull()
                            if (value == null || value <= 0L) error = "Ingresa un monto mayor que cero."
                            else { onCreateRequest(value); error = "" }
                        },
                        enabled = (amount.toLongOrNull() ?: 0L) > 0L,
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) { Text("GENERAR QR INFORMATIVO") }
                }
            }
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1B2835))) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("MOVIMIENTOS PERSONALES", color = Color(0xFF62E7BC), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    if (ledgerEntries.isEmpty()) {
                        Text("Aún no registras ingresos ni gastos.", color = Color.LightGray, fontSize = 12.sp)
                    } else {
                        ledgerEntries.take(8).forEach { entry ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(entry.category, color = Color.White, fontWeight = FontWeight.Medium)
                                    Text(entry.description.ifBlank { if (entry.type == LedgerType.INCOME) "Ingreso manual" else "Gasto manual" }, color = Color.LightGray, fontSize = 11.sp)
                                    Text(java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("es", "CL")).format(java.util.Date(entry.createdAtEpochMillis)), color = Color.Gray, fontSize = 10.sp)
                                }
                                Text(
                                    (if (entry.type == LedgerType.INCOME) "+" else "-") + NumberFormat.getCurrencyInstance(Locale("es", "CL")).format(entry.amountClp),
                                    color = if (entry.type == LedgerType.INCOME) Color(0xFF55D6A2) else Color(0xFFFF8A80),
                                    fontWeight = FontWeight.SemiBold
                                )
                                TextButton(onClick = { onDeleteLedgerEntry(entry.id) }) { Text("×") }
                            }
                            Divider(color = Color.Gray.copy(alpha = 0.25f))
                        }
                    }
                }
            }
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1B2835))) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("BENEFICIARIO", color = Color(0xFF55D6A2), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(profile.bank + " · " + profile.accountType, color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text(profile.holder, color = Color.LightGray, fontSize = 13.sp)
                    Text("Cuenta terminada en ${profile.accountNumber.takeLast(4)}", color = Color.LightGray, fontSize = 12.sp)
                    Text("Esta cuenta se utiliza como destino de las solicitudes.", color = Color.Gray, fontSize = 11.sp)
                    TextButton(onClick = onEditBank) { Text("Modificar datos bancarios") }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Historial de solicitudes", color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                TextButton(onClick = { showHistory = !showHistory }) { Text(if (showHistory) "Ocultar" else "Mostrar") }
            }
            if (showHistory) {
                if (requests.isEmpty()) {
                    Text("Todavía no tienes solicitudes. Genera un QR para comenzar.", color = Color.LightGray, fontSize = 13.sp)
                } else {
                    requests.forEach { request ->
                        Card(
                            onClick = { selectedRequest = request },
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1B2835)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(NumberFormat.getCurrencyInstance(Locale("es", "CL")).format(request.amountClp), color = Color.White, fontWeight = FontWeight.Bold)
                                    Text("${request.referenceCode} · ${request.bankName}", color = Color.LightGray, fontSize = 11.sp)
                                }
                                StatusChip(request.status)
                            }
                        }
                    }
                }
            }
            Text("Transferencia manual. PersonalPay no se conecta todavía a BancoEstado ni confirma abonos automáticamente.", color = Color.Gray, fontSize = 11.sp)
            Text("PersonalPay · ${BuildConfig.VERSION_NAME} · Chile", color = Color.Gray, fontSize = 11.sp)
        }
    }

    if (showBudgetDialog) {
        MonthlyBudgetDialog(
            existing = editingBudget,
            onDismiss = { showBudgetDialog = false; editingBudget = null },
            onSave = { budget -> onSaveBudget(budget); showBudgetDialog = false; editingBudget = null }
        )
    }

    if (showLedgerDialog) {
        LedgerEntryDialog(
            type = ledgerType,
            onDismiss = { showLedgerDialog = false },
            onSave = { entry -> onSaveLedgerEntry(entry); showLedgerDialog = false }
        )
    }

    selectedRequest?.let { request ->
        PaymentRequestDialog(
            request = request,
            onDismiss = { selectedRequest = null },
            onReport = {
                val updated = request.copy(status = BankPaymentStatus.REPORTED_BY_PAYER)
                onUpdateRequest(updated)
                selectedRequest = updated
            },
            onVerify = {
                val updated = request.copy(
                    status = BankPaymentStatus.MANUALLY_VERIFIED,
                    manuallyVerifiedAtEpochMillis = System.currentTimeMillis(),
                    verificationNote = "Verificado manualmente por el titular en su banca BancoEstado."
                )
                onUpdateRequest(updated)
                selectedRequest = updated
            }
        )
    }
}

@Composable
private fun MonthlyBudgetDialog(
    existing: MonthlyBudget?,
    onDismiss: () -> Unit,
    onSave: (MonthlyBudget) -> Unit
) {
    val categories = listOf("Alimentación", "Transporte", "Vivienda", "Salud", "Servicios", "Compras", "Educación", "Ocio", "Otro gasto")
    var category by remember { mutableStateOf(existing?.category ?: categories.first()) }
    var amount by remember { mutableStateOf(existing?.limitClp?.toString() ?: "") }
    var expanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Nuevo presupuesto mensual" else "Editar presupuesto") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (existing == null) {
                    Box {
                        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) { Text(category) }
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            categories.forEach { item ->
                                DropdownMenuItem(text = { Text(item) }, onClick = { category = item; expanded = false })
                            }
                        }
                    }
                } else {
                    Text("Categoría: ${existing.category}")
                    Text("La categoría se mantiene para conservar el seguimiento de gastos.", fontSize = 11.sp, color = Color.LightGray)
                }
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter(Char::isDigit).take(9); error = "" },
                    label = { Text("Límite mensual en CLP") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                if (error.isNotBlank()) Text(error, color = Color(0xFFB3261E), fontSize = 12.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val value = amount.toLongOrNull()
                error = if (value == null || value <= 0L) "Ingresa un límite mayor que cero." else ""
                if (error.isBlank()) onSave(MonthlyBudget(category, value!!))
            }) { Text("GUARDAR") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("CANCELAR") } }
    )
}

@Composable
private fun LedgerEntryDialog(
    type: LedgerType,
    onDismiss: () -> Unit,
    onSave: (LedgerEntry) -> Unit
) {
    var amount by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    val categories = if (type == LedgerType.INCOME)
        listOf("Sueldo", "Transferencia recibida", "Venta personal", "Otro ingreso")
    else listOf("Alimentación", "Transporte", "Vivienda", "Salud", "Servicios", "Compras", "Otro gasto")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (type == LedgerType.INCOME) "Registrar ingreso" else "Registrar gasto") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter(Char::isDigit).take(9); error = "" },
                    label = { Text("Monto en CLP") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                var expanded by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(category.ifBlank { "Seleccionar categoría" })
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        categories.forEach { item ->
                            DropdownMenuItem(text = { Text(item) }, onClick = { category = item; expanded = false })
                        }
                    }
                }
                OutlinedTextField(
                    value = description, onValueChange = { description = it.take(100) },
                    label = { Text("Descripción (opcional)") }, singleLine = true
                )
                if (error.isNotBlank()) Text(error, color = Color(0xFFB3261E), fontSize = 12.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val value = amount.toLongOrNull()
                error = when {
                    value == null || value <= 0L -> "Ingresa un monto mayor que cero."
                    category.isBlank() -> "Selecciona una categoría."
                    else -> ""
                }
                if (error.isBlank()) onSave(
                    LedgerEntry(type = type, amountClp = value!!, category = category, description = description.trim())
                )
            }) { Text("GUARDAR") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("CANCELAR") } }
    )
}

@Composable
private fun StatusChip(status: BankPaymentStatus) {
    val label = when (status) {
        BankPaymentStatus.CREATED -> "Creada"
        BankPaymentStatus.AWAITING_TRANSFER -> "Pendiente"
        BankPaymentStatus.REPORTED_BY_PAYER -> "Avisada"
        BankPaymentStatus.MANUALLY_VERIFIED -> "Verificada manualmente"
        BankPaymentStatus.AWAITING_AUTHORIZATION -> "Esperando autorización"
        BankPaymentStatus.PROCESSING -> "Procesando"
        BankPaymentStatus.BANK_CONFIRMED -> "Confirmada por proveedor"
        BankPaymentStatus.REJECTED -> "Rechazada"
        BankPaymentStatus.UNKNOWN -> "Estado desconocido"
        BankPaymentStatus.EXPIRED -> "Vencida"
    }
    val color = if (
        status == BankPaymentStatus.MANUALLY_VERIFIED ||
        status == BankPaymentStatus.BANK_CONFIRMED
    ) Color(0xFF55D6A2) else if (
        status == BankPaymentStatus.REJECTED ||
        status == BankPaymentStatus.EXPIRED
    ) Color(0xFFFF8A80) else Color(0xFFFFC66D)
    Surface(color = color.copy(alpha = 0.14f), shape = RoundedCornerShape(20.dp)) {
        Text(label, color = color, modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp), fontSize = 10.sp)
    }
}

@Composable
private fun PaymentRequestDialog(
    request: BankPaymentRequest,
    onDismiss: () -> Unit,
    onReport: () -> Unit,
    onVerify: () -> Unit
) {
    val context = LocalContext.current
    val payload = remember(request.id) { request.toQrPayload() }
    val qrBitmap = remember(payload) { runCatching { QrCodeGenerator.create(payload) }.getOrNull() }
    var confirmVerification by remember { mutableStateOf(false) }
    var confirmSharing by remember { mutableStateOf(false) }
    val amountText = NumberFormat.getCurrencyInstance(Locale("es", "CL")).format(request.amountClp)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Solicitud de transferencia") },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(amountText, color = Color(0xFF167A55), fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Text("Referencia: ${request.referenceCode}", fontSize = 12.sp)
                qrBitmap?.let {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = it.asImageBitmap(),
                            contentDescription = "Código QR informativo con datos de transferencia; no es un QR de pago bancario",
                            modifier = Modifier.size(280.dp),
                            contentScale = ContentScale.FillBounds
                        )
                    }
                } ?: Text(
                    "No se pudo generar el QR. Puedes compartir o copiar los datos de transferencia.",
                    color = Color(0xFFB3261E),
                    fontSize = 12.sp
                )
                Text("QR INFORMATIVO · NO ES UN QR DE PAGO BANCARIO", color = Color(0xFFFFC66D), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("Este código contiene texto con los datos de transferencia. Los lectores de BancoEstado u otras aplicaciones bancarias pueden rechazarlo porque no utiliza un formato de pago interoperable.", color = Color.Gray, fontSize = 11.sp)
                Text("Para realizar la transferencia, utiliza COPIAR / COMPARTIR DATOS e ingresa los datos manualmente en tu banco.", color = Color.Gray, fontSize = 11.sp)
                Text("Datos para transferir", fontWeight = FontWeight.Bold)
                Text("Beneficiario: ${request.beneficiaryName}", fontSize = 12.sp)
                Text("RUT: ${request.beneficiaryRut}", fontSize = 12.sp)
                Text("Banco: ${request.bankName}", fontSize = 12.sp)
                Text("Tipo: ${request.accountType}", fontSize = 12.sp)
                Text("Cuenta: ${request.accountNumber}", fontSize = 12.sp)
                Text("Este QR no inicia, completa ni autoriza una transferencia.", color = Color.Gray, fontSize = 11.sp)
                Text("Integración PSIP: preparada para backend, pendiente de proveedor autorizado y credenciales.", color = Color(0xFFFFC66D), fontSize = 11.sp)
                StatusChip(request.status)
                if (request.status == BankPaymentStatus.MANUALLY_VERIFIED) {
                    Text("Verificación manual registrada por el titular; no es una confirmación bancaria automática.", color = Color(0xFF167A55), fontSize = 11.sp)
                }
                if (request.status == BankPaymentStatus.BANK_CONFIRMED) {
                    Text("Confirmación recibida desde el backend del proveedor. Conserva la referencia bancaria para conciliación.", color = Color(0xFF167A55), fontSize = 11.sp)
                }
            }
        },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End) {
                TextButton(onClick = { confirmSharing = true }) { Text("COPIAR / COMPARTIR DATOS") }
                if (request.status in listOf(
                        BankPaymentStatus.CREATED,
                        BankPaymentStatus.AWAITING_TRANSFER,
                        BankPaymentStatus.REPORTED_BY_PAYER,
                        BankPaymentStatus.AWAITING_AUTHORIZATION,
                        BankPaymentStatus.PROCESSING,
                        BankPaymentStatus.UNKNOWN
                    )
                ) {
                    if (request.status != BankPaymentStatus.REPORTED_BY_PAYER) {
                        TextButton(onClick = onReport) { Text("REGISTRAR AVISO DEL PAGADOR") }
                    }
                    TextButton(onClick = { confirmVerification = true }) { Text("YA VERIFIQUÉ EL ABONO") }
                }
                TextButton(onClick = onDismiss) { Text("CERRAR") }
            }
        }
    )
    if (confirmSharing) {
        AlertDialog(
            onDismissRequest = { confirmSharing = false },
            title = { Text("Proteger datos bancarios") },
            text = {
                Text("El texto incluye RUT, titular y número de cuenta. Compártelo únicamente con la persona destinataria y mediante un canal de confianza. ¿Deseas continuar?")
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmSharing = false
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Datos de transferencia PersonalPay", payload))
                }) { Text("COPIAR DATOS") }
                TextButton(onClick = {
                    confirmSharing = false
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, payload)
                    }
                    context.startActivity(Intent.createChooser(intent, "Compartir datos de transferencia"))
                }) { Text("COMPARTIR") }
            },
            dismissButton = { TextButton(onClick = { confirmSharing = false }) { Text("CANCELAR") } }
        )
    }

    if (confirmVerification) {
        AlertDialog(
            onDismissRequest = { confirmVerification = false },
            title = { Text("Confirmar verificación manual") },
            text = { Text("Confirma únicamente si revisaste tu cuenta BancoEstado y comprobaste que el dinero fue abonado por el monto de ${amountText}. Esta acción quedará registrada como verificación manual, no bancaria.") },
            confirmButton = {
                TextButton(onClick = { confirmVerification = false; onVerify() }) { Text("SÍ, VERIFIQUÉ EL ABONO") }
            },
            dismissButton = { TextButton(onClick = { confirmVerification = false }) { Text("CANCELAR") } }
        )
    }
}

