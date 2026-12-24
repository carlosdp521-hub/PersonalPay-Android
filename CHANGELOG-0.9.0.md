# Changelog — PersonalPay 0.9.0

## Added
- Modelo `MonthlyBudget`.
- `MonthlyBudgetStore` con persistencia cifrada AES-GCM / Android Keystore.
- Sección de presupuestos mensuales en la pantalla principal.
- Alta y edición de presupuesto por categoría.
- Eliminación de presupuestos.
- Cálculo de consumo usando gastos de la categoría dentro del mes calendario actual.
- Barra de progreso, saldo disponible y aviso de exceso.

## Preserved
- Registro financiero manual y persistencia cifrada.
- Solicitudes de transferencia y QR manual.
- Perfil beneficiario BancoEstado.
- Seguridad PIN/biometría.
- Integración PSIP futura desacoplada y no activada.

## Limitations
Los presupuestos no bloquean transacciones. Los datos no se sincronizan con BancoEstado ni equivalen a saldos bancarios.
