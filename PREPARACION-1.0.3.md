# Preparación de PersonalPay 1.0.3

Cambios incluidos:
- Versión 1.0.3 / versionCode 18.
- Validación de movimientos financieros (monto, categoría, ID y fecha) en escritura y lectura.
- Validación de solicitudes de pago manual (identidad, monto, moneda, beneficiario, cuenta, referencia, fechas y requisitos de referencias bancarias) en escritura y lectura.
- Operaciones del almacenamiento local sincronizadas para reducir carreras read-modify-write.
- GitHub Actions ejecuta validación del Gradle Wrapper, pruebas unitarias, Android Lint y assembleDebug en main y ramas release.

Se preservan applicationId, nombres de SharedPreferences, aliases Android Keystore y formatos JSON cifrados. No se añade permiso INTERNET ni integración PSIP activa.

La compilación, lint y pruebas deben confirmarse en GitHub Actions o en un entorno Android con acceso a Gradle. No se declara una validación exitosa hasta que el workflow termine correctamente.
