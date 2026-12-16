# AGENTS.md

## Contexto
- `ListApp`: app **Android** (Kotlin + Jetpack Compose, Material 3) de listas de objetivos con subtareas, hábitos recurrentes con rachas, estadísticas, widget, notificaciones desplegables con checkboxes, recordatorios individuales con snooze, búsqueda, etiquetas, orden manual arrastrando, modo oscuro/paletas, accesibilidad TalkBack, bloc de notas con contraseña y adjuntos, Proyectos IA con voz/transcripción/Markdown/plantillas de estructura, recetario con importación desde IA, actualizador integrado desde GitHub Releases y backup JSON unificado.
- Remoto GitHub: `Chico-Estudioso/ListApp`, rama por defecto `main`. Versión actual: 0.12.0.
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
- A partir de la 0.9.0, cualquier versión publicada con este flujo aparece en *Ajustes → Actualizaciones → Buscar actualización* sin que el usuario tenga que visitar GitHub ni desinstalar la app. Desde la 0.10.0, además, al abrir la app se comprueba automáticamente y se muestra un aviso con *Actualizar* si hay una release más nueva; si el usuario pulsa *Ahora no*, se guarda ese tag como pospuesto (`AppSettings.dismissedUpdateTag`) y no se repite hasta que se publique otra versión.

## Arquitectura
- `app/src/main/java/com/chicoestudioso/listapp/`
  - `MainActivity.kt`: entrada Compose; pide `POST_NOTIFICATIONS` (API 33+), mantiene estado de tema (`darkMode`/`palette`), `largeText` (escala `LocalDensity` ×1,25) y `highContrast`, y refresca el ViewModel en `onResume` (por cambios desde notificación/widget).
  - `data/Goal.kt`: modelo `Goal` + `SubTask` + `Recurrence` y helpers `periodStart`/`periodEnd`.
- `data/CustomTheme.kt`: paleta personalizada (`CustomPaletteColors`/`CustomTheme`/`CustomThemeJson`) y helpers hexadecimales; se guarda en `AppSettings.customTheme`.
- `data/MealPlan.kt`: entradas del menú semanal (`MealPlanEntry`), su JSON y `MealPlanRepository`; se incluye en `BackupJson` y `BackupManager`.
- `data/TextToMarkdown.kt`: conversor genérico de texto plano a Markdown (títulos, listas, etiquetas y enlaces); su equivalente CLI es `scripts/text_to_markdown.py` y ambos deben mantener la misma lógica.
  - `data/GoalJson.kt`: serialización JSON (persistencia y backup). Al añadir campos a `Goal` actualiza `encode`/`decode` con `opt*` para migrar datos viejos.
  - `data/GoalRepository.kt`: SharedPreferences + `GoalJson` (no Room/KSP). `toggleGoal` gestiona rachas y recurrentes; `normalizeRecurring` resetea objetivos recurrentes al cambiar de día/semana. Los recurrentes se basan en `lastCompletedAt`, `streak`, `bestStreak` y `completionLog`.
  - `data/GoalViewModel.kt`: `StateFlow`; tras persistir llama a `NotificationHelper.syncIfActive` y `GoalsWidgetProvider.updateAll`, y programa/cancela recordatorios individuales. El UI no debe duplicar esas llamadas.
  - `data/Note.kt` + `NoteJson`/`NoteRepository`/`NoteViewModel`: notas de texto/checklist, etiquetas, adjuntos (`NoteAttachment`) y contraseña (`passwordHash`/`passwordSalt` con PBKDF2 vía `NoteSecurity`). `NoteFileStore` copia adjuntos a `filesDir/note_attachments` y los abre con `FileProvider` (`${applicationId}.fileprovider`, `res/xml/file_paths.xml`). Al borrar nota/adjunto se borran sus archivos.
  - `data/AiProject.kt` + `AiProjectJson`/`AiProjectRepository`/`AiProjectViewModel`/`AiProjectMarkdown.kt`: proyectos con estado, pasos, ideas, etiquetas, archivos, prompt, transcripciones (texto + audio opcional) y `structureTemplateIds` (plantillas vinculadas). `AiProjectMarkdown.build(project, templates)` genera el Markdown exportable e incluye las plantillas vinculadas.
  - `data/AiStructureTemplate.kt` + `AiTemplateJson`/`AiTemplateRepository`/`AiTemplateViewModel`: plantillas de estructura/prompt reutilizables. Si no hay preferencia guardada, el repositorio carga una plantilla maestra por defecto (changelog, roadmap, autoría de PRs sin firmas de IA, etc.). `AiTemplateViewModel` persiste crear/editar/duplicar/borrar/importar.
  - `data/Recipe.kt` + `RecipeJson`/`RecipeRepository`/`RecipeViewModel`: recetas con metadatos (porciones, tiempos, dificultad, etiquetas), `ingredients` (lista de la compra), `steps`, `recommendations`, `suggestions` (`RecipeSuggestion` con fecha), `favorite`, `cookCount` y `lastCookedAt`. `RecipeImport` parsea el Markdown del prompt o JSON equivalente; `RecipePrompt.TEXT` es el prompt copiable para IA (no confundir con las plantillas de estructura).
  - `data/BackupJson.kt`: backup unificado `{format, version, goals, notes, aiProjects, aiTemplates, recipes, mealPlan}`; si el JSON importado es un array se interpreta como backup antiguo de solo objetivos y los campos ausentes (`aiTemplates`, `recipes`, `mealPlan`) quedan `null` para conservar los datos actuales. Exportar/importar no copia archivos adjuntos.
- `focus/FocusManager.kt` + `FocusWorker.kt`: sesión de enfoque/Pomodoro persistida en `AppSettings` y programada con WorkManager; al terminar registra la sesión y notifica con `NotificationHelper.showFocusFinished`.
- `backup/BackupManager.kt` + `BackupScheduler.kt` + `BackupWorker.kt`: copia JSON diaria opcional en `filesDir/backups` (conserva 7), comparte la última con `FileProvider` (`file_paths.xml` expone `backups/`). Se reaplica desde `ListApp.onCreate`.
- `data/Recipe.kt`/`RecipeJson.kt`: incluyen `coverImage` y `stepPhotos` (`RecipeStepPhoto`); `RecipeViewModel` importa/borra archivos de fotos y gestiona `mealPlan` (también persiste en `MealPlanRepository`).
  - `audio/AudioRecorder.kt`: grabación `.m4a` con `MediaRecorder` en almacenamiento interno. El dictado a texto usa `RecognizerIntent` del sistema (no hay motor offline propio).
  - `updates/AppUpdater.kt`: actualizador integrado. Consulta `https://api.github.com/repos/Chico-Estudioso/ListApp/releases/latest`, compara `versionName` con el tag (`isNewerVersion`), descarga el asset APK a `filesDir/updates/listapp-update.apk` (progreso 0..100), pide permiso `REQUEST_INSTALL_PACKAGES` (`ACTION_MANAGE_UNKNOWN_APP_SOURCES`) si falta y lanza el instalador del sistema con `FileProvider` (`file_paths.xml` expone `updates/`). Permisos en el manifest: `INTERNET`, `REQUEST_INSTALL_PACKAGES`. `attemptInstallUpdate` centraliza el intento de instalación para los avisos.
  - `notifications/NotificationHelper.kt`: notificación resumen (id 1001, `RemoteViews` en `res/layout/notification_goals_*.xml` + `notification_goal_row.xml`) y notificación individual por objetivo (`goalNotificationId`). `GoalIntents` centraliza los `PendingIntent`.
  - `notifications/NotificationActionReceiver.kt`: acciones toggle, marcar hecho, posponer 10 min, refrescar y ocultar; actualiza notificación y widget.
  - `notifications/GoalReminderScheduler.kt` + `GoalReminderWorker.kt`: recordatorio único por objetivo (WorkManager, nombre `goal_reminder_<id>`).
  - `notifications/ReminderScheduler.kt` + `ReminderWorker.kt`: recordatorio diario global.
  - `widget/GoalsWidgetProvider.kt`: widget con `RemoteViews` (`res/layout/widget_*.xml`, config en `res/xml/goals_widget_info.xml`); usa checkboxes como `ImageView` con `ic_checkbox_*`.
  - `ui/MainScreen.kt`: pestañas inferiores (Objetivos/Notas/Proyectos IA/Recetas), filtros, búsqueda, orden (Manual/Prioridad/Fecha/Título), drag & drop manual con `detectDragGesturesAfterLongPress` y acciones TalkBack para mover, launchers de exportar/importar y navegación a estadísticas. Integra el diálogo de enfoque, la búsqueda global (`GlobalSearchDialog`) y los callbacks para crear nota/objetivo desde recetas. Al arrancar (o recrear la pantalla) ejecuta `LaunchedEffect` con `AppUpdater.checkForUpdate`; si hay versión nueva y su tag no está en `AppSettings.dismissedUpdateTag`, muestra `UpdateAvailableDialog` con descarga e instalación directa. *Ahora no* guarda el tag pospuesto para no repetir el aviso de esa misma versión; una versión posterior vuelve a avisar.
- `ui/components/ThemePickerDialog.kt`: selector de paletas (incluye `ComicPalette.CUSTOM`), editor de paleta personalizada claro/oscuro y selector HSV/hexadecimal.
- `ui/components/FocusDialog.kt`: diálogo de enfoque/Pomodoro con cuenta atrás, progreso y totales.
- `ui/components/GlobalSearchDialog.kt`: búsqueda global en objetivos, notas, proyectos IA y recetas con apertura directa.
- `ui/components/LinkifiedText.kt`: composable que detecta URLs (`http(s)://` y `www.`) en textos y las convierte en enlaces pulsables con `LinkAnnotation.Url`; úsalo para mostrar contenido de notas, recetas, proyectos IA y transcripciones. `MarkdownConverterDialog.kt`: diálogo reutilizable de texto a Markdown accesible desde Ajustes → Herramientas.
- `ui/MealPlannerScreen.kt`: menú semanal (lunes a domingo), lista de la compra agregada y acciones para copiarla, pasarla a nota/objetivo o marcar recetas como cocinadas.
- `ui/StatsScreen.kt`: resumen, últimos 7 días, categorías, rachas, resumen semanal/mensual, enfoque y logros/insignias.
  - `ui/NotesScreen.kt` + `ui/components/NoteEditorScreen.kt`: bloc de notas, búsqueda/filtros/orden, desbloqueo con contraseña y editor con checklist, colores, etiquetas, adjuntos y contraseña. `ui/NoteColors.kt` mapea `NoteColor` a `ComicColors`.
  - `ui/AiProjectsScreen.kt` + `ui/components/AiProjectEditorScreen.kt`: Proyectos IA, editor con pasos/ideas/archivos/prompt, selección de plantillas de estructura vinculadas, dictado del sistema, grabación de audio, edición de transcripciones y exportación Markdown (incluye las plantillas vinculadas).
  - `ui/AiTemplatesScreen.kt`: listado/editor de plantillas de estructura con botón de copiar al portapapeles; accesible desde el botón *Plantillas* de la barra superior de Proyectos IA.
  - `ui/RecipesScreen.kt` + `ui/components/RecipeDetailScreen.kt` + `ui/components/RecipeEditorScreen.kt`: recetario con búsqueda/filtros/orden/favoritas, diálogos de prompt IA y pegado/importación, detalle por pestañas (Resumen, Compra con checkboxes y copiar, Pasos, Consejos, Notas con sugerencias), contador de veces cocinada y editor manual completo.
  - `ui/components/AttachmentViews.kt`: `AttachmentRow` compartido (miniatura de imagen, reproducir audio, abrir con `FileProvider`, quitar). `openAttachment` lanza el visor del sistema.
  - `ui/StatsScreen.kt`: resumen, últimos 7 días, categorías, rachas, resumen semanal/mensual, enfoque y logros con semántica accesible.
  - `ui/components/`: `GoalCard`, `GoalEditorDialog`, `SubtasksDialog`, `SettingsDialog` (incluye la sección *Actualizaciones* con estados de comprobación, descarga, permiso e instalación), `UpdatePromptDialog` (aviso de actualización al abrir la app), `ThemePickerDialog` + `ThemeQuickButton` (botón 🎨 en la barra superior de Objetivos/Notas/Proyectos IA/Recetas con paletas, modo oscuro y vista previa en directo), `NoteEditorScreen`, `AiProjectEditorScreen`, `AttachmentViews`, `RecipeEditorScreen`, `RecipeDetailScreen`.
  - `ui/theme/Theme.kt`: `ComicPalette` (Clásico, Neón, Pastel, Retro, Océano), `ComicColors`, `LocalComicColors`, `comicColorsFor(palette, darkMode, highContrast)`, `ListAppTheme(darkMode, palette, highContrast)`.

## Convenciones y gotchas
- Responde siempre en **español**.
- Los colores se leen de `LocalComicColors.current` (`comic.ink`, `comic.paper`, `comic.yellow`, ...); no uses los antiguos top-level `Ink`/`Pop*` (ya no existen) ni hardcodees colores nuevos. Al añadir una `ComicPalette` nueva hay que añadir sus variantes clara/oscura en `comicColorsFor`; el selector `ThemePickerDialog` y los ajustes recorren `ComicPalette.entries` automáticamente. El botón de cambio de colores (`ThemeQuickButton`) debe estar en las barras superiores principales y recibe `onThemePicker` desde `MainScreen`. `ComicPalette.CUSTOM` usa `customTheme` (claro/oscuro) desde `AppSettings`. El modo compacto se expone con `LocalCompactMode` y se oculta contenido secundario en tarjetas y `StatsCard`.
- Solo está `material-icons-core`: no uses iconos de `material-icons-extended` sin añadir la dependencia.
- Enlaces en textos mostrados: usa `LinkifiedText` en lugar de `Text` para descripciones, pasos, recomendaciones, notas, transcripciones y vista previa Markdown. Si actualizas `TextToMarkdown`, replica el cambio en `scripts/text_to_markdown.py`.
- En layouts `RemoteViews` (notificación y widget) solo se pueden usar vistas soportadas; fija colores con `setInt(id, "setTextColor", color)` y usa `ImageView` para los checkboxes. Usa `setContentDescription(id, texto)` para accesibilidad (checkboxes y filas).
- Accesibilidad: los `IconButton` interactivos deben tener objetivo táctil de 48 dp y `contentDescription` descriptivo; los checkboxes llevan `contentDescription`/`stateDescription`; textos de error usan `liveRegion = LiveRegionMode.Polite`.
- `NoteJson`/`AiProjectJson`: usar `opt*` al decodificar para migrar datos; los adjuntos guardan `localPath` absoluto dentro de `filesDir/note_attachments`.
- En UI, `NoteViewModel`/`AiProjectViewModel` gestionan borrado y duplicado de archivos adjuntos; no borres archivos a mano salvo adjuntos nuevos descartados antes de guardar.
- Recetas: el formato que espera `RecipeImport` debe mantener los encabezados `## Lista de la compra`, `## Pasos`, `## Recomendaciones` y `## Sugerencias para la próxima vez`; si cambias el prompt de `RecipePrompt.TEXT`, actualiza el parser y viceversa. Las sugerencias se guardan por receta y se muestran con fecha; `markCooked` incrementa `cookCount` y actualiza `lastCookedAt`. Las fotos usan `NoteFileStore` (`NoteAttachment`); `RecipeViewModel` borra los archivos al quitar fotos/receta. El menú semanal se persiste aparte en `MealPlanRepository` y se incluye en backups; al borrar una receta se eliminan sus entradas del menú.
- Actualizaciones: cada release debe incrementar `versionCode` y `versionName`, firmarse con el mismo keystore y llevar adjunto un `.apk` (preferiblemente `app-release.apk`); el actualizador ignora borradores/pre-releases y solo instala si el tag es mayor que `versionName`. La descarga va a `filesDir/updates/` y el instalador del sistema siempre pide confirmación (Android no permite instalar en silencio sin permisos especiales de sistema).
- Widget: su configuración (categoría, etiqueta, solo pendientes, filas 1..10) vive en `AppSettings`; al guardar Ajustes se llama a `GoalsWidgetProvider.updateAll`. Las layouts `RemoteViews` deben usar vistas soportadas (filas dinámicas con `addView`).
- Los `PendingIntent` usan `FLAG_IMMUTABLE`; los requestCode de acciones por objetivo derivan de `goal.id.hashCode()`.
- Al tocar un objetivo recurrente, `completed` significa "hecho en el periodo actual"; no lo marques como completado permanente.
- No commitees `local.properties`, `build/`, `.gradle/` ni `amdgpu-install_*.deb` (ya están en `.gitignore`).
- Flujo pedido por el dueño: entregar cambios vía **pull request** contra `main` en GitHub (no push directo a `main`).
