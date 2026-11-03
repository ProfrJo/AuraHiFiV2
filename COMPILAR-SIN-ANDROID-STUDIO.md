# AURA Hi-Fi — Compilar sin Android Studio (GitHub Actions)

Este paquete incluye un flujo de GitHub Actions en `.github/workflows/compilar-apk.yml`. Su objetivo es compilar una APK de prueba en servidores de GitHub. **El código todavía no se ha compilado ni probado en un teléfono**: si aparecen errores, se verán en el registro de la ejecución y habrá que corregirlos.

## Método recomendado: desde el navegador (PC o Android)

1. Crea una cuenta gratuita en [github.com](https://github.com/) si aún no la tienes.
2. Crea un repositorio nuevo, por ejemplo `AuraHiFi`, preferentemente **Private**. No lo inicialices con README para simplificar la carga.
3. Descomprime este ZIP y sube **el contenido de la carpeta `AuraHiFi-Android`**, no la carpeta contenedora. Deben quedar `app`, `gradle`, `settings.gradle.kts` y `.github` en la raíz del repositorio. Si el navegador no sube carpetas ocultas, crea manualmente el archivo `.github/workflows/compilar-apk.yml` en GitHub usando el contenido de este paquete.
4. Abre la pestaña **Actions** del repositorio. Habilita los flujos de trabajo si GitHub te lo solicita.
5. Selecciona **Compilar AURA Hi-Fi APK** → **Run workflow** → **Run workflow**. También se dispara automáticamente cuando subes cambios a la rama `main`.
6. Una vez finalizada la ejecución con éxito, abre el trabajo y, en **Artifacts**, descarga `AURA-HiFi-v0.1-APK`.
7. Extrae el ZIP del artifact y copia `app-debug.apk` a tu teléfono. Abre el archivo para instalarlo y autoriza la instalación desde esa aplicación cuando Android lo solicite.

**Si la compilación falla:** abre el paso rojo del trabajo, copia el error del registro y compártelo para corregir el código. Esta guía no garantiza que el proyecto inicial compile a la primera.

## Notas

- GitHub ejecuta Java 17, Gradle 8.13 y Android API 36; no necesitas Android Studio instalado en tu dispositivo.
- El APK se genera como **debug**, firmada automáticamente con una clave de prueba de la máquina de compilación, y no es adecuada para publicar en Google Play.
- Distintas ejecuciones en la nube pueden usar distintas claves de firma de depuración. Instalar una APK posterior encima de una anterior podría fallar hasta configurar una firma persistente. Antes de desinstalar, exporta o respalda tus datos cuando implementemos esa función.
- En GitHub Actions los artifacts se retienen aquí 7 días.
- Las versiones futuras podrán usar una firma persistente conservada mediante secretos del repositorio, evitando reinstalaciones por cambios de firma.
- Solo carga código que puedas compartir con el proveedor de compilación. Nunca subas contraseñas o claves privadas dentro del proyecto.
- El workflow supone que la rama principal se llama `main`. Si usas otra, ejecútalo manualmente o modifica el disparador.

## Alternativa en PC sin Android Studio

Puedes instalar por separado JDK 17, Android SDK Command-line Tools con Android Platform 36 y Build Tools, y Gradle 8.13. Con las variables de entorno de Android configuradas, desde la raíz del proyecto ejecuta:

```bash
gradle --no-daemon :app:assembleDebug
```

APK resultante, si compila: `app/build/outputs/apk/debug/app-debug.apk`.
