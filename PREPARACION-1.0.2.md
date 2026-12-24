# Preparación de PersonalPay 1.0.2

## Cambios incorporados
1. Incremento de versión a 1.0.2 (`versionCode=17`).
2. Validación obligatoria del `requestId` antes de aplicar estados del backend.
3. Pruebas unitarias para identificador ausente y no coincidente.
4. Normalización de estados con `Locale.ROOT`.
5. Actualización del README, changelog y nombre del artefacto CI.

## Compatibilidad que se preserva en el código
- `applicationId`: `com.personalpay`.
- `minSdk`: 26; `compileSdk` y `targetSdk`: 36.
- Nombres de almacenes SharedPreferences y aliases Android Keystore existentes.
- Estructura de los registros JSON cifrados de libro financiero, presupuestos y solicitudes.

## Validaciones pendientes antes de distribuir
- Ejecutar `./gradlew testDebugUnitTest lintDebug assembleDebug`.
- Probar actualización desde 0.9.7 en un dispositivo de prueba con datos no críticos y respaldo previo.
- Verificar PIN, biometría y lectura de datos cifrados.
- Generar y probar Release solo con la misma clave de firma de la instalación anterior.

No se afirma que la compilación, CI ni la actualización física hayan sido ejecutadas en este entorno.
El proyecto sigue siendo una billetera local de registro: no inicia transferencias ni confirma abonos bancarios automáticamente.
