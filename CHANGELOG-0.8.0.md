# Changelog — PersonalPay 0.8.0

## Added
- Modelo `LedgerEntry` con tipos `INCOME` y `EXPENSE`.
- `LedgerStore` para persistencia local cifrada AES-GCM usando Android Keystore.
- Resumen de ingresos, gastos y balance de registros manuales.
- Formulario de registro con categorías y descripción opcional.
- Lista de movimientos recientes y eliminación individual.

## Preserved
- Perfil bancario beneficiario (BancoEstado configurable).
- PIN y autenticación biométrica opcional.
- Solicitudes de transferencia manual mediante QR de texto.
- Aviso del pagador y verificación manual.
- Cliente PSIP desacoplado y deshabilitado sin backend/proveedor configurado.

## Notes
El balance representa los datos ingresados por el usuario y no se sincroniza con el saldo bancario.
