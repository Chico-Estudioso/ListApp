# ListApp 🎯

Aplicación Android para crear listas de objetivos y marcarlos como completados desde
una **notificación desplegable con checkboxes**, sin tener que abrir la app.

Estética informal tipo cómic: papel crema, tinta oscura y colores pop.

## Funcionalidades

- Crear, editar y borrar objetivos.
- Categorías (Personal, Trabajo, Estudios, Salud, Hogar, General o una propia).
- Prioridades (Alta, Media, Baja) y fecha límite opcional.
- Filtros por estado (Todas / Pendientes / Hechas) y por categoría.
- Progreso global con barra de completados.
- Notificación desplegable (`RemoteViews`) que lista los objetivos con un checkbox:
  tocar una fila marca/desmarca el objetivo y actualiza la notificación.
- Recordatorio diario configurable (WorkManager) con hora a elegir.
- Persistencia local en `SharedPreferences` + JSON (sin base de datos externa).

## Stack

- Kotlin + Jetpack Compose (Material 3)
- `minSdk 26` (Android 8.0), `targetSdk 35`
- WorkManager para el recordatorio diario
- AGP 8.7.3 · Kotlin 2.0.21 · Gradle 8.9 · JDK 17

## Compilar

Requisitos: JDK 17 y Android SDK con `platforms;android-35` y `build-tools;35.0.0`.

```bash
./gradlew assembleDebug
```

El APK queda en `app/build/outputs/apk/debug/app-debug.apk`.

Para instalar en un dispositivo/emulador conectado:

```bash
./gradlew installDebug
```

## Estructura

- `app/src/main/java/com/chicoestudioso/listapp/`
  - `MainActivity.kt`: entrada Compose y permiso `POST_NOTIFICATIONS`.
  - `data/`: modelo `Goal`, `GoalRepository` (JSON en SharedPreferences),
    `GoalViewModel`, `AppSettings`.
  - `notifications/`: `NotificationHelper` (notificación con checkboxes),
    `NotificationActionReceiver` (toggle desde la notificación),
    `ReminderWorker` y `ReminderScheduler` (recordatorio diario).
  - `ui/`: `MainScreen`, `components/` (tarjeta, editor, ajustes) y `theme/`.
- `app/src/main/res/layout/notification_*.xml`: layouts `RemoteViews` de la notificación.

## Notas

- En Android 13+ se pide el permiso de notificaciones al abrir la app.
- La notificación solo se mantiene sincronizada si está visible; el botón de la
  campana en la barra superior (o Ajustes) la muestra/oculta manualmente.
