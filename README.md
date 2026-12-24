# PersonalPay Android 1.0.3

Billetera de registro financiero personal para uso privado en Chile. PersonalPay no es una cuenta bancaria ni un procesador de pagos.

## Funciones disponibles
- Registro manual de ingresos y gastos; balance calculado desde los registros ingresados.
- Historial de movimientos y presupuestos mensuales por categoría.
- Solicitudes de transferencia manual y QR informativo de texto; no es un QR de pago bancario.
- Acceso externo informativo a Neat; la operación ocurre fuera de PersonalPay y depende de las condiciones del proveedor.
- Confirmación manual de abonos por el usuario.
- Almacenamiento local cifrado AES-GCM con claves Android Keystore.
- Bloqueo con PIN de seis dígitos y autenticación biométrica fuerte opcional.

## Límites importantes
- No consulta saldos reales de BancoEstado ni de otros bancos.
- No inicia transferencias, procesa tarjetas ni confirma abonos automáticamente.
- El QR contiene texto plano de datos de transferencia; no es un estándar interoperable bancario ni inicia una operación bancaria. Los lectores de pago bancarios pueden rechazarlo. Para transferir, copia/compartir los datos e ingrésalos manualmente en el banco.
- No existe backend PSIP desplegado, proveedor contratado, SDK SoftPOS, API de Neat ni conciliación automática.
- Neat se abre como servicio externo. PersonalPay no procesa la operación ni recibe confirmaciones de ese servicio.
- El balance de la app no debe interpretarse como saldo bancario.
- No existe todavía exportación/recuperación cifrada. La pérdida o invalidación de la clave Android Keystore puede hacer inaccesibles los datos cifrados.

## Configuración técnica
- `applicationId`: `com.personalpay` (se conserva para actualizar instalaciones existentes).
- `versionCode`: `18`
- `versionName`: `1.0.3`
- `minSdk`: 26
- `compileSdk` / `targetSdk`: 36
- Android Gradle Plugin: 8.13.2
- Gradle Wrapper: 8.13
- Kotlin: 2.2.10
- JDK/bytecode: 17

## Abrir y compilar
Abre la carpeta raíz del proyecto en Android Studio con JDK 17 y Android SDK Platform 36. Ejecuta Gradle Sync.

```powershell
.\gradlew.bat clean
.\gradlew.bat testDebugUnitTest
.\gradlew.bat lintDebug
.\gradlew.bat assembleDebug
.\gradlew.bat assembleRelease
```

La primera compilación necesita acceso a los repositorios de Gradle/Maven para descargar el wrapper y dependencias.

## Firma Release
La firma se configura mediante variables de entorno: `PERSONALPAY_UPLOAD_STORE_FILE`, `PERSONALPAY_UPLOAD_STORE_PASSWORD`, `PERSONALPAY_UPLOAD_KEY_ALIAS` y `PERSONALPAY_UPLOAD_KEY_PASSWORD`. No subas el keystore ni sus contraseñas al repositorio. Para actualizar una instalación ya firmada, utiliza exactamente la misma clave de firma.

## Seguridad y privacidad
- No se permite tráfico HTTP en claro.
- No se incluyen claves, tokens ni archivos de firma.
- Los archivos locales, cachés y carpetas de compilación están excluidos por `.gitignore`.
- No se solicita permiso INTERNET en esta versión local-first. El cliente PSIP permanece sin conexión efectiva hasta que exista backend real, permiso y configuración aprobada.
- Los formatos de almacenamiento y aliases Android Keystore de 0.9.7 se conservan para evitar migraciones destructivas.

## Cambios de 1.0.3
- Se validan los movimientos antes de guardarlos: ID y categoría no vacíos, monto positivo y fecha válida.
- Los movimientos descifrados también se validan antes de mostrarse; ante datos inválidos se conserva el contenido cifrado y se bloquean escrituras por el error de lectura.
- Se sincronizan las operaciones de lectura/escritura de solicitudes de pago para evitar sobrescrituras concurrentes dentro del proceso.
- CI valida el Gradle Wrapper y ejecuta pruebas, lint y compilación en una sola tarea.

## Cambios de 1.0.2
- Se valida que cada respuesta del backend corresponda al identificador exacto de la solicitud local.
- Se rechazan respuestas sin `requestId` o con un identificador distinto.
- Se agregan pruebas unitarias para estos casos.

## Estado de la versión
La versión 1.0.3 corresponde a una entrega de código fuente. No debe considerarse certificada para producción hasta que CI complete pruebas unitarias, lint y compilación, y se realicen pruebas en dispositivo físico. Es especialmente importante validar la actualización desde 0.9.7 con datos existentes, PIN, biometría, almacenamiento cifrado y flujos QR. La integración bancaria real y la firma Release siguen pendientes de proveedor/backend y keystore del propietario. El APK Debug de CI sirve para pruebas y no sustituye una versión Release firmada con la clave original del propietario.
