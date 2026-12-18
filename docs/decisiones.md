# Decisiones

- **2026-12-18 – Categoría Guías en Markdown.** El contenido de las guías se guarda en Markdown y la vista normal siempre lo renderiza con `MarkdownText`; el botón editar abre el editor de texto Markdown con vista previa. La categoría es ampliable (crear, editar, importar `.md` y borrar).
- **2026-12-18 – Renderizador Markdown propio.** Se implementa `MarkdownText` en Compose sin añadir dependencias externas (solo está `material-icons-core`), con encabezados, énfasis, código, listas/checkboxes, citas, reglas, tablas y enlaces pulsables.
- **2026-12-18 – Guías semilla desde assets.** `GuideRepository` siembra las guías de `app/src/main/assets/guias/*.md` con front matter opcional (`topic`, `title`, `summary`, `tags`, `order`, `sourceUrl`) si no hay preferencias guardadas; los `.md` externos se importan con el mismo parser.
- **2026-12-18 – Dictado integrado en la app.** Los micrófonos usan `SpeechRecognizer` mediante el componente reutilizable `DictationButton`, colocado como icono interior del campo de texto. Se descarta lanzar `RecognizerIntent` desde el editor de proyectos IA.
- **2026-12-18 – Mejora del reconocimiento.** Se usan resultados parciales, pistas de sesgo (`EXTRA_BIASING_STRINGS` en API 33+), detección/cambio de idioma español-inglés (API 34+), vocabulario personalizado en Ajustes y corrección de alias frecuentes como «one pis» → «One Piece».
- **2026-12-18 – Backup v7.** El backup unificado incluye `mealPlan` y `guides` de forma opcional; los backups antiguos sin esos campos conservan los datos actuales al importar.
- **2026-12-18 – Categoría ListApp en el portfolio.** En el foro del portfolio se crea `categories/listapp` (tipo `foro`, palo ♦, visible para miembros aprobados, hilos de miembros con revisión previa y comentarios de miembros).
- **2026-12-18 – Sin release todavía.** La versión sigue en `versionCode 12` / `versionName 0.12.0` a la espera de completar las categorías de Guías obligatorias y la vinculación con la web.
