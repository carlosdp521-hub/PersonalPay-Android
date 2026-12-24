# PersonalPay 0.6.4

## Corrección
Se corrigieron las secuencias de escape inválidas en `BankPayment.kt`.
El texto QR ahora usa saltos de línea Kotlin válidos (`\n`).

## Nota
El QR sigue siendo texto plano para lectores QR genéricos. No es un QR bancario
interoperable ni inicia una transferencia. La compilación completa y la prueba
en dispositivo deben verificarse en Android Studio.
