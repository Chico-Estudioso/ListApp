# Seguimiento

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

### Pendiente
- Completar y revisar el PR #12 contra `main` (sin crear release todavía).
- Probar el flujo real contra producción con una cuenta de miembro aprobada (y aprobar hilos `pending` desde `/secreto/ajustes`).
- No se ha incrementado versión ni publicado release: la versión sigue en `versionCode 12` / `versionName 0.12.0`.
