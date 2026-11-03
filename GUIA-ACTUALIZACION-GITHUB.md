# Actualizar AURA Hi-Fi v0.1.1 a v0.2 en GitHub, sin Android Studio

## Método recomendado: GitHub Desktop (Windows)

1. Descarga GitHub Desktop desde https://desktop.github.com/ e inicia sesión.
2. Ve a File > Clone repository y selecciona `ProfJro/AuraHiFi` (usa el identificador que veas en tu cuenta).
3. Abre la carpeta local clonada con el Explorador de archivos.
4. Descomprime `AURA-HiFi-v0.2-FUENTES.zip` **en otra carpeta**. Copia **todo el contenido** de la carpeta interna `AuraHiFi-Android` y pégalo encima de la carpeta clonada. Cuando Windows pregunte, elige reemplazar los archivos existentes.
5. Regresa a GitHub Desktop. Comprueba que aparecen archivos modificados y nuevos (`YouTubeScreen.kt`, `YouTubeRepository.kt`, `YouTubeVideo.kt`).
6. Escribe una descripción como `Actualizar AURA a v0.2: YouTube y nuevo diseño`, pulsa Commit to principal/main y luego Push origin.
7. Abre el repositorio en GitHub > Actions y verifica la ejecución. Si acaba en verde, descarga `AURA-HiFi-v0.2-APK` desde Artifacts.

Este método evita subir carpetas ocultas manualmente y conserva la estructura del proyecto.

## Alternativa: interfaz de GitHub

1. Descomprime el ZIP.
2. En Código > Add file > Upload files, sube las carpetas y archivos del proyecto **sin incluir la carpeta contenedora**.
3. Asegúrate de que en la raíz estén `app`, `gradle`, `build.gradle.kts` y `settings.gradle.kts`.
4. Verifica que también exista `.github/workflows/compilar-apk.yml`. Si GitHub no permite arrastrar esa carpeta, edita el YAML existente o créalo desde GitHub con la ruta `.github/workflows/compilar-apk.yml`.
5. Confirma el cambio y revisa el nuevo resultado de Actions.

## Diagnóstico si la compilación falla

En GitHub Actions > ejecución > Generar APK de prueba > Compilar APK de depuración, copia desde `FAILURE: Build failed with an exception` y `What went wrong`, o descarga el log completo. Los errores de compilación pueden estar ocultos detrás de advertencias sobre Node.js o Gradle.

**Importante:** un fallo de API de YouTube o Jamendo después de instalar una APK no se resuelve cambiando Gradle; se diagnostica en la configuración de la propia app.
