# Preparación de PersonalPay 1.0.3

Cambios aplicados:
- Versión 1.0.3 / versionCode 18.
- Gradle Wrapper incluido con permiso de ejecución en el archivo ZIP.
- Validación de movimientos financieros (monto, categoría, ID y fecha) en escritura y lectura.
- Operaciones del almacén de solicitudes sincronizadas para evitar carreras read-modify-write.
- CI añade validación del Gradle Wrapper y ejecuta pruebas, lint y assembleDebug.

Se preservaron applicationId, nombres de SharedPreferences, aliases Android Keystore y formato JSON cifrado. No se añadió permiso INTERNET ni integración PSIP activa.

Verificación local: estructura y sintaxis textual de archivos modificados, ZIP íntegro y metadatos del wrapper. No se ejecutó Gradle ni se verificó compilación, lint o pruebas; CI/dispositivo deben confirmar esos resultados.
