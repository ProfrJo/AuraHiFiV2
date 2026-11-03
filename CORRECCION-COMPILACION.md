# AURA Hi-Fi — Corrección de compilación v0.1.1

El registro de GitHub Actions mostraba 22 incidencias en `:app:checkDebugAarMetadata`.
La dependencia Jetpack Compose BOM `2026.09.00` incorporaba Compose 1.12.1,
que exige API 37 y AGP 9.1 o posterior. Este proyecto utiliza API 36 y AGP 8.13.2.

## Cambio aplicado

En `app/build.gradle.kts`:

- Antes: `val composeBom = platform("androidx.compose:compose-bom:2026.09.00")`
- Ahora: `val composeBom = platform("androidx.compose:compose-bom:2026.06.01")`

Se mantiene el resto del proyecto y el flujo de GitHub Actions.

## Reparación en GitHub (sin subir de nuevo todo el proyecto)

1. Ve a la pestaña **Código** del repositorio AuraHiFi.
2. Abre `app` > `build.gradle.kts`.
3. Pulsa el icono del lápiz (editar).
4. Reemplaza **2026.09.00** por **2026.06.01** en la línea de `composeBom`.
5. Haz clic en **Commit changes** en la rama `principal` (o la rama predeterminada usada).
6. Ve a **Actions**: el evento push puede iniciar otra compilación automáticamente; si no,
   abre el flujo y pulsa **Run workflow**.
7. Si falla de nuevo, abre **Generar APK de prueba > Compilar APK de depuración**
   y copia las líneas después de `* What went wrong:`.

**Importante:** esta es una corrección del bloqueo identificado en el log, no una
certificación de compilación exitosa. No se ha generado una APK en este entorno.
La compilación puede revelar otros errores después de pasar la comprobación de dependencias.
