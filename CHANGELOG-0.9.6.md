# PersonalPay 0.9.6

## Cambios
- Se conserva `applicationId=com.personalpay`, los nombres de preferencias, aliases Android Keystore y formatos de datos cifrados para mantener compatibilidad con instalaciones anteriores.
- Se cambia la etiqueta de versión visible para utilizar `BuildConfig.VERSION_NAME`.
- Las escrituras del perfil bancario y del PIN ahora comprueban el resultado de `commit()` y notifican si no se pudo guardar.
- Se valida que el contenido cifrado del perfil tenga longitud mínima antes de descifrar.
- Se incorpora una advertencia explícita antes de copiar o compartir datos de transferencia que incluyen RUT y número de cuenta.
- Se actualiza `versionCode=13` y `versionName=0.9.6`.

## Compatibilidad y precauciones
- No se modifican los aliases de Android Keystore ni los nombres de SharedPreferences usados para perfil, PIN, solicitudes, libro financiero y presupuestos.
- No se realiza migración ni borrado de datos.
- No desinstalar la versión anterior para probar esta actualización.
- La actualización sobre una instalación existente requiere que Release se firme con la misma clave de firma que esa instalación.

## Pendiente
- Compilar con Android SDK 36 y Gradle 8.13.
- Ejecutar pruebas unitarias/instrumentadas, lint y pruebas de regresión en emulador y dispositivo.
- Mover lecturas/escrituras de almacenamiento fuera del hilo principal; esta mejora aún no está implementada.
- Completar pruebas de recuperación y exportación cifrada antes de declarar producción.
