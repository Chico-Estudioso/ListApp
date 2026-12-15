# AGENTS.md

## Contexto
- `ListApp`: app **Android** (Kotlin + Jetpack Compose, Material 3) de listas de objetivos con notificación desplegable con checkboxes y recordatorio diario. Estética informal/cómic definida en `ui/theme/Theme.kt`.
- Remoto GitHub: `Chico-Estudioso/ListApp`, rama por defecto `main`.
- `minSdk 26`, `targetSdk 35`, AGP 8.7.3, Kotlin 2.0.21, Gradle 8.9 (wrapper), JDK 17.

## Comandos
- Compilar APK debug: `./gradlew assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk`.
- Instalar en dispositivo/emulador: `./gradlew installDebug`.
- Requiere JDK 17 y Android SDK (`platforms;android-35`, `build-tools;35.0.0`). `local.properties` es local y no se commitea.
- No hay tests automatizados todavía.

## Arquitectura
- `app/src/main/java/com/chicoestudioso/listapp/`
  - `MainActivity.kt`: entrada Compose; pide `POST_NOTIFICATIONS` en API 33+ y usa `enableEdgeToEdge`.
  - `data/GoalRepository.kt`: persistencia en `SharedPreferences` + `org.json` (no Room/KSP). Si añades campos a `Goal`, actualiza `loadGoals` y `saveGoals`.
  - `data/GoalViewModel.kt`: `StateFlow`; tras cualquier mutación el UI llama `NotificationHelper.syncIfActive(context)`.
  - `notifications/NotificationHelper.kt`: notificación única (id 1001) con `RemoteViews` (`res/layout/notification_goals_*.xml`, `notification_goal_row.xml`). Cada checkbox lanza un broadcast a `NotificationActionReceiver` con requestCode `goal.id.hashCode()`. La notificación se reconstruye entera al cambiar objetivos.
  - `notifications/ReminderScheduler.kt` + `ReminderWorker.kt`: recordatorio diario con WorkManager; `AppSettings` guarda estado/hora.
  - `ui/`: `MainScreen.kt` + `components/` (`GoalCard`, `GoalEditorDialog`, `SettingsDialog`) + `theme/Theme.kt`.
- La notificación solo se refresca si está activa (`KEY_ACTIVE` en prefs `listapp_notifications`); no se publica sola en cada arranque.

## Convenciones y gotchas
- Responde siempre en **español**.
- Usa los tokens de `ui/theme/Theme.kt` (`Ink`, `Paper`, `Pop*`, `DangerRed`); no hardcodees colores nuevos.
- Solo está la librería `material-icons-core`: no uses iconos de `material-icons-extended` sin añadir la dependencia.
- En layouts `RemoteViews` solo se pueden usar vistas soportadas; fija colores con `setInt(..., "setTextColor", ...)`.
- No commitees `local.properties`, `build/`, `.gradle/` ni `amdgpu-install_*.deb` (ya están en `.gitignore`).
- Flujo pedido por el dueño: entregar cambios vía **pull request** contra `main` en GitHub (no push directo a `main`).
