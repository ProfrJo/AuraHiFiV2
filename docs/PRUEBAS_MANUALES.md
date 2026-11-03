# Plan de pruebas en un dispositivo Android real

**Estado:** pendientes (el entorno de creación carece de Android SDK y emulador).

1. **Compilación:** abrir el proyecto en Android Studio, Sync; ejecutar `:app:assembleDebug` y pasar prueba JUnit `LrcParserTest`.
2. **Permisos:** denegar y otorgar READ_MEDIA_AUDIO (Android 13+); verificar que la app abre sin permiso y pide acceso solo al pulsar el botón.
3. **Audio local:** MP3, FLAC, WAV con metadatos y sin metadatos; verificar portada incrustada, pausa, salto y seek.
4. **Segundo plano:** pantalla bloqueada, botón Bluetooth/auriculares, llamadas telefónicas, desconexión de audífonos.
5. **Audius:** explorar tendencias, buscar artista, abrir stream; si la pista marca `downloadable`, solicitar descarga y comprobar respuesta.
6. **Jamendo:** ingresar client_id propio, buscar canción, probar FLAC/VBR/96 kbps; confirmar que pistas con `audiodownload_allowed=false` no ofrecen descarga.
7. **Radio:** emisora HTTPS, emisora HTTP y emisora caída; comprobar manejo de errores.
8. **Descargas:** formatos válidos y respuesta 403/404/HTML; verificar que no se queden archivos parciales visibles.
9. **Letras:** canción con LRC, con texto simple y sin letras; pulsar línea y comprobar que el audio salta.
10. **Biblioteca:** confirmar descarga visible en Música/AuraHiFi; probar reinicio de app y favoritos persistentes.
11. **Compatibilidad:** Android 8, 11, 13 y 16; modo horizontal y tablet; TalkBack y tamaño de fuente grande.
12. **Calidad:** distinguir formato original de salida real; no etiquetar bit-perfect hasta probarlo.
