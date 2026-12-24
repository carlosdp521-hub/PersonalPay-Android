# PersonalPay Android 0.7.0 — PSIP backend integration boundary

## Implementado en esta versión
- Estados de autorización, procesamiento, confirmación bancaria, rechazo y estado desconocido.
- Cliente Android HTTPS para crear intenciones de pago, consultar estado y solicitar conciliación al backend.
- Interfaz `BankPaymentGateway` y fábrica que desactiva el conector si no hay URL HTTPS configurada.
- Mapeo seguro de estados: `BANK_CONFIRMED` exige referencia del proveedor y referencia bancaria.
- Persistencia local de referencias del proveedor, URL de autorización y referencia bancaria.
- Permiso INTERNET para conectar con el backend.
- Contrato OpenAPI y especificación de responsabilidades del backend.
- Contrato de adaptador PSIP del lado servidor y reglas de webhooks/conciliación.
- Eliminación de botón duplicado de copiar y actualización de versión en interfaz.

## Lo que no puede activarse sin proveedor
No hay un proveedor PSIP concreto seleccionado ni credenciales sandbox/producción. Por tanto:
- No se envían transferencias bancarias reales.
- No se confirma dinero directamente con BancoEstado.
- No se reciben webhooks reales.
- No hay conciliación real contra registros del proveedor.
- El adaptador `PsipProviderAdapter` es un contrato que debe implementarse con la API oficial del proveedor seleccionado.

## Configuración
En `gradle.properties` local:
`PERSONALPAY_BACKEND_URL=https://tu-backend.example`

No agregues tokens ni secretos de proveedor a `gradle.properties`, al repositorio ni al APK. El backend debe autenticar a la app y guardar los secretos en un gestor de secretos.

## Verificación
ZIP y comprobaciones estáticas realizadas. No se pudo ejecutar Gradle/Android SDK en este entorno. Se requiere compilar en Android Studio y probar en dispositivo.
