# Decisiones

- **2026-12-18 · Categoría Guías sin contenido inventado.** Se crea la pestaña, modelo, almacenamiento y pantalla de Guías, pero se deja vacía hasta que el dueño indique las temáticas y el contenido. `Guide.sourceUrl` queda preparado para la futura integración con su web.
- **2026-12-18 · Dictado integrado en la app.** Los micrófonos usan `SpeechRecognizer` mediante el componente reutilizable `DictationButton`, colocado como icono interior del campo de texto. Se descarta lanzar `RecognizerIntent` desde el editor de proyectos IA.
- **2026-12-18 · Mejora del reconocimiento.** Se usan resultados parciales, pistas de sesgo (`EXTRA_BIASING_STRINGS` en API 33+), detección/cambio de idioma español-inglés (API 34+), vocabulario personalizado en Ajustes y corrección de alias frecuentes como «one pis» → «One Piece».
- **2026-12-18 · Backup v6.** El backup unificado incluye `guides` de forma opcional; los backups antiguos sin ese campo conservan las guías actuales al importar.
- **2026-12-18 · Sin release todavía.** La versión sigue en `versionCode 9` / `versionName 0.9.0` a la espera de completar las categorías de Guías.
