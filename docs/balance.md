# Balance

## 2026-12-18
- Versión actual: `versionCode 13`, `versionName 0.13.0` (release estable publicada con tag `v0.13.0` y APK firmado).
- Categorías de la app: Objetivos, Notas, Proyectos IA, Recetas y Guías.
- Pestaña Guías: 5 guías semilla en Markdown (ConexionIA/WSL, compilar mods en Windows, Discord/Vencord, despliegue web con Firebase y mega-plantilla de brief para juegos de navegador), con vista renderizada, edición Markdown, creación e importación `.md`.
- Categoría **ListApp** creada en el foro del portfolio web.
- Cuenta web y foro ListApp integrados en la app (Firebase Auth/Firestore REST): login con la cuenta del portfolio, estado de aprobación, hilos publicados en Markdown, respuestas y creación de hilos pendientes de revisión. Acceso desde *Ajustes → Cuenta web y foro ListApp*.
- Backup unificado: versión de formato 7 (incluye `mealPlan` y `guides`).
- Verificación: `assembleDebug` correcto; `lintDebug` con 0 errores; contrato REST validado contra emuladores (pendiente prueba real con cuenta aprobada).
