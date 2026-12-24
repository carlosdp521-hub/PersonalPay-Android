# PersonalPay 0.9.1

## Seguridad y protección de datos
- Se incorporó bloqueo progresivo persistente para intentos fallidos de PIN (ventana de 5 intentos, espera inicial de 30 segundos y crecimiento progresivo limitado a 15 minutos).
- El contador y el bloqueo sobreviven al cierre del proceso. Un PIN correcto restablece el contador y el nivel de bloqueo.
- La aplicación vuelve a la pantalla de autenticación al pasar a segundo plano.
- Los almacenes cifrados ya no convierten errores de descifrado ni registros inválidos en listas vacías.
- Se bloquean las escrituras cuando no es posible verificar los datos almacenados, evitando sobrescribir silenciosamente el contenido cifrado anterior.
- Las escrituras locales esperan confirmación de SharedPreferences.commit().
- Se muestra una pantalla de protección no destructiva ante fallos al cargar los almacenes.

## Alcance y limitaciones
- Esta versión no se declara compilada ni validada en dispositivo.
- No se ha configurado firma Release ni se han generado APK/AAB.
- La recuperación de datos ante pérdida/invalidez de claves Android Keystore sigue pendiente de una estrategia de exportación cifrada probada.
- El bloqueo al segundo plano requiere validación en emulador y dispositivo físico, especialmente con la autenticación biométrica.
