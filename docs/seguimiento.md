# Seguimiento

## 2026-12-18

### Hecho
- Instalado GitHub CLI (`gh` 2.108.0) en el entorno local; queda pendiente `gh auth login`.
- Creada la categoría **Guías** en la app:
  - Nueva pestaña inferior *Guías* en `MainScreen`.
  - Modelo `Guide`, `GuideJson`, `GuideRepository` y `GuideViewModel`.
  - Pantalla `GuidesScreen` con búsqueda, filtro por tema, listado agrupado y detalle.
  - `Guide.sourceUrl` preparado para la futura conexión con la web del usuario.
  - Incluida en el backup unificado (`BackupJson` v6) con compatibilidad hacia atrás.
  - De momento sin guías ni temáticas inventadas: se añadirán cuando el dueño las indique.
- Renovado el dictado por voz:
  - Nuevo componente reutilizable `DictationButton`, colocado dentro de cada campo de texto editable (objetivos, subtareas, notas, proyectos IA, plantillas, recetas y sugerencias).
  - `SpeechRecognizer` propio con resultados parciales en directo, inserción del texto al terminar y corrección de variantes.
  - Vocabulario de sesgo con nombres propios y extranjerismos (incluye *One Piece*), alias como «one pis» → «One Piece» y vocabulario personalizado en *Ajustes → Dictado por voz*.
  - Idioma de dictado configurable (Automático/Español/Inglés) y detección/cambio automático español-inglés en Android 14+.
  - Permiso `RECORD_AUDIO` solicitado al pulsar el micrófono y `<queries>` de `RecognitionService` en el manifest.
- Verificado con `assembleDebug` y `lintDebug`: build correcto y 0 errores de lint.

### Pendiente
- Definir las temáticas y el contenido de la categoría **Guías**.
- Conectar la app con el sitio web del usuario (la categoría queda preparada con `sourceUrl` y almacenamiento propio).
- Autenticar `gh` para crear PR/releases desde el entorno.
- No se ha incrementado versión ni publicado release: se hará cuando estén las categorías de guías que faltan.
