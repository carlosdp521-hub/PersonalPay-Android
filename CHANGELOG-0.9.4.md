# PersonalPay 0.9.4

## Preparación de plataforma
- Actualizado Android Gradle Plugin a 8.13.2 y Kotlin a 2.2.10.
- `compileSdk` y `targetSdk` actualizados a 36 para el requisito vigente de Google Play.
- Configuración de distribución Release con firma opcional mediante variables de entorno; no se incluyen contraseñas ni archivos de claves.
- Añadidas reglas explícitas de exclusión de datos en backup y transferencia de dispositivo, coherentes con el almacenamiento local cifrado y sin mecanismo de recuperación implementado.
- Añadidos metadatos de distribución Gradle 8.13.

## Pendiente de validación
- Generar Gradle Wrapper completo (scripts y JAR) en Android Studio/Gradle.
- Ejecutar `assembleDebug`, `test` y `lint` con Android SDK 36 instalado.
- Probar en emulador y dispositivo físico, especialmente cambios de comportamiento de Android 16/API 36.
- Probar configuración de firma con keystore privado del propietario.
- Generar y verificar APK/AAB firmados.

Esta versión es una preparación de configuración; no se declara compilada ni lista para producción.
