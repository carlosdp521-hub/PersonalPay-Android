# PersonalPay 0.9.2

## Correcciones
- Se evita cambiar la categoría al editar un presupuesto existente. Esto previene que la edición cree un presupuesto en otra categoría y deje el anterior activo.
- Se conserva la categoría original y se permite modificar el límite mensual.
- Se incrementa la versión Android a `versionCode 9` y `versionName 0.9.2`.

## Verificación
- Revisión estática del flujo de edición y del archivo de configuración Gradle.
- ZIP comprobado mediante `unzip -t`.
- No se ejecutó compilación Gradle ni pruebas instrumentadas: el entorno de trabajo no dispone de Gradle Wrapper ni Android SDK configurado.
