# AGENTS.md

## Contexto
- `ListApp`: app **Android** (Kotlin + Jetpack Compose, Material 3) de listas de objetivos con subtareas, hábitos recurrentes con rachas, estadísticas, widget, notificaciones desplegables con checkboxes, recordatorios individuales con snooze, búsqueda, etiquetas, orden manual arrastrando, modo oscuro/paletas, accesibilidad TalkBack, bloc de notas con contraseña y adjuntos, Proyectos IA con voz/transcripción/Markdown/plantillas de estructura, recetario con importación desde IA, categoría Guías preparada para contenido y futura web, dictado por voz reutilizable con vocabulario y detección español/inglés, actualizador integrado desde GitHub Releases y backup JSON unificado.
- Remoto GitHub: `Chico-Estudioso/ListApp`, rama por defecto `main`.
- `minSdk 26`, `targetSdk 35`, AGP 8.7.3, Kotlin 2.0.21, Gradle 8.9 (wrapper), JDK 17.

## Comandos
- Compilar APK debug: `./gradlew assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk`.
- Compilar APK release: `./gradlew assembleRelease` → `app/build/outputs/apk/release/app-release.apk` si existe `keystore.properties` (firma configurada en `app/build.gradle.kts` leyendo `storeFile`, `storePassword`, `keyAlias`, `keyPassword`); sin ese archivo genera `app-release-unsigned.apk`.
- Instalar en dispositivo/emulador: `./gradlew installDebug`.
- Lint: `./gradlew lintDebug` (0 errores; warnings de versiones/iconos).
- Requiere JDK 17 y Android SDK (`platforms;android-35`, `build-tools;35.0.0`). `local.properties` es local y no se commitea.
- No hay tests automatizados todavía; verifica al menos con `assembleDebug` y `lintDebug`.
- Versión actual en `app/build.gradle.kts` (`versionCode`/`versionName`). `keystore.properties`, `*.jks` y `*.keystore` están en `.gitignore` y no deben commitearse nunca; las releases se publican con `gh release create <tag> app/build/outputs/apk/release/app-release.apk`.

## Flujo obligatorio de releases y actualización automática
- **Cada vez que se añada cualquier cambio y se publique una versión**, hay que dejar una release que el actualizador integrado pueda detectar sin pasos manuales:
  1. Incrementar `versionCode` (siempre +1 o más) y `versionName` (semver, p. ej. `0.9.1`) en `app/build.gradle.kts`.
  2. Compilar el APK firmado con el keystore de siempre: `./gradlew assembleRelease` → `app/build/outputs/apk/release/app-release.apk`. Nunca cambiar de keystore ni publicar un APK sin firmar: si la firma no coincide, Android no instalará la actualización encima.
  3. Fusionar los cambios en `main` y crear un tag de versión (`vX.Y.Z`) apuntando al commit de `main`.
  4. Publicar la release **estable** (no borrador ni pre-release) con el APK adjunto y con nombre `app-release.apk`:
     ```bash
     gh release create vX.Y.Z app/build/outputs/apk/release/app-release.apk \
       --title "ListApp X.Y.Z" --notes "Notas de la versión."
     ```
- El actualizador (`updates/AppUpdater.kt`) consulta `/repos/Chico-Estudioso/ListApp/releases/latest`; GitHub solo marca como `latest` la última release estable publicada. Por tanto, si se olvida publicar la release con el APK adjunto, o se publica como borrador/pre-release, la actualización automática no saltará en los usuarios.
- Verificar tras publicar que `gh release view --json isDraft,isPrerelease,assets` muestra `isDraft=false`, `isPrerelease=false` y el asset `app-release.apk`.
- A partir de la 0.9.0, cualquier versión publicada con este flujo aparece automáticamente en *Ajustes → Actualizaciones → Buscar actualización* sin que el usuario tenga que visitar GitHub ni desinstalar la app.

## Arquitectura
- `app/src/main/java/com/chicoestudioso/listapp/`
  - `MainActivity.kt`: entrada Compose; pide `POST_NOTIFICATIONS` (API 33+), mantiene estado de tema (`darkMode`/`palette`), `largeText` (escala `LocalDensity` ×1,25) y `highContrast`, y refresca el ViewModel en `onResume` (por cambios desde notificación/widget).
  - `data/Goal.kt`: modelo `Goal` + `SubTask` + `Recurrence` y helpers `periodStart`/`periodEnd`.
  - `data/GoalJson.kt`: serialización JSON (persistencia y backup). Al añadir campos a `Goal` actualiza `encode`/`decode` con `opt*` para migrar datos viejos.
  - `data/GoalRepository.kt`: SharedPreferences + `GoalJson` (no Room/KSP). `toggleGoal` gestiona rachas y recurrentes; `normalizeRecurring` resetea objetivos recurrentes al cambiar de día/semana. Los recurrentes se basan en `lastCompletedAt`, `streak`, `bestStreak` y `completionLog`.
  - `data/GoalViewModel.kt`: `StateFlow`; tras persistir llama a `NotificationHelper.syncIfActive` y `GoalsWidgetProvider.updateAll`, y programa/cancela recordatorios individuales. El UI no debe duplicar esas llamadas.
  - `data/Note.kt` + `NoteJson`/`NoteRepository`/`NoteViewModel`: notas de texto/checklist, etiquetas, adjuntos (`NoteAttachment`) y contraseña (`passwordHash`/`passwordSalt` con PBKDF2 vía `NoteSecurity`). `NoteFileStore` copia adjuntos a `filesDir/note_attachments` y los abre con `FileProvider` (`${applicationId}.fileprovider`, `res/xml/file_paths.xml`). Al borrar nota/adjunto se borran sus archivos.
  - `data/AiProject.kt` + `AiProjectJson`/`AiProjectRepository`/`AiProjectViewModel`/`AiProjectMarkdown.kt`: proyectos con estado, pasos, ideas, etiquetas, archivos, prompt, transcripciones (texto + audio opcional) y `structureTemplateIds` (plantillas vinculadas). `AiProjectMarkdown.build(project, templates)` genera el Markdown exportable e incluye las plantillas vinculadas.
  - `data/AiStructureTemplate.kt` + `AiTemplateJson`/`AiTemplateRepository`/`AiTemplateViewModel`: plantillas de estructura/prompt reutilizables. Si no hay preferencia guardada, el repositorio carga una plantilla maestra por defecto (changelog, roadmap, autoría de PRs sin firmas de IA, etc.). `AiTemplateViewModel` persiste crear/editar/duplicar/borrar/importar.
  - `data/Recipe.kt` + `RecipeJson`/`RecipeRepository`/`RecipeViewModel`: recetas con metadatos (porciones, tiempos, dificultad, etiquetas), `ingredients` (lista de la compra), `steps`, `recommendations`, `suggestions` (`RecipeSuggestion` con fecha), `favorite`, `cookCount` y `lastCookedAt`. `RecipeImport` parsea el Markdown del prompt o JSON equivalente; `RecipePrompt.TEXT` es el prompt copiable para IA (no confundir con las plantillas de estructura).
  - `data/Guide.kt` + `GuideJson`/`GuideRepository`/`GuideViewModel`: guías de consulta agrupadas por `topic`, con `summary`, `content`, `tags`, `order` y `sourceUrl` (preparado para enlazar/sincronizar con la web del usuario). La pestaña *Guías* está vacía a la espera de que se definan las temáticas y su contenido.
  - `data/DictationVocabulary.kt`: enum `DictationLanguage` (AUTO/SPANISH/ENGLISH), términos de sesgo por defecto (nombres propios y extranjerismos como *One Piece*), alias de corrección (p. ej. «one pis» → «One Piece») y `applyCorrections` para restaurar mayúsculas. El vocabulario personalizado y el idioma se guardan en `AppSettings`.
  - `data/BackupJson.kt`: backup unificado `{format, version, goals, notes, aiProjects, aiTemplates, recipes, guides}`; si el JSON importado es un array se interpreta como backup antiguo de solo objetivos y los campos ausentes (`aiTemplates`, `recipes`, `guides`) quedan `null` para conservar los datos actuales. Exportar/importar no copia archivos adjuntos.
  - `audio/AudioRecorder.kt`: grabación `.m4a` con `MediaRecorder` en almacenamiento interno. El dictado a texto usa `SpeechRecognizer` del sistema a través de `DictationButton` (no hay motor offline propio).
  - `updates/AppUpdater.kt`: actualizador integrado. Consulta `https://api.github.com/repos/Chico-Estudioso/ListApp/releases/latest`, compara `versionName` con el tag (`isNewerVersion`), descarga el asset APK a `filesDir/updates/listapp-update.apk` (progreso 0..100), pide permiso `REQUEST_INSTALL_PACKAGES` (`ACTION_MANAGE_UNKNOWN_APP_SOURCES`) si falta y lanza el instalador del sistema con `FileProvider` (`file_paths.xml` expone `updates/`). Permisos en el manifest: `INTERNET`, `REQUEST_INSTALL_PACKAGES`.
  - `notifications/NotificationHelper.kt`: notificación resumen (id 1001, `RemoteViews` en `res/layout/notification_goals_*.xml` + `notification_goal_row.xml`) y notificación individual por objetivo (`goalNotificationId`). `GoalIntents` centraliza los `PendingIntent`.
  - `notifications/NotificationActionReceiver.kt`: acciones toggle, marcar hecho, posponer 10 min, refrescar y ocultar; actualiza notificación y widget.
  - `notifications/GoalReminderScheduler.kt` + `GoalReminderWorker.kt`: recordatorio único por objetivo (WorkManager, nombre `goal_reminder_<id>`).
  - `notifications/ReminderScheduler.kt` + `ReminderWorker.kt`: recordatorio diario global.
  - `widget/GoalsWidgetProvider.kt`: widget con `RemoteViews` (`res/layout/widget_*.xml`, config en `res/xml/goals_widget_info.xml`); usa checkboxes como `ImageView` con `ic_checkbox_*`.
  - `ui/MainScreen.kt`: pestañas inferiores (Objetivos/Notas/Proyectos IA/Recetas/Guías), filtros, búsqueda, orden (Manual/Prioridad/Fecha/Título), drag & drop manual con `detectDragGesturesAfterLongPress` y acciones TalkBack para mover, launchers de exportar/importar y navegación a estadísticas.
  - `ui/GuidesScreen.kt`: listado de guías agrupadas por tema con búsqueda, filtro por tema, tarjetas y detalle con contenido seleccionable; estados vacíos preparados para la nueva categoría.
  - `ui/components/Dictation.kt`: `DictationButton` reutilizable (micrófono de 48 dp pensado como `trailingIcon` de un `OutlinedTextField`). Usa `SpeechRecognizer` en la propia app con resultados parciales, `EXTRA_BIASING_STRINGS` (API 33+), detección/cambio de idioma (API 34+) y permisos `RECORD_AUDIO` en tiempo de ejecución. El manifest declara `<queries>` para `android.speech.RecognitionService`.
  - `ui/NotesScreen.kt` + `ui/components/NoteEditorScreen.kt`: bloc de notas, búsqueda/filtros/orden, desbloqueo con contraseña y editor con checklist, colores, etiquetas, adjuntos y contraseña. `ui/NoteColors.kt` mapea `NoteColor` a `ComicColors`.
  - `ui/AiProjectsScreen.kt` + `ui/components/AiProjectEditorScreen.kt`: Proyectos IA, editor con pasos/ideas/archivos/prompt, selección de plantillas de estructura vinculadas, dictado en los campos y transcripciones, grabación de audio, edición de transcripciones y exportación Markdown (incluye las plantillas vinculadas).
  - `ui/AiTemplatesScreen.kt`: listado/editor de plantillas de estructura con botón de copiar al portapapeles; accesible desde el botón *Plantillas* de la barra superior de Proyectos IA.
  - `ui/RecipesScreen.kt` + `ui/components/RecipeDetailScreen.kt` + `ui/components/RecipeEditorScreen.kt`: recetario con búsqueda/filtros/orden/favoritas, diálogos de prompt IA y pegado/importación, detalle por pestañas (Resumen, Compra con checkboxes y copiar, Pasos, Consejos, Notas con sugerencias), contador de veces cocinada y editor manual completo.
  - `ui/components/AttachmentViews.kt`: `AttachmentRow` compartido (miniatura de imagen, reproducir audio, abrir con `FileProvider`, quitar). `openAttachment` lanza el visor del sistema.
  - `ui/StatsScreen.kt`: resumen, últimos 7 días, categorías y rachas con semántica accesible.
  - `ui/components/`: `GoalCard`, `GoalEditorDialog`, `SubtasksDialog`, `SettingsDialog` (incluye *Actualizaciones* con estados de comprobación, descarga, permiso e instalación, y *Dictado por voz* con idioma y vocabulario personalizado), `NoteEditorScreen`, `AiProjectEditorScreen`, `AttachmentViews`, `RecipeEditorScreen`, `RecipeDetailScreen`, `Dictation`.
  - `ui/theme/Theme.kt`: `ComicPalette`, `ComicColors`, `LocalComicColors`, `comicColorsFor(palette, darkMode, highContrast)`, `ListAppTheme(darkMode, palette, highContrast)`.

## Convenciones y gotchas
- Responde siempre en **español**.
- Los colores se leen de `LocalComicColors.current` (`comic.ink`, `comic.paper`, `comic.yellow`, ...); no uses los antiguos top-level `Ink`/`Pop*` (ya no existen) ni hardcodees colores nuevos.
- Solo está `material-icons-core`: no uses iconos de `material-icons-extended` sin añadir la dependencia.
- En layouts `RemoteViews` (notificación y widget) solo se pueden usar vistas soportadas; fija colores con `setInt(id, "setTextColor", color)` y usa `ImageView` para los checkboxes. Usa `setContentDescription(id, texto)` para accesibilidad (checkboxes y filas).
- Accesibilidad: los `IconButton` interactivos deben tener objetivo táctil de 48 dp y `contentDescription` descriptivo; los checkboxes llevan `contentDescription`/`stateDescription`; textos de error usan `liveRegion = LiveRegionMode.Polite`.
- `NoteJson`/`AiProjectJson`: usar `opt*` al decodificar para migrar datos; los adjuntos guardan `localPath` absoluto dentro de `filesDir/note_attachments`.
- En UI, `NoteViewModel`/`AiProjectViewModel` gestionan borrado y duplicado de archivos adjuntos; no borres archivos a mano salvo adjuntos nuevos descartados antes de guardar.
- Dictado: en cualquier campo de texto nuevo donde se pueda dictar, usar `DictationButton` como `trailingIcon` del `OutlinedTextField` (cerca de la zona de escritura), no lanzar `RecognizerIntent` directamente. Mantener `DictationVocabulary` y el vocabulario configurable en Ajustes; no eliminar la corrección de variantes ni las pistas de sesgo.
- Guías: la pestaña está creada pero sin contenido; no inventar temas ni guías hasta que el dueño los indique. `Guide.sourceUrl` queda preparado para la futura conexión con su web.
- Recetas: el formato que espera `RecipeImport` debe mantener los encabezados `## Lista de la compra`, `## Pasos`, `## Recomendaciones` y `## Sugerencias para la próxima vez`; si cambias el prompt de `RecipePrompt.TEXT`, actualiza el parser y viceversa. Las sugerencias se guardan por receta y se muestran con fecha; `markCooked` incrementa `cookCount` y actualiza `lastCookedAt`.
- Actualizaciones: cada release debe incrementar `versionCode` y `versionName`, firmarse con el mismo keystore y llevar adjunto un `.apk` (preferiblemente `app-release.apk`); el actualizador ignora borradores/pre-releases y solo instala si el tag es mayor que `versionName`. La descarga va a `filesDir/updates/` y el instalador del sistema siempre pide confirmación (Android no permite instalar en silencio sin permisos especiales de sistema).
- Los `PendingIntent` usan `FLAG_IMMUTABLE`; los requestCode de acciones por objetivo derivan de `goal.id.hashCode()`.
- Al tocar un objetivo recurrente, `completed` significa "hecho en el periodo actual"; no lo marques como completado permanente.
- No commitees `local.properties`, `build/`, `.gradle/` ni `amdgpu-install_*.deb` (ya están en `.gitignore`).
- Flujo pedido por el dueño: entregar cambios vía **pull request** contra `main` en GitHub (no push directo a `main`).
