# Balance

## 2026-12-18
- Versión actual: `versionCode 12`, `versionName 0.12.0` (sin cambios de versión en esta iteración).
- Categorías de la app: Objetivos, Notas, Proyectos IA, Recetas y Guías.
- Pestaña Guías: 4 guías semilla en Markdown (ConexionIA/WSL, compilar mods en Windows, Discord/Vencord y despliegue web con Firebase), con vista renderizada, edición Markdown, creación e importación `.md`.
- Categoría **ListApp** creada en el foro del portfolio web.
- Cuenta web y foro ListApp integrados en la app (Firebase Auth/Firestore REST): login con la cuenta del portfolio, estado de aprobación, hilos publicados en Markdown, respuestas y creación de hilos pendientes de revisión. Acceso desde *Ajustes → Cuenta web y foro ListApp*.
- Backup unificado: versión de formato 7 (incluye `mealPlan` y `guides`).
- Verificación: `assembleDebug` correcto; `lintDebug` con 0 errores; contrato REST validado contra emuladores (pendiente prueba real con cuenta aprobada).
