# PersonalPay 1.0.3

## Mejoras
- Validación de integridad de movimientos financieros antes de guardar y después de descifrar.
- Validación de solicitudes de transferencia manual antes de guardar y después de descifrar.
- Protección frente a sobrescrituras concurrentes en el almacenamiento local.
- CI valida el Gradle Wrapper y ejecuta pruebas unitarias, Android Lint y compilación Debug.

## Compatibilidad y límites
- Se conserva `applicationId=com.personalpay`, las preferencias, los aliases de Android Keystore y el formato de los registros cifrados.
- No se habilita red ni integración bancaria.
- No se afirma compatibilidad de actualización hasta probar en dispositivo una instalación real desde la versión anterior.
