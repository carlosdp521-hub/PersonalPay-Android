# PersonalPay 0.9.5

## Preparación de proyecto para distribución controlada
- Alineada la configuración del proyecto: Android Gradle Plugin 8.13.2 y Gradle Wrapper 8.13.
- Eliminada la ruta local `org.gradle.java.home` para evitar depender del JDK de otro equipo.
- Simplificadas las propiedades Gradle y retiradas opciones experimentales de AGP 9.
- Eliminado `local.properties` del paquete distribuible.
- Incorporado `.gitignore` para excluir cachés, compilaciones, configuraciones locales y credenciales de firma.
- Eliminado el permiso INTERNET: esta compilación mantiene el flujo acordado de registro personal, QR y transferencias manuales, sin integración bancaria ni PSIP activa.
- Actualizados `versionCode=12` y `versionName=0.9.5`.

## Verificación pendiente
No se ejecutó Gradle en este entorno. Deben completarse `clean`, `test`, `lint`, `assembleDebug`, `assembleRelease` y `bundleRelease` en un equipo con Android SDK 36 y JDK 17.
