# Hoja de ruta técnica — AURA Hi-Fi

## v0.1 (código entregado)
- Reproductor, biblioteca, Audius, Jamendo opcional, radio, favoritos, letras y portadas.
- Descargas de fuentes que autoricen archivo descargable.

## v0.2 (siguiente iteración)
- Compilar APK en PC con Android Studio, ejecutar pruebas de reproducción y permisos en dispositivos.
- Corregir cualquier incompatibilidad de dependencias que se detecte durante la compilación.
- Integrar mecanismo de descargas robustas, progreso, cancelación, reintento, control de espacio.
- Cache de portadas y letras autorizadas, metadatos más precisos.
- Búsqueda con paginación y respaldo entre servidores de Radio Browser.

## v0.3
- Ecualizador paramétrico y perfiles auditivos.
- Gestión de biblioteca por artistas, álbumes, listas personalizadas.
- Transiciones gapless y ReplayGain donde sea técnicamente viable.
- Comprobación real de sample rate de salida y rutas USB compatibles.
- Mejoras de interfaz tablet y color ambiental dinámico de carátulas.

## Riesgos conocidos
1. La disponibilidad de servicios externos puede cambiar sin aviso.
2. Algunos formatos anunciados por un proveedor no están en todas las pistas.
3. Radio Browser incluye emisoras HTTP; solo su catálogo de metadatos viaja por HTTPS.
4. Las letras de LRCLIB pueden estar incompletas y sujetas a disponibilidad/licencia.
5. Los términos de uso pueden restringir acceso offline, aun si la API devuelve URL.
6. No se ha podido ejecutar compilación/QA en este entorno (sin Android SDK, Gradle, red).
