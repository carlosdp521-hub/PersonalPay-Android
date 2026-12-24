# Publicación y verificación de PersonalPay 1.0.3

Esta carpeta contiene el código fuente de PersonalPay 1.0.3.

## Identidad y versión
- `applicationId=com.personalpay`
- `versionCode=18`
- `versionName=1.0.3`
- `minSdk=26`
- `compileSdk=36`
- `targetSdk=36`

## Antes de publicar
- Mantener la identidad de aplicación y los nombres/formatos de almacenamiento existentes.
- No subir keystores, contraseñas, tokens ni datos privados.
- Mantener el historial Git: copiar los archivos sobre el clon existente y crear un commit normal; no borrar ni recrear el repositorio.
- No distribuir como actualización estable hasta completar las verificaciones indicadas abajo.

## Verificación requerida
En un equipo con JDK 17, Android SDK Platform 36 y acceso a Maven/Gradle:

```bash
chmod +x ./gradlew
./gradlew clean testDebugUnitTest lintDebug assembleDebug
```

Además:
1. Instalar la versión Debug en un dispositivo/emulador y recorrer las funciones principales.
2. Probar actualización desde la versión instalada anterior con una copia de seguridad previa.
3. Verificar que ingresos, gastos, presupuestos, solicitudes, perfil cifrado y PIN se conservan.
4. Revisar el resultado de CI y conservar el APK generado como artefacto de prueba.

La compilación Release firmada requiere el keystore original del propietario y sus variables de entorno. No se incluye ningún secreto.

## Estado de la integración bancaria
El cliente PSIP y `ProviderStatusMapper` son componentes de infraestructura preparados, pero no están conectados al flujo de la interfaz de usuario. No existe una integración bancaria operativa demostrada. No habilitar transferencias ni mostrar estados como confirmados hasta implementar y validar un backend real, el adaptador del proveedor y la conexión desde la aplicación.

## Limitación funcional actual
El QR es informativo y contiene texto plano. No es un QR de pago interoperable, no inicia transferencias y no consulta saldos bancarios. Los movimientos y balances de la aplicación son registros locales, no saldos bancarios.
