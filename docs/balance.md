# Balance

## 2026-12-24 (0.19.0)
- Versión actual del código: `versionCode 19`, `versionName 0.19.0` (release estable publicada con tag `v0.19.0` y `app-release.apk` firmado con el mismo keystore que 0.18.0).
- **Pestaña Repos**: seguimiento de repositorios de GitHub por enlace, novedades de releases/tags/PRs/issues/commits/forks traducidas y resumidas al español, IA opcional (Gemini/Anthropic/OpenAI-compatible) con plan B local ML Kit y límite diario, token de GitHub opcional para privados, notificación agrupada, insignia de no leídas y ajustes propios; datos y secretos locales cifrados fuera de backups y sincronización web.
- Verificación: 39 tests JUnit en verde (`QuickActionParserTest` 27, `ClaudeUsageParserTest` 7 y `RepoNewsTest` 5); `assembleDebug` correcto y `lintDebug` con 0 errores.

## 2026-12-23 (0.18.0)
- Versión actual del código: `versionCode 18`, `versionName 0.18.0` (release estable publicada con tag `v0.18.0` y `app-release.apk` firmado con el mismo keystore que 0.17.0).
- **Monitor de uso de Claude Code** en *Ajustes → Uso de Claude Code*: credenciales OAuth de Claude Code cifradas con Android Keystore (fuera de backups/sync), consulta periódica cada 30 min y al abrir la app, avisos al 80/95/100 % de uso, notificación fija opcional con porcentaje restante y alarma de reinicio para avisar cuando vuelve el uso.
- Verificación: 34 tests JUnit en verde (27 de `QuickActionParserTest` + 7 de `ClaudeUsageParserTest`); `assembleDebug` correcto y `lintDebug` con 0 errores (33 warnings).

## 2026-12-22 (0.17.0)
- Versión actual: `versionCode 17`, `versionName 0.17.0` (release estable publicada con tag `v0.17.0` y APK firmado; la 0.16.0 queda en el historial).
- **Acciones rápidas**: botón ⚡ en las barras superiores y recepción de texto/imagen compartida (`ACTION_SEND`); parser en español con alarma, temporizador, evento, recordatorio, nota, enlace, mapas, llamada y apps; vista previa y ejecución con intents del sistema.
- **Google Calendar directo**: inserción en `CalendarContract` con permisos de calendario, selector de calendario/cuenta persistido y fallback a formulario prellenado si falta permiso o falla la escritura.
- **OCR local**: ML Kit Text Recognition v2 (`text-recognition:16.0.1`) con modelo latino empaquetado y offline para capturas/imágenes compartidas; la imagen puede guardarse como adjunto de nota.
- Verificación: 27 tests JUnit de `QuickActionParser` en verde; `assembleDebug` y `lintDebug` correctos (0 errores); probado en emulador alarma, temporizador, evento directo en calendario local, recordatorio, nota, enlace, marcador, texto compartido, captura con OCR y nota con adjunto.

## 2026-12-22 (0.16.0)
- Versión actual: `versionCode 16`, `versionName 0.16.0` (release estable publicada con tag `v0.16.0` y APK firmado; la 0.15.0 queda en el historial).
- Sincronización web: límite de la copia JSON ampliado a 1 MB UTF-8 (1.000.000 bytes) en app y portfolio (antes 800 KB); reglas `listapp/{uid}` y tests actualizados.
- Segunda pasada estética cómic: `ComicAlertDialog`, `ComicButton`, `ComicOutlinedButton`, `ComicTopAppBar` y `ComicFloatingActionButton` con borde de tinta y sombra dura; línea inferior en todas las barras superiores, línea superior en la navegación y sombras en la tarjeta de resumen de estadísticas y la de perfil del foro.
- Corrección de paletas y notas: aplicación instantánea desde *Ajustes*, `LocalContentColor` temático, acento Material3 con contraste garantizado y fondos de nota opacos legibles en todas las paletas y en claro/oscuro.
- Verificación: `assembleDebug` correcto; `lintDebug` con 0 errores; capturas en emulador de inicio, diálogo de nuevo objetivo, cambio inmediato de paletas, lista y editor de notas en claro y oscuro (Clásico y Neón).

## 2026-12-21
- Versión actual: `versionCode 15`, `versionName 0.15.0` (release estable publicada con tag `v0.15.0` y APK firmado; la 0.14.0 queda en el historial).
- Estética cómic renovada: titulares **Bangers** y cuerpo **Nunito** (fuentes propias OFL en `docs/licenses/`), esquema Material3 completo derivado de las paletas, fondo de papel halftone, tarjetas con borde de tinta y sombra dura, y textos/iconos con contraste calculado (`onColor`).
- Barras del sistema legibles en claro y oscuro; 13 pantallas con `Scaffold` transparente para mostrar el fondo de cómic.
- Verificación: `assembleDebug` correcto; `lintDebug` con 0 errores; capturas revisadas en emulador (claro/oscuro, selector de tema, editor, tarjeta y ajustes).

## 2026-12-18
- Versión actual: `versionCode 14`, `versionName 0.14.0` (release estable publicada con tag `v0.14.0` y APK firmado; la 0.13.0 queda en el historial).
- Categorías de la app: Objetivos, Notas, Proyectos IA, Recetas y Guías.
- Pestaña Guías: 5 guías semilla en Markdown (ConexionIA/WSL, compilar mods en Windows, Discord/Vencord, despliegue web con Firebase y mega-plantilla de brief para juegos de navegador), con vista renderizada, edición Markdown, creación e importación `.md`.
- Categoría **ListApp** creada en el foro del portfolio web.
- Cuenta web y foro ListApp integrados en la app (Firebase Auth/Firestore REST): login con la cuenta del portfolio, estado de aprobación, hilos publicados en Markdown, respuestas y creación de hilos pendientes de revisión. Acceso desde *Ajustes → Cuenta web y foro ListApp*.
- Backup unificado: versión de formato 7 (incluye `mealPlan` y `guides`); la copia automática diaria incluye ya las guías.
- ListApp web en `/secreto/listapp` con objetivos, notas, recetas, menú semanal, proyectos/plantillas IA, guías y copia/sincronización; datos por usuario en `listapp/{uid}` (límite 800 KB UTF-8).
- Sincronización manual app ↔ web desde *Ajustes → Cuenta web y foro ListApp*: subir y descargar copia JSON unificada; estado y última sincronización guardados en preferencias.
- Cuenta admin tratada como activa en el login de ListApp (falso «pendiente de aprobación» corregido).
- Verificación: `assembleDebug` correcto; `lintDebug` con 0 errores; contrato REST validado contra emuladores (pendiente prueba real con cuenta aprobada y prueba cruzada app/web).
