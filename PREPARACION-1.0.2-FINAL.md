# Preparación de PersonalPay 1.0.2 — correcciones finales

Se corrigieron:
- Identificación de versión en la guía de publicación: 1.0.2 / versionCode 17.
- Índice de cambios: se agregó la entrada 1.0.1.
- Contrato OpenAPI: `PaymentIntent.clientRequestId` es obligatorio y no vacío.
- Documentación backend: se aclara que el mapper/gateway no están conectados al flujo UI y que no existe integración bancaria activa.

No se modificaron `applicationId`, nombres de preferencias, aliases de Android Keystore ni formatos de datos cifrados. No se agregaron credenciales, permisos de red ni activación ficticia de pagos.

Verificación realizada sobre el paquete: integridad ZIP y consistencia estática de los archivos editados. No se ejecutaron Gradle, pruebas unitarias, lint ni compilación Android en este entorno; por ello no se declara compilación aprobada ni release validada.
