# AURA Hi-Fi v0.2 — Cambios y alcance

## Realizado en el código

- Nueva sección `YouTube`: búsqueda con YouTube Data API v3 (si el usuario añade su clave) y reproducción mediante iframe de YouTube en WebView.
- Búsqueda externa a YouTube sin clave. Se pueden pegar URLs de `youtube.com/watch`, `music.youtube.com/watch`, `youtu.be`, `/shorts/`, `/live/` y `/embed/`.
- Reproductor de YouTube visible; se detiene al cerrar la pantalla. Se pausa Media3 al entrar en YouTube para evitar mezcla de audio.
- Nuevo tema claro por defecto y modo oscuro seleccionable, componentes Material 3, contraste mejorado, tarjetas con borde y controles más visibles. Navegación de cinco pestañas y radio dentro de Explorar para evitar saturación.
- Jamendo: enlace de registro, botón de conexión y avisos comprensibles si el ID de cliente está ausente o falla la API.
- Mejoras en diagnóstico de errores HTTP.
- GitHub Actions escucha las ramas `main`, `principal` y `master` y publica `AURA-HiFi-v0.2-APK`.

## NO incluido / límites de YouTube

- No descarga videos, canciones, MP3 ni copias offline desde YouTube.
- No extrae audio, no reproduce audio-only, ni ofrece reproducción en segundo plano del reproductor de YouTube.
- No permite controlar la calidad del reproductor oficial de YouTube desde Media3.
- Sin clave de YouTube Data API, las búsquedas externas no aparecen como resultados internos.

## Pendiente de verificación

Compilar en GitHub Actions y comprobar en un Android real: visualización, permisos, reproducción local y streaming, YouTube Data API con una clave propia, compatibilidad del iframe, comportamiento de los enlaces y salida a app oficial.
