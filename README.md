# ListApp 🎯

Aplicación Android para crear listas de objetivos y marcarlos como completados desde
una **notificación desplegable con checkboxes**, un **widget de inicio** o la propia app.

Estética informal tipo cómic: papel crema, tinta oscura y colores pop, con modo oscuro
y 4 paletas seleccionables.

## Funcionalidades

- Crear, editar y borrar objetivos con categorías, prioridades y fecha límite.
- **Subtareas** (checklist) con progreso visible en cada tarjeta.
- **Objetivos recurrentes** (diarios/semanales) con racha actual y mejor racha.
- **Estadísticas**: resumen, últimos 7 días, progreso por categoría y rachas de hábitos.
- **Widget de pantalla de inicio** con los objetivos y checkboxes.
- **Notificación desplegable** (`RemoteViews`) con checkboxes por objetivo.
- **Recordatorios individuales por objetivo** con acciones **Hecho** y **Posponer 10 min**.
- **Recordatorio diario** configurable con hora a elegir (WorkManager).
- **Búsqueda** por título, categoría, etiqueta o subtarea.
- **Etiquetas** por objetivo.
- **Orden manual arrastrando** (además de prioridad, fecha y título).
- **Modo oscuro** y paletas cómic: Clásico, Neón, Pastel y Retro.
- **Copia de seguridad**: exportar/importar todos los objetivos en JSON.
- Persistencia local en `SharedPreferences` + JSON (sin base de datos externa).

## Stack

- Kotlin + Jetpack Compose (Material 3)
- `minSdk 26` (Android 8.0), `targetSdk 35`
- WorkManager para recordatorios diarios e individuales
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

Verificación estática:

```bash
./gradlew lintDebug
```

## Estructura

- `app/src/main/java/com/chicoestudioso/listapp/`
  - `MainActivity.kt`: entrada Compose, permiso `POST_NOTIFICATIONS`, estado de tema.
  - `data/`: modelo `Goal`/`SubTask`/`Recurrence`, `GoalJson` (serialización y backup),
    `GoalRepository` (JSON en SharedPreferences + normalización de recurrentes),
    `GoalViewModel`, `AppSettings`.
  - `notifications/`: `NotificationHelper` (resumen con checkboxes + notificación
    individual), `GoalIntents`, `NotificationActionReceiver` (toggle, hecho, posponer),
    `GoalReminderScheduler`/`GoalReminderWorker` y `ReminderScheduler`/`ReminderWorker`
    (recordatorio diario).
  - `widget/GoalsWidgetProvider.kt`: widget de inicio.
  - `ui/`: `MainScreen`, `StatsScreen`, `components/` (tarjeta, editor, subtareas,
    ajustes) y `theme/` (paletas y modo oscuro).
- `app/src/main/res/layout/notification_*.xml` y `widget_*.xml`: layouts `RemoteViews`.
- `app/src/main/res/xml/goals_widget_info.xml`: configuración del widget.

## Notas

- En Android 13+ se pide el permiso de notificaciones al abrir la app.
- La notificación resumen solo se mantiene sincronizada si está visible; el botón de
  la campana en la barra superior (o Ajustes) la muestra/oculta manualmente.
- Importar una copia **reemplaza** los objetivos actuales.
- Para añadir el widget: mantén pulsado el escritorio → Widgets → ListApp.
