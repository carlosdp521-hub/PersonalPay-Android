# PersonalPay Android

Repositorio inicializado para alojar el código fuente de PersonalPay.

## Estado del repositorio

El repositorio estaba vacío al comenzar esta publicación. Este commit crea solamente este README para establecer la rama predeterminada; **no publica todavía el proyecto Android completo ni crea una release**.

## Código fuente 1.0.3

El proyecto debe incorporarse desde el paquete íntegro `PersonalPay-Android-1.0.3-preparado.zip`, conservando su estructura, archivos ocultos (incluido `.github/workflows`), permisos del Gradle Wrapper y sin incluir credenciales o keystores.

## Identidad

- applicationId: `com.personalpay`
- versionName: `1.0.3`
- versionCode: `18`

## Validación requerida

Antes de etiquetar una versión estable, ejecutar:

```bash
./gradlew clean testDebugUnitTest lintDebug assembleDebug
```

La compilación, las pruebas instrumentadas y la actualización de datos desde la versión anterior deben aprobarse en CI/dispositivo.

La app actualmente registra movimientos financieros localmente. No procesa transferencias bancarias ni confirma abonos de forma automática; la integración PSIP documentada es una frontera de integración pendiente.
