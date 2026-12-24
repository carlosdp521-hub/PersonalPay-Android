# PersonalPay 1.0.0

## Objetivo de la versión
Primera versión mayor de PersonalPay, manteniendo el enfoque de billetera de registro financiero personal y operación local.

## Cambios incluidos
- Se actualiza `versionName` a `1.0.0` y `versionCode` a `15`.
- Se conserva `applicationId=com.personalpay`, `minSdk=26`, `targetSdk=36` y la configuración Kotlin/Compose existente.
- Se unifica la paleta Material 3 con fondo azul profundo, superficies azul pizarra, acento verde turquesa y mejor contraste.
- Se mejora la jerarquía visual del encabezado y resumen financiero.
- Se agregan controles de error en las operaciones de guardado/eliminación de perfil, presupuestos, movimientos y solicitudes para evitar cierres inesperados por fallos de persistencia.
- Se endurece el cliente backend: solo URL HTTPS válida sin credenciales/query/fragment, redirecciones deshabilitadas, no-cache, timeouts acotados y respuesta máxima de 1 MiB.
- Se deshabilita explícitamente el tráfico HTTP en claro.
- Se incorpora `.gitignore` para excluir cachés, configuración local, archivos de compilación y material de firma.
- Se incorpora GitHub Actions para ejecutar pruebas unitarias, lint y compilar APK debug.

## Compatibilidad y datos
- No se cambian `applicationId`, nombres de SharedPreferences, aliases Android Keystore, formatos cifrados ni modelos persistidos.
- No se desinstala ni se reinicializa el almacenamiento local.
- Para actualizar una instalación existente, la firma debe coincidir con la clave usada anteriormente.

## Límites conocidos
- PersonalPay sigue siendo un registro financiero personal; el balance no representa saldo bancario.
- Las transferencias y abonos se gestionan manualmente. El QR contiene texto y no es un estándar bancario interoperable.
- No hay backend PSIP desplegado ni proveedor contratado/configurado. La integración bancaria real no está habilitada por esta versión.
- No se añade permiso INTERNET mientras no exista una integración de red habilitada y revisada.
- La firma Release requiere el keystore privado del propietario y no se incluye en el proyecto.

## Validación
Esta entrega de código no se considera certificada hasta ejecutar `testDebugUnitTest`, `lintDebug`, `assembleDebug`, `assembleRelease` y pruebas en dispositivo físico/emulador. La compilación local en el entorno de preparación no pudo iniciarse porque Gradle 8.13 no estaba disponible y `services.gradle.org` no era accesible.

### Actualización visual de la interfaz 1.0.0
- Rediseño del panel principal con fondo azul marino, acentos turquesa y tarjeta de balance en degradado.
- Cabecera de marca y saludo personalizado sin exponer información bancaria adicional.
- Acciones rápidas para registrar ingresos, gastos y presupuestos.
- Identidad visual unificada en configuración inicial, creación de PIN y pantalla de bloqueo.
- Se mantienen los flujos existentes de movimientos, presupuestos, solicitudes, QR y perfil bancario.
