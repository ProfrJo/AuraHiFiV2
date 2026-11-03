# AURA Hi-Fi v0.2 — Android nativo

Reproductor musical personal desarrollado en Kotlin, Jetpack Compose y Android Media3.

## Novedades de la versión 0.2

- **YouTube**: pestaña independiente, búsqueda de artistas y videos mediante **YouTube Data API v3** (clave gratuita del usuario), miniaturas y reproducción mediante **reproductor oficial insertado** en `WebView`. También permite pegar una URL o un ID de video sin clave; para buscar sin clave ofrece abrir resultados en YouTube.
- **Diseño**: modo claro predeterminado, modo oscuro opcional, más contraste, controles y tarjetas más visibles.
- **Jamendo**: acceso a su alta gratuita de desarrolladores desde la app, entrada de `client_id` y botón para comprobar la conexión.
- **Compilación**: workflow GitHub Actions para las ramas `main`, `principal` y `master`.
- Se mantienen audio local, Audius, Jamendo, radio (dentro de Explorar), portadas, letras de LRCLIB, favoritos y descargas autorizadas cuando las fuentes las ofrecen.

## Instalación por GitHub Actions (sin Android Studio)

1. Descomprime este archivo ZIP. **Sube el contenido de `AuraHiFi-Android` a la raíz del repositorio**, no la carpeta contenedora.
2. En GitHub, abre Actions > Compilar AURA Hi-Fi APK. Si no se ejecutó automáticamente, pulsa Run workflow.
3. Comprueba que termine en verde y descarga `AURA-HiFi-v0.2-APK` en Artifacts.
4. Descomprime el artefacto de GitHub e instala `app-debug.apk` en el teléfono.

**Atención**: debes conservar **los archivos de configuración, el directorio `app` y las carpetas de código**. Las modificaciones de v0.2 no son solo un archivo `.yml`. Para subir muchas carpetas con mayor facilidad puede utilizarse GitHub Desktop, que no requiere Android Studio. Revisa también `GUIA-ACTUALIZACION-GITHUB.md`.

## Conectar Jamendo

1. Entra a https://devportal.jamendo.com/ y crea tu cuenta de desarrollador gratuita.
2. Registra una aplicación y copia el `client_id` que te asigne Jamendo.
3. Dentro de AURA, abre Ajustes > Conectar Jamendo, pega el ID y guarda.
4. Usa **Probar conexión con Jamendo**. Después busca canciones en Buscar.

La documentación de Jamendo exige un `client_id` para sus consultas. No colocamos una clave compartida en la APK.

## YouTube (importante)

Hay dos modalidades:

**Sin clave:** En la pestaña YouTube, escribe un artista y pulsa Buscar en YouTube (abre la app/sitio oficial), o pega una URL de YouTube que hayas copiado y pulsa Abrir reproductor.

**Con búsqueda interna:**

1. Accede a https://console.cloud.google.com/ y crea o selecciona un proyecto de Google Cloud.
2. En APIs y servicios > Biblioteca, habilita **YouTube Data API v3**.
3. En Credenciales, crea una **clave de API**. Para una aplicación personal, configura las restricciones de la clave de acuerdo con el cliente Android y la documentación de Google. Si una restricción impide llamar a la API desde la app, recibirás HTTP 403; comprueba las restricciones de la clave y los encabezados exigidos por Google.
4. En AURA > Ajustes, pega tu clave en YouTube Data API y guarda.
5. En la pestaña YouTube, escribe un artista y pulsa **Buscar dentro de AURA**; selecciona un video para abrir el reproductor oficial.

El reproductor insertado puede rechazar videos que el propietario haya deshabilitado para inserción o mostrar errores específicos de WebView/identificación de cliente. En ese caso, pulsa **Abrir en YouTube**. No se intenta extraer sonido ni saltar restricciones.

**No disponible para YouTube**: descargas de pistas, modo solo audio, reproducción en segundo plano, selección independiente de calidad, ocultamiento del video o eliminación de anuncios. Estas funciones no se ofrecen a través de su API oficial. El usuario controla la calidad dentro de YouTube cuando este ofrece tal selección.

No publiques claves API dentro del repositorio ni compartas una APK que incluya claves personales. En esta versión las preferencias se almacenan solo en tu dispositivo; las claves no se cifran a nivel de aplicación.

## Limitaciones y prueba

- Esta entrega contiene código fuente. **No se ha compilado ni probado un APK en este entorno**, porque no dispone del SDK de Android ni de Gradle. Debes verificar con GitHub Actions y un teléfono Android real.
- Jamendo requiere ID de cliente; su catálogo difiere del catálogo comercial de YouTube.
- Audius y las radios dependen de sus API y conexiones de red.
- YouTube requiere el reproductor oficial, y algunos videos no admiten inserción.
- La UI ahora tiene modo claro, pero falta validar aspectos de accesibilidad con diferentes tamaños de pantalla y configuraciones de fuente.

Documentación oficial:
- https://developer.jamendo.com/v3.0/authentication
- https://developers.google.com/youtube/data/reference/rest/v3/search/list
- https://developers.google.com/youtube/terms/required-minimum-functionality
- https://developers.google.com/youtube/terms/developer-policies
- https://developer.android.com/media/media3
