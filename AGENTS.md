# AGENTS.md

## Contexto
- `ListApp`: app **Android** (Kotlin + Jetpack Compose, Material 3) de listas de objetivos con subtareas, hábitos recurrentes con rachas, estadísticas, widget, notificaciones desplegables con checkboxes, recordatorios individuales con snooze, búsqueda, etiquetas, orden manual arrastrando, modo oscuro/paletas y backup JSON.
- Remoto GitHub: `Chico-Estudioso/ListApp`, rama por defecto `main`.
- `minSdk 26`, `targetSdk 35`, AGP 8.7.3, Kotlin 2.0.21, Gradle 8.9 (wrapper), JDK 17.

## Comandos
- Compilar APK debug: `./gradlew assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk`.
- Instalar en dispositivo/emulador: `./gradlew installDebug`.
- Lint: `./gradlew lintDebug` (0 errores; warnings de versiones/iconos).
- Requiere JDK 17 y Android SDK (`platforms;android-35`, `build-tools;35.0.0`). `local.properties` es local y no se commitea.
- No hay tests automatizados todavía; verifica al menos con `assembleDebug` y `lintDebug`.

## Arquitectura
- `app/src/main/java/com/chicoestudioso/listapp/`
  - `MainActivity.kt`: entrada Compose; pide `POST_NOTIFICATIONS` (API 33+), mantiene estado de tema (`darkMode`/`palette`) y refresca el ViewModel en `onResume` (por cambios desde notificación/widget).
  - `data/Goal.kt`: modelo `Goal` + `SubTask` + `Recurrence` y helpers `periodStart`/`periodEnd`.
  - `data/GoalJson.kt`: serialización JSON (persistencia y backup). Al añadir campos a `Goal` actualiza `encode`/`decode` con `opt*` para migrar datos viejos.
  - `data/GoalRepository.kt`: SharedPreferences + `GoalJson` (no Room/KSP). `toggleGoal` gestiona rachas y recurrentes; `normalizeRecurring` resetea objetivos recurrentes al cambiar de día/semana. Los recurrentes se basan en `lastCompletedAt`, `streak`, `bestStreak` y `completionLog`.
  - `data/GoalViewModel.kt`: `StateFlow`; tras persistir llama a `NotificationHelper.syncIfActive` y `GoalsWidgetProvider.updateAll`, y programa/cancela recordatorios individuales. El UI no debe duplicar esas llamadas.
  - `notifications/NotificationHelper.kt`: notificación resumen (id 1001, `RemoteViews` en `res/layout/notification_goals_*.xml` + `notification_goal_row.xml`) y notificación individual por objetivo (`goalNotificationId`). `GoalIntents` centraliza los `PendingIntent`.
  - `notifications/NotificationActionReceiver.kt`: acciones toggle, marcar hecho, posponer 10 min, refrescar y ocultar; actualiza notificación y widget.
  - `notifications/GoalReminderScheduler.kt` + `GoalReminderWorker.kt`: recordatorio único por objetivo (WorkManager, nombre `goal_reminder_<id>`).
  - `notifications/ReminderScheduler.kt` + `ReminderWorker.kt`: recordatorio diario global.
  - `widget/GoalsWidgetProvider.kt`: widget con `RemoteViews` (`res/layout/widget_*.xml`, config en `res/xml/goals_widget_info.xml`); usa checkboxes como `ImageView` con `ic_checkbox_*`.
  - `ui/MainScreen.kt`: filtros, búsqueda, orden (Manual/Prioridad/Fecha/Título), drag & drop manual con `detectDragGesturesAfterLongPress`, launchers de exportar/importar y navegación a estadísticas.
  - `ui/StatsScreen.kt`: resumen, últimos 7 días, categorías y rachas.
  - `ui/components/`: `GoalCard`, `GoalEditorDialog`, `SubtasksDialog`, `SettingsDialog`.
  - `ui/theme/Theme.kt`: `ComicPalette`, `ComicColors`, `LocalComicColors`, `ListAppTheme(darkMode, palette)`.

## Convenciones y gotchas
- Responde siempre en **español**.
- Los colores se leen de `LocalComicColors.current` (`comic.ink`, `comic.paper`, `comic.yellow`, ...); no uses los antiguos top-level `Ink`/`Pop*` (ya no existen) ni hardcodees colores nuevos.
- Solo está `material-icons-core`: no uses iconos de `material-icons-extended` sin añadir la dependencia.
- En layouts `RemoteViews` (notificación y widget) solo se pueden usar vistas soportadas; fija colores con `setInt(id, "setTextColor", color)` y usa `ImageView` para los checkboxes.
- Los `PendingIntent` usan `FLAG_IMMUTABLE`; los requestCode de acciones por objetivo derivan de `goal.id.hashCode()`.
- Al tocar un objetivo recurrente, `completed` significa "hecho en el periodo actual"; no lo marques como completado permanente.
- No commitees `local.properties`, `build/`, `.gradle/` ni `amdgpu-install_*.deb` (ya están en `.gitignore`).
- Flujo pedido por el dueño: entregar cambios vía **pull request** contra `main` en GitHub (no push directo a `main`).
