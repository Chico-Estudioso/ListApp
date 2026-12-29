# Seguimiento

## 2026-12-24

### Hecho
- Implementada la pestaña **Repos** (ListApp 0.19.0) para seguir novedades de repositorios de GitHub:
  - Paquete `repos/`: `RepoModels.kt` (modelos, `RepoLinkParser`, `RepoJson`), `GitHubEventsParser.kt` (releases, tags, PRs, issues, commits y forks; descarta ruido), `GitHubClient.kt` (API REST pública con token opcional y errores en español), `ReposRepository.kt` (preferencias propias `listapp_repos`, token de GitHub y clave de IA cifrados AES/GCM + Android Keystore, contador diario de IA y último error, fuera de backups y sincronización web), `RepoSummarizer.kt` (IA Gemini/Anthropic/OpenAI-compatible con salida JSON en español + fallback local ML Kit translate/language-id y resumen extractivo), `RepoNewsService.kt` (alta con línea base leída, refresco con no vistos, topes de historial, marcar leída/todo leído, borrado y notificación agrupada), `ReposNotifier.kt` (canal `repos_news_channel`, notificación id 4001 que abre Repos), `ReposScheduler.kt`/`RepoNewsWorker.kt` (WorkManager cada 3 h con red) y `RepoNewsViewModel.kt`.
  - `ui/ReposScreen.kt`: añadir repo por enlace dictado/pegado, actualizar, lista de repos con estado/error/borrado, filtros por repo, tarjetas de novedades con indicador de no leída, «Abrir en GitHub», «Marcar leída» y «Marcar todo leído».
  - `ui/components/ReposSettingsSection.kt` en *Ajustes → Novedades de repos*: avisos sí/no, token de GitHub opcional, proveedor/modelo/clave/URL base de IA, estado de cifrado y último error de IA.
  - `MainScreen`: nueva pestaña inferior **Repos** con insignia de no leídas; etiqueta de Proyectos IA acortada a «Proyectos» para que quepan las 6 pestañas. `MainActivity` abre la pestaña Repos al tocar la notificación; `ListApp.onCreate` programa `ReposScheduler`.
  - Dependencias ML Kit `translate:17.0.3` y `language-id:17.0.6`; tests `RepoNewsTest` (enlaces, parser de eventos, roundtrip JSON, resumen extractivo y parser de respuesta IA).
  - Documentación actualizada (`README.md`, `AGENTS.md`, `docs/decisiones.md`).
- Verificación: 39 tests JUnit en verde (`QuickActionParserTest` 27, `ClaudeUsageParserTest` 7 y `RepoNewsTest` 5); `assembleDebug` correcto y `lintDebug` con 0 errores.
- **Release 0.19.0** fusionada en `main` vía PR, firmada con el keystore de siempre y publicada como release estable `v0.19.0` con `app-release.apk`.

### Pendiente
- Probar en dispositivo real con repositorios públicos y privados, token de GitHub, proveedores de IA y sin conexión; comprobar la descarga inicial del modelo de traducción local de ML Kit y el aviso agrupado al llegar novedades.
- Confirmar en la app instalada que el actualizador detecta la 0.19.0.

## 2026-12-23

### Hecho
- Implementado el **Monitor de uso de Claude Code** dentro de ListApp (0.18.0):
  - Paquete `claude/`: `ClaudeUsage` (modelos y parser de credenciales `~/.claude/.credentials.json` + respuesta `/api/oauth/usage`), `ClaudeUsageRepository` (preferencias propias `claude_usage`, credenciales cifradas con AES/GCM y Android Keystore, snapshot de uso y ajustes; fuera de backups y sincronización web), `ClaudeUsageService` (consulta el uso compartido de la cuenta con el token OAuth, refresca el token en `console.anthropic.com/v1/oauth/token` y guarda errores), `ClaudeUsageScheduler` (WorkManager cada 30 min y AlarmManager exacto/inexacto para el reinicio), `ClaudeUsageWorker`, `ClaudeUsageResetReceiver` (alarmas de reinicio + `BOOT_COMPLETED`/`MY_PACKAGE_REPLACED`) y `ClaudeUsageNotifier` (canal `claude_usage_channel`, avisos al 80/95/100 % de uso, notificación al reiniciarse el límite y notificación fija opcional con el porcentaje restante).
  - `ui/components/ClaudeUsageSection.kt` dentro de *Ajustes → Uso de Claude Code*: pegar o importar credenciales, activar/desactivar monitor, ver porcentajes restantes de 5 horas/semanal y por modelo, actualizar ahora, mostrar notificación de uso y configurar avisos/alarmas exactas.
  - Manifest: `RECEIVE_BOOT_COMPLETED`, `SCHEDULE_EXACT_ALARM` y receiver del monitor. `ListApp` reaplica el scheduler al arrancar; `MainScreen` refresca al abrir si el dato tiene más de 5 minutos.
  - Tests JUnit de `ClaudeUsageParser` (credenciales, ventanas de uso, resets en ISO/epoch y roundtrip JSON) y dependencia de test `org.json:json:20240303`.
  - Documentación actualizada (`README.md`, `AGENTS.md`, `docs/decisiones.md`).

### Pendiente
- Probar en dispositivo real con credenciales reales de Claude Code (login, refresco de token, avisos de umbral y notificación de reinicio con permiso de alarmas exactas); comprobar que el refresco de token no interfiere con la sesión del PC.
- Release 0.18.0 fusionada en `main` (PR #18), firmada con el keystore de siempre (certificado idéntico a 0.17.0) y publicada como release estable con tag `v0.18.0` y `app-release.apk` adjunto.
- El automatizador tipo SK-Kit queda para una siguiente entrega (módulo de automatizaciones con `AccessibilityService` temporal y contraseña, sin Shizuku).
- Verificación: 34 tests JUnit en verde (`QuickActionParserTest` 27 + `ClaudeUsageParserTest` 7); `assembleDebug` y `lintDebug` correctos (0 errores, 33 warnings).

## 2026-12-22

### Hecho
- Implementadas las **Acciones rápidas** (ListApp 0.17.0), con botón ⚡ en las barras superiores de Objetivos, Notas, Proyectos IA, Recetas y Guías:
  - Paquete nuevo `actions/`: `QuickAction` (modelo de acciones), `QuickActionParser` (parser en español con normalización sin tildes, fechas relativas/explícitas, horas con «y media/cuarto/menos cuarto», rangos, PM/AM, periodos del día, duraciones y limpieza del título), `AppTargets` (catálogo de apps frecuentes por paquete/acción especial, sin `QUERY_ALL_PACKAGES`), `SharedPayload` (texto o imagen compartida), `OcrHelper` (OCR local con ML Kit `text-recognition:16.0.1`, modelo latino empaquetado y offline), `QuickActionCalendar` (lectura de calendarios editables e inserción directa en `CalendarContract`, con fallback a `ACTION_INSERT`) y `QuickActionExecutor` (alarma/temporizador con `AlarmClock`, URL, mapas, llamada con `ACTION_DIAL`, apertura de apps, calendario y mensajes de resultado).
  - `ui/components/QuickActionDialog.kt`: campo de texto con `DictationButton`, chips de ejemplo, vista previa antes de ejecutar, botón «Guardar como nota» (con adjunto de imagen si viene de OCR), selector de calendario/cuenta persistido en `AppSettings.quickCalendarId` y solicitud de permisos `READ_CALENDAR`/`WRITE_CALENDAR` con auto-inserción o fallback al formulario. `QuickActionButton.kt`: botón ⚡ accesible con `contentDescription = "Acción rápida"`.
  - `MainActivity` (`launchMode="singleTop"`) recibe `ACTION_SEND` de texto o imagen (incluida cuando la app ya estaba abierta vía `onNewIntent`); las imágenes compartidas se procesan con OCR local y se abre la acción rápida con el texto reconocido y la imagen adjunta. Manifest con permisos de calendario y alarma, filtros `ACTION_SEND` y `<queries>` para voz, launcher y paquetes conocidos.
  - Tests JUnit del parser (`QuickActionParserTest`, 27 tests) con `testDebugUnitTest`; probados en emulador alarma, temporizador, evento con inserción directa en calendario local, recordatorio/objetivo, nota, enlace web, marcador, texto compartido y captura compartida con OCR y guardado como nota con adjunto.
  - **Release 0.17.0** publicada (`v0.17.0`, release estable con `app-release.apk`): `versionCode 17`, `versionName 0.17.0`.
- Corregidas las **paletas de colores** y la **legibilidad de las notas** (reporte del usuario «las paletas de colores no funcionan y el texto de las notas se ve fatal por los colores»):
  - `SettingsDialog`: los switches de modo oscuro, modo compacto, texto grande y alto contraste, y los chips de paleta aplican el cambio al instante (`onThemeChange`, `onCompactModeChange`, `onAccessibilityChange`) en lugar de esperar a *Guardar*; antes solo cambiaban el estado local y parecía que las paletas no hacían nada.
  - `Theme.kt`: `ListAppTheme` proporciona `LocalContentColor = comic.ink`, así los `Text` sin color explícito dentro de `Scaffold(containerColor = Color.Transparent)` dejan de heredar negro y se leen en modo oscuro y paletas oscuras (títulos y etiquetas del editor de notas, entre otros). El `primary` de Material3 pasa por `readableAccent` para mantener contraste sobre las tarjetas en paletas claras (Neón, Pastel) y oscuras; los componentes cómic siguen usando `comic.blue` puro.
  - `NoteColors.kt`: `noteColorContainer` devuelve fondos opacos (`lerp` con `comic.card`) legibles con `comic.ink` en claro y oscuro; nuevo `noteColorAccent` para los puntos del selector de color. `NotesScreen` pinta las etiquetas con tinta legible, `NoteEditorScreen` corrige el contraste del botón *MD* sobre la barra amarilla y `ComicButton` usa `comic.blue`/`onColor` por defecto. `AiProjectsScreen` corrige el botón *Plantillas* de la barra amarilla con `onColor(comic.yellow)`.
  - Verificado en emulador: cambio inmediato de paleta en *Ajustes* (Retro/Clásico) y en el selector 🎨, modo claro y oscuro, tarjeta de nota amarilla y editor de notas en Clásico y Neón; `assembleDebug` y `lintDebug` correctos (0 errores).
- **Release 0.16.0** publicada (`v0.16.0`, release estable con `app-release.apk`): incluye el límite de 1 MB, la segunda pasada estética cómic y estas correcciones de paletas y notas.

### Pendiente
- Probar en un dispositivo real las Acciones rápidas con dictado por voz, calendarios reales de Google/cuentas (inserción directa y fallback al formulario), OCR con capturas reales y apertura de apps instaladas (WhatsApp, mapas, etc.).
- Probar el login y el foro reales en producción con una cuenta de miembro aprobada (y aprobar hilos `pending` desde `/secreto/ajustes`).
- Comprobar en dos dispositivos (navegador + app) que subir desde la app y descargar en la web (y al revés) deja los datos iguales; los adjuntos no viajan en la copia.
- Comprobar desde la app instalada que el aviso de actualización detecta la 0.17.0.

## 2026-12-21

### Hecho
- Renovada la estética cómic de la app para corregir la letra borrosa y los colores Material3 que se filtraban en diálogos, menús y campos:
  - Tipografías propias empaquetadas en `res/font/`: **Bangers** para titulares (`display*`, `headline*`, `titleLarge`) y **Nunito** variable con pesos para cuerpo y controles (`titleMedium` en adelante); licencias OFL en `docs/licenses/`. Se elimina `FontFamily.Cursive`.
  - `Theme.kt`: esquema Material3 completo derivado de `ComicColors` (`primary/secondary/tertiary` y contenedores, `surfaceContainer*`, `inverseSurface`, `error*`, `outline*`, `scrim`, `surfaceTint` transparente); helper `ComicColors.onColor(color)` para texto/iconos legibles sobre colores de la paleta (barras, chips, FAB, checkboxes).
  - Fondo de papel con trama de puntos halftone (`Modifier.comicPaper`) en la raíz del tema; las 13 pantallas con `Scaffold` usan `containerColor = Color.Transparent` para dejar verlo.
  - Sombras duras de cómic (`Modifier.comicShadow`) y bordes más gruesos en las tarjetas principales (objetivos, notas, proyectos, plantillas, guías, recetas, estadísticas, menú semanal, foro y tarjeta de progreso), con elevación Material a 0; líneas de tinta en las barras superior e inferior.
  - `MainActivity`: iconos de barras del sistema ajustados con `WindowCompat` (barra de estado con iconos oscuros sobre la barra amarilla; navegación según `darkMode`).
  - Verificado en emulador con capturas en modo claro y oscuro (paletas Clásico y Neón), selector de tema, editor de objetivo, tarjeta y ajustes.
- **Release 0.15.0**: `versionCode 15`, `versionName 0.15.0`, APK release firmado con el keystore de siempre y release estable con `app-release.apk` adjunto.
- **Release 0.16.0**: `versionCode 16`, `versionName 0.16.0`:
  - Límite de la copia en la nube de ListApp ampliado de 800 KB a **1 MB UTF-8 (1.000.000 bytes)** en la app (`PortfolioApi.MAX_BACKUP_BYTES`), la web del portfolio (`LISTAPP_PAYLOAD_LIMIT`), las reglas de Firestore (`listapp/{uid}`, `<= 1000000`) y sus tests; queda margen bajo el límite de 1 MiB por documento.
  - Componentes de cómic reutilizables en `ui/components/ComicControls.kt`: `ComicAlertDialog`, `ComicButton`, `ComicOutlinedButton`, `ComicTopAppBar` y `ComicFloatingActionButton`, aplicados en todas las pantallas, diálogos y editores (borde de tinta, sombra dura y línea inferior en todas las barras superiores).
  - `ComicModifiers.kt`: nuevos modificadores `comicInkLine` (línea de tinta en el borde superior/inferior) y `comicOutline` (borde dibujado sobre el contenido); barra inferior de navegación con línea de tinta y sombras duras añadidas a las tarjetas que faltaban (resumen de estadísticas y perfil del foro).
  - APK release firmado con el keystore de siempre y release estable con `app-release.apk` adjunto.

### Pendiente
- Probar el login y el foro reales en producción con una cuenta de miembro aprobada (y aprobar hilos `pending` desde `/secreto/ajustes`).
- Comprobar en dos dispositivos (navegador + app) que subir desde la app y descargar en la web (y al revés) deja los datos iguales; los adjuntos no viajan en la copia.
- Comprobar desde la app instalada que el aviso de actualización detecta la 0.16.0.

## 2026-12-18

### Hecho
- Instalado y autenticado GitHub CLI (`gh` 2.108.0) con scopes `gist`, `read:org`, `repo` y `workflow`.
- Creada la categoría **Guías** en la app:
  - Nueva pestaña inferior *Guías* en `MainScreen`.
  - Modelo `Guide`, `GuideJson`, `GuideRepository` y `GuideViewModel`.
  - Pantalla `GuidesScreen` con búsqueda, filtro por tema, listado agrupado y detalle.
  - `Guide.sourceUrl` preparado para la futura conexión con la web del usuario.
  - Incluida en el backup unificado (`BackupJson` v6) con compatibilidad hacia atrás.
- Renovado el dictado por voz:
  - Nuevo componente reutilizable `DictationButton`, colocado dentro de cada campo de texto editable (objetivos, subtareas, notas, proyectos IA, plantillas, recetas y sugerencias).
  - `SpeechRecognizer` propio con resultados parciales en directo, inserción del texto al terminar y corrección de variantes.
  - Vocabulario de sesgo con nombres propios y extranjerismos (incluye *One Piece*), alias como «one pis» → «One Piece» y vocabulario personalizado en *Ajustes → Dictado por voz*.
  - Idioma de dictado configurable (Automático/Español/Inglés) y detección/cambio automático español-inglés en Android 14+.
  - Permiso `RECORD_AUDIO` solicitado al pulsar el micrófono y `<queries>` de `RecognitionService` en el manifest.
- Convertida la categoría **Guías** a Markdown completo:
  - Nuevo renderizador propio `MarkdownText` (encabezados, énfasis, código, listas/checkboxes, citas, reglas, tablas y enlaces pulsables) sin dependencias externas.
  - Parser `GuideMarkdown` con front matter opcional (`topic`, `title`, `summary`, `tags`, `order`, `sourceUrl`) y derivación de título/resumen.
  - `GuideRepository` siembra las guías desde `assets/guias` si no hay datos guardados; `GuideViewModel` añade crear/editar, importar `.md` y borrar.
  - `GuidesScreen` muestra el Markdown renderizado por defecto, con editor Markdown (y vista previa) para editar, botón para nueva guía e importación de archivos `.md`.
  - Búsqueda global ampliada para incluir guías y abrirlas directamente.
- Añadidas 4 guías semilla en `app/src/main/assets/guias/`:
  - `01-conexion-ia-wsl.md` (ConexionIA convertida a Markdown).
  - `02-compilar-mods-windows.md`.
  - `03-discord-vencord.md`.
  - `04-desplegar-web-firebase.md` (guía extensa de despliegue web con Firebase Hosting, dominios, CI/CD, rollback y solución de problemas).
- Integrado `origin/main` (0.12.0) en la rama de trabajo; backup unificado v7 con `mealPlan` y `guides`.
- En el portfolio web se creó la categoría de foro **ListApp** (`categories/listapp`, tipo `foro`, palo ♦, solo miembros, hilos de miembros, revisión previa y comentarios de miembros).
- Vinculada ListApp con la web del portfolio:
  - `data/PortfolioApi.kt`: cliente REST de Firebase Auth (login email/contraseña y renovación de token con `Referer` del dominio por la restricción de la API key) y de Firestore (`members/{uid}`, `runQuery` de hilos publicados de `listapp`, comentarios y `documents:commit` con `REQUEST_TIME` y `{"nullValue": null}` para campos nulos).
  - `data/PortfolioViewModel.kt`: estado de la cuenta, refresco automático del token, carga de miembro/hilos, creación de hilos y respuestas; la sesión se guarda en `AppSettings.webSession` y se limpia al cerrar sesión.
  - `ui/ForumScreen.kt`: login, estado de aprobación, lista de hilos, detalle renderizado en Markdown (`MarkdownText`), respuestas con dictado y diálogo de nuevo hilo (aviso de revisión previa). Accesible desde *Ajustes → Cuenta web y foro ListApp* (con estado de sesión).
  - Probada la sintaxis REST contra el emulador de Auth/Firestore con un script temporal (runQuery, alta de hilo `pending`, aprobación simulada, comentario y listado); no se ha probado el login real contra producción por no tener credenciales de usuario de prueba.
- Verificado con `assembleDebug` y `lintDebug`: build correcto y 0 errores de lint.
- Documentada la integración en el portfolio: `docs/LISTAPP.md`, categoría `listapp` en `scripts/seed-blog.ts`, `docs/ROADMAP.md` (fase 6e) y `docs/FIREBASE_SETUP.md`.
- Fusionados los PR #12 (ListApp) y #23 (Portfolio-MauroSH); el portfolio tiene el README de presentación para pinear y el deploy automático a Hosting.
- Añadida la guía semilla `05-brief-juego-navegador-plantilla.md`: mega-plantilla de brief para generar un juego de navegador con IA, marcada explícitamente como plantilla que el usuario debe modificar SI O SI antes de usarla.
- `GuideRepository` versiona las semillas (`SEED_VERSION = 5`) para añadir la guía nueva una sola vez en instalaciones existentes sin duplicar ni resucitar guías borradas.
- **Release 0.13.0**: `versionCode 13`, `versionName 0.13.0`, APK release firmado con el keystore de siempre y tag `v0.13.0` publicado como release estable con `app-release.apk` adjunto.
- Corregido el falso «pendiente de aprobación» al iniciar sesión con una cuenta admin: `PortfolioApi.fetchMember` lee el claim `role` del ID token y, si es `admin`, la cuenta se trata como activa aunque `members/{uid}` no exista o esté pendiente; `ForumScreen` muestra «Administrador».
- Nuevo apartado **ListApp web** en `/secreto/listapp` del portfolio (Objetivos, Notas, Recetas, Menú semanal, Proyectos IA y plantillas, Guías y copia/sincronización) con la misma estética del rincón secreto, accesible desde la navegación y ligado a la cuenta del portfolio.
- Sincronización Android ↔ web de ListApp:
  - Colección Firestore `listapp/{uid}` con `payload` (backup JSON unificado v7), `updatedAt` y `updatedBy`; reglas restrictivas por dueño y lectura para admin.
  - `PortfolioApi` añade `downloadListAppBackup` y `uploadListAppBackup` (límite 800 KB en UTF-8); `PortfolioViewModel` gestiona subida/descarga con estado, error y última sincronización (`AppSettings.listAppLastSyncAt`).
  - *Ajustes → Cuenta web y foro ListApp → Sincronización con ListApp web*: botones **Subir a la web** y **Descargar de la web**. Descargar reemplaza los datos locales (objetivos, notas, proyectos, plantillas, recetas, menú y guías); los adjuntos siguen siendo solo locales.
  - Corregido `BackupManager.createBackup` para incluir también las guías en la copia automática diaria.
- **Release 0.14.0**: `versionCode 14`, `versionName 0.14.0`, APK release firmado y release estable con `app-release.apk` adjunto.

### Pendiente
- Probar el login y el foro reales en producción con una cuenta de miembro aprobada (y aprobar hilos `pending` desde `/secreto/ajustes`).
- Comprobar en dos dispositivos (navegador + app) que subir desde la app y descargar en la web (y al revés) deja los datos iguales; los adjuntos no viajan en la copia.
- Comprobar desde la app instalada que el aviso de actualización detecta la 0.14.0.

## 2026-12-29

### Hecho
- **Recurrencias flexibles**: nuevos tipos de repetición en objetivos (días concretos lun/mié/vie, fin de semana, cada X días y mensual) con cálculo puro en `RecurrenceSchedule`, migración JSON compatible, rachas adaptadas y selector de días/intervalo en el editor.
- **Papelera**: `TrashStore` guarda 30 días (máx. 120 elementos) objetivos, notas, recetas, guías y proyectos eliminados junto a sus archivos; se restauran desde *Ajustes → Papelera* y las confirmaciones de borrado lo indican.
- **Recordatorios individuales**: notas, recetas, guías y proyectos IA tienen `reminderAt` con selector de fecha/hora y notificación programada con WorkManager (`ItemReminderScheduler`/`ItemReminderWorker`).
- **Búsqueda global con Repos**: `GlobalSearchDialog` busca en repositorios vigilados y novedades, y abre la pestaña Repos.
- **Tema automático**: modo manual, seguir al sistema u oscuro/claro por horario (horas configurables), aplicado en `MainActivity` y disponible en Ajustes y el selector de tema.
- **Cifrado de notas protegidas**: AES-256-GCM con PBKDF2 (`NoteCrypto`) para título, contenido, checklist, etiquetas y adjuntos; las notas antiguas se migran al desbloquearlas y el estado cifrado se conserva en backups.
- **Backup y sincronización ampliados**: JSON v8 con ajustes y adjuntos en base64 (con presupuesto para el límite de 1 MB web), estallado de adjuntos al importar/descargar y diálogo de conflicto con **Fusionar** (`BackupMerger`) o **Reemplazar**.
- Tests unitarios nuevos para `RecurrenceSchedule`, `NoteCrypto`, `ThemeSchedule` y `BackupMerger` (69 tests en total).
- **Release 0.22.0**: `versionCode 23`, `versionName 0.22.0`, APK release firmado y release estable con `app-release.apk` adjunto.

### Pendiente
- Probar en dispositivo el cifrado de adjuntos de notas protegidas y la restauración de la papelera con archivos reales.
- Comprobar la fusión de copias entre dos dispositivos con cambios simultáneos.
- **Release 0.22.1**: botón visible en la parte superior del detalle de cada guía para copiar su Markdown completo al portapapeles.
