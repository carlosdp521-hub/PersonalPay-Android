# PersonalPay 0.9.7

## Cambios
- Se agrega una sección informativa para abrir la página oficial de Neat sobre pagos a personas o empresas con tarjeta.
- Se informa explícitamente que Neat es un servicio externo: el pagador realiza la operación en Neat y PersonalPay no procesa ni confirma el pago.
- Se aclara que este flujo no es Tap to Phone/NFC y no convierte el Xiaomi en un terminal de tarjetas.
- Se incluye manejo básico si no se puede abrir un navegador.

## Compatibilidad y seguridad
- `applicationId` se mantiene como `com.personalpay`.
- `versionCode` aumenta de 13 a 14; `versionName` pasa a `0.9.7`.
- No se modifican SharedPreferences, aliases Android Keystore, modelos de datos, formatos cifrados ni archivos de almacenamiento.
- No se solicita permiso INTERNET; el enlace se abre mediante una aplicación externa del sistema.
- No se añaden SDKs, credenciales, claves ni procesamiento de tarjetas.

## Límites
- No existe integración API/SDK con Neat.
- No se crea una solicitud dentro de Neat ni se obtiene confirmación automática.
- No se verifica elegibilidad, identidad, comisión ni plazo de abono del usuario.
- El uso debe cumplir las condiciones vigentes de Neat y la normativa aplicable.
- Esta versión no está compilada ni probada en Android Studio en el entorno de generación.
