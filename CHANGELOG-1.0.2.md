# PersonalPay 1.0.2

## Seguridad de correspondencia de solicitudes
- `ProviderStatusMapper` ahora exige que la respuesta del backend incluya el `requestId`.
- La respuesta solo se aplica cuando `requestId` coincide exactamente con el ID de la solicitud local.
- Se normaliza el estado con `Locale.ROOT` para evitar diferencias dependientes del idioma del dispositivo.
- Se agregan pruebas unitarias para identificador ausente y para identificador de otra solicitud.

## Compatibilidad y límites
- Se conserva `applicationId=com.personalpay`.
- Se incrementa `versionCode` a 17 y `versionName` a 1.0.2.
- No se modifican nombres de SharedPreferences, claves/aliases Android Keystore ni formatos JSON cifrados.
- No se agrega integración bancaria real: el backend PSIP y el proveedor siguen siendo requisitos externos.
- La compatibilidad de actualización desde instalaciones 0.9.7 debe validarse en dispositivo con una copia de seguridad de los datos antes de distribuir la versión.

## Contrato backend
- `PaymentIntent.clientRequestId` pasa a ser obligatorio y debe coincidir exactamente con el identificador enviado por el cliente.
- Se actualiza la documentación de publicación para reflejar la versión 1.0.2 y separar los componentes preparados de una integración bancaria operativa.
