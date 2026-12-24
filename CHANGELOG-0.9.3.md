# PersonalPay 0.9.3

## Correcciones
- Se corrigió un identificador no definido en el mensaje de error de `LedgerStore`, que impedía compilar el módulo Kotlin.
- Se actualizó la versión visible en la interfaz para que coincida con la versión del paquete.
- Se incrementó `versionCode` a 10 y `versionName` a 0.9.3.

## Verificación
- Revisión estática de referencias y configuración de versión.
- ZIP de distribución validado estructuralmente.
- No se declara compilación Gradle ni pruebas en dispositivo: el entorno de trabajo no dispone de Android SDK ni de una instalación Gradle.
