# AGENTS.md

## Contexto
- `ListApp`: app **Android** (Kotlin + Jetpack Compose, Material 3) de listas de objetivos con subtareas, hábitos recurrentes con rachas, estadísticas, widget, notificaciones desplegables con checkboxes, recordatorios individuales con snooze, búsqueda, etiquetas, orden manual arrastrando, modo oscuro/paletas, accesibilidad TalkBack, bloc de notas con contraseña y adjuntos, Proyectos IA con voz/transcripción/Markdown/plantillas de estructura, recetario con importación desde IA y backup JSON unificado.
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
  - `data/BackupJson.kt`: backup unificado `{format, version, goals, notes, aiProjects, aiTemplates, recipes}`; si el JSON importado es un array se interpreta como backup antiguo de solo objetivos y los campos ausentes (`aiTemplates`, `recipes`) quedan `null` para conservar los datos actuales. Exportar/importar no copia archivos adjuntos.
  - `audio/AudioRecorder.kt`: grabación `.m4a` con `MediaRecorder` en almacenamiento interno. El dictado a texto usa `RecognizerIntent` del sistema (no hay motor offline propio).
  - `notifications/NotificationHelper.kt`: notificación resumen (id 1001, `RemoteViews` en `res/layout/notification_goals_*.xml` + `notification_goal_row.xml`) y notificación individual por objetivo (`goalNotificationId`). `GoalIntents` centraliza los `PendingIntent`.
  - `notifications/NotificationActionReceiver.kt`: acciones toggle, marcar hecho, posponer 10 min, refrescar y ocultar; actualiza notificación y widget.
  - `notifications/GoalReminderScheduler.kt` + `GoalReminderWorker.kt`: recordatorio único por objetivo (WorkManager, nombre `goal_reminder_<id>`).
  - `notifications/ReminderScheduler.kt` + `ReminderWorker.kt`: recordatorio diario global.
  - `widget/GoalsWidgetProvider.kt`: widget con `RemoteViews` (`res/layout/widget_*.xml`, config en `res/xml/goals_widget_info.xml`); usa checkboxes como `ImageView` con `ic_checkbox_*`.
  - `ui/MainScreen.kt`: pestañas inferiores (Objetivos/Notas/Proyectos IA/Recetas), filtros, búsqueda, orden (Manual/Prioridad/Fecha/Título), drag & drop manual con `detectDragGesturesAfterLongPress` y acciones TalkBack para mover, launchers de exportar/importar y navegación a estadísticas.
  - `ui/NotesScreen.kt` + `ui/components/NoteEditorScreen.kt`: bloc de notas, búsqueda/filtros/orden, desbloqueo con contraseña y editor con checklist, colores, etiquetas, adjuntos y contraseña. `ui/NoteColors.kt` mapea `NoteColor` a `ComicColors`.
  - `ui/AiProjectsScreen.kt` + `ui/components/AiProjectEditorScreen.kt`: Proyectos IA, editor con pasos/ideas/archivos/prompt, selección de plantillas de estructura vinculadas, dictado del sistema, grabación de audio, edición de transcripciones y exportación Markdown (incluye las plantillas vinculadas).
  - `ui/AiTemplatesScreen.kt`: listado/editor de plantillas de estructura con botón de copiar al portapapeles; accesible desde el botón *Plantillas* de la barra superior de Proyectos IA.
  - `ui/RecipesScreen.kt` + `ui/components/RecipeDetailScreen.kt` + `ui/components/RecipeEditorScreen.kt`: recetario con búsqueda/filtros/orden/favoritas, diálogos de prompt IA y pegado/importación, detalle por pestañas (Resumen, Compra con checkboxes y copiar, Pasos, Consejos, Notas con sugerencias), contador de veces cocinada y editor manual completo.
  - `ui/components/AttachmentViews.kt`: `AttachmentRow` compartido (miniatura de imagen, reproducir audio, abrir con `FileProvider`, quitar). `openAttachment` lanza el visor del sistema.
  - `ui/StatsScreen.kt`: resumen, últimos 7 días, categorías y rachas con semántica accesible.
  - `ui/components/`: `GoalCard`, `GoalEditorDialog`, `SubtasksDialog`, `SettingsDialog`, `NoteEditorScreen`, `AiProjectEditorScreen`, `AttachmentViews`, `RecipeEditorScreen`, `RecipeDetailScreen`.
  - `ui/theme/Theme.kt`: `ComicPalette`, `ComicColors`, `LocalComicColors`, `comicColorsFor(palette, darkMode, highContrast)`, `ListAppTheme(darkMode, palette, highContrast)`.

## Convenciones y gotchas
- Responde siempre en **español**.
- Los colores se leen de `LocalComicColors.current` (`comic.ink`, `comic.paper`, `comic.yellow`, ...); no uses los antiguos top-level `Ink`/`Pop*` (ya no existen) ni hardcodees colores nuevos.
- Solo está `material-icons-core`: no uses iconos de `material-icons-extended` sin añadir la dependencia.
- En layouts `RemoteViews` (notificación y widget) solo se pueden usar vistas soportadas; fija colores con `setInt(id, "setTextColor", color)` y usa `ImageView` para los checkboxes. Usa `setContentDescription(id, texto)` para accesibilidad (checkboxes y filas).
- Accesibilidad: los `IconButton` interactivos deben tener objetivo táctil de 48 dp y `contentDescription` descriptivo; los checkboxes llevan `contentDescription`/`stateDescription`; textos de error usan `liveRegion = LiveRegionMode.Polite`.
- `NoteJson`/`AiProjectJson`: usar `opt*` al decodificar para migrar datos; los adjuntos guardan `localPath` absoluto dentro de `filesDir/note_attachments`.
- En UI, `NoteViewModel`/`AiProjectViewModel` gestionan borrado y duplicado de archivos adjuntos; no borres archivos a mano salvo adjuntos nuevos descartados antes de guardar.
- Recetas: el formato que espera `RecipeImport` debe mantener los encabezados `## Lista de la compra`, `## Pasos`, `## Recomendaciones` y `## Sugerencias para la próxima vez`; si cambias el prompt de `RecipePrompt.TEXT`, actualiza el parser y viceversa. Las sugerencias se guardan por receta y se muestran con fecha; `markCooked` incrementa `cookCount` y actualiza `lastCookedAt`.
- Los `PendingIntent` usan `FLAG_IMMUTABLE`; los requestCode de acciones por objetivo derivan de `goal.id.hashCode()`.
- Al tocar un objetivo recurrente, `completed` significa "hecho en el periodo actual"; no lo marques como completado permanente.
- No commitees `local.properties`, `build/`, `.gradle/` ni `amdgpu-install_*.deb` (ya están en `.gitignore`).
- Flujo pedido por el dueño: entregar cambios vía **pull request** contra `main` en GitHub (no push directo a `main`).
