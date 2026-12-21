# Seguimiento

## 2026-12-21

### Hecho
- Renovada la estética cómic de la app para corregir la letra borrosa y los colores Material3 que se filtraban en diálogos, menús y campos:
  - Tipografías propias empaquetadas en `res/font/`: **Bangers** para titulares (`display*`, `headline*`, `titleLarge`) y **Nunito** variable con pesos para cuerpo y controles (`titleMedium` en adelante); licencias OFL en `docs/licenses/`. Se elimina `FontFamily.Cursive`.
  - `Theme.kt`: esquema Material3 completo derivado de `ComicColors` (`primary/secondary/tertiary` y contenedores, `surfaceContainer*`, `inverseSurface`, `error*`, `outline*`, `scrim`, `surfaceTint` transparente); helper `ComicColors.onColor(color)` para texto/iconos legibles sobre colores de la paleta (barras, chips, FAB, checkboxes).
  - Fondo de papel con trama de puntos halftone (`Modifier.comicPaper`) en la raíz del tema; las 13 pantallas con `Scaffold` usan `containerColor = Color.Transparent` para dejar verlo.
  - Sombras duras de cómic (`Modifier.comicShadow`) y bordes más gruesos en las tarjetas principales (objetivos, notas, proyectos, plantillas, guías, recetas, estadísticas, menú semanal, foro y tarjeta de progreso), con elevación Material a 0; líneas de tinta en las barras superior e inferior.
  - `MainActivity`: iconos de barras del sistema ajustados con `WindowCompat` (barra de estado con iconos oscuros sobre la barra amarilla; navegación según `darkMode`).
  - Verificado en emulador con capturas en modo claro y oscuro (paletas Clásico y Neón), selector de tema, editor de objetivo, tarjeta y ajustes.
- **Release 0.15.0**: `versionCode 15`, `versionName 0.15.0`, APK release firmado con el keystore de siempre y release estable con `app-release.apk` adjunto.

### Pendiente
- Probar el login y el foro reales en producción con una cuenta de miembro aprobada (y aprobar hilos `pending` desde `/secreto/ajustes`).
- Comprobar en dos dispositivos (navegador + app) que subir desde la app y descargar en la web (y al revés) deja los datos iguales; los adjuntos no viajan en la copia.
- Comprobar desde la app instalada que el aviso de actualización detecta la 0.15.0.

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
- Fusionados los PR #12 (ListApp) y #23 (Portfolio-MauroSH); el portfolio tiene el README de presentación para pinear y el deploy automático a Hosting.
- Añadida la guía semilla `05-brief-juego-navegador-plantilla.md`: mega-plantilla de brief para generar un juego de navegador con IA, marcada explícitamente como plantilla que el usuario debe modificar SI O SI antes de usarla.
- `GuideRepository` versiona las semillas (`SEED_VERSION = 5`) para añadir la guía nueva una sola vez en instalaciones existentes sin duplicar ni resucitar guías borradas.
- **Release 0.13.0**: `versionCode 13`, `versionName 0.13.0`, APK release firmado con el keystore de siempre y tag `v0.13.0` publicado como release estable con `app-release.apk` adjunto.
- Corregido el falso «pendiente de aprobación» al iniciar sesión con una cuenta admin: `PortfolioApi.fetchMember` lee el claim `role` del ID token y, si es `admin`, la cuenta se trata como activa aunque `members/{uid}` no exista o esté pendiente; `ForumScreen` muestra «Administrador».
- Nuevo apartado **ListApp web** en `/secreto/listapp` del portfolio (Objetivos, Notas, Recetas, Menú semanal, Proyectos IA y plantillas, Guías y copia/sincronización) con la misma estética del rincón secreto, accesible desde la navegación y ligado a la cuenta del portfolio.
- Sincronización Android ↔ web de ListApp:
  - Colección Firestore `listapp/{uid}` con `payload` (backup JSON unificado v7), `updatedAt` y `updatedBy`; reglas restrictivas por dueño y lectura para admin.
  - `PortfolioApi` añade `downloadListAppBackup` y `uploadListAppBackup` (límite 800 KB en UTF-8); `PortfolioViewModel` gestiona subida/descarga con estado, error y última sincronización (`AppSettings.listAppLastSyncAt`).
  - *Ajustes → Cuenta web y foro ListApp → Sincronización con ListApp web*: botones **Subir a la web** y **Descargar de la web**. Descargar reemplaza los datos locales (objetivos, notas, proyectos, plantillas, recetas, menú y guías); los adjuntos siguen siendo solo locales.
  - Corregido `BackupManager.createBackup` para incluir también las guías en la copia automática diaria.
- **Release 0.14.0**: `versionCode 14`, `versionName 0.14.0`, APK release firmado y release estable con `app-release.apk` adjunto.

### Pendiente
- Probar el login y el foro reales en producción con una cuenta de miembro aprobada (y aprobar hilos `pending` desde `/secreto/ajustes`).
- Comprobar en dos dispositivos (navegador + app) que subir desde la app y descargar en la web (y al revés) deja los datos iguales; los adjuntos no viajan en la copia.
- Comprobar desde la app instalada que el aviso de actualización detecta la 0.14.0.
