# ListApp 🎯

Aplicación Android para crear listas de objetivos y marcarlos como completados desde
una **notificación desplegable con checkboxes**, un **widget de inicio** o la propia app.

Estética informal tipo cómic: papel con trama de puntos, tinta oscura, colores pop,
tipografías propias (**Bangers** para titulares y **Nunito** para lectura) y sombras duras,
con modo oscuro y 5 paletas seleccionables más una personalizada.

## Funcionalidades

- Crear, editar y borrar objetivos con categorías, prioridades y fecha límite.
- **Subtareas** (checklist) con progreso visible en cada tarjeta.
- **Objetivos recurrentes** (diarios/semanales) con racha actual y mejor racha.
- **Estadísticas**: resumen, últimos 7 días, progreso por categoría, rachas de hábitos, resumen semanal/mensual, contador de sesiones de enfoque y **logros/insignias** desbloqueables.
- **Widget de pantalla de inicio** con los objetivos y checkboxes, con filtros configurables
  por categoría, etiqueta, solo pendientes y número de filas visibles (Ajustes → Widget).
- **Notificación desplegable** (`RemoteViews`) con checkboxes por objetivo.
- **Recordatorios individuales por objetivo** con acciones **Hecho** y **Posponer 10 min**.
- **Recordatorio diario** configurable con hora a elegir (WorkManager).
- **Monitor de uso de Claude Code**: en *Ajustes → Uso de Claude Code* se pegan o importan
  las credenciales OAuth de Claude Code (`~/.claude/.credentials.json`) y la app consulta el
  consumo real y compartido de la cuenta (límite de 5 horas, semanal y por modelo). Muestra
  cuánto porcentaje queda, avisa al alcanzar el 80 %, 95 % y 100 %, programa una alarma
  exacta para avisar cuando vuelves a tener uso y permite una notificación fija con el uso
  actual. Las credenciales se guardan cifradas con Android Keystore y no se incluyen en los
  backups ni en la sincronización web.
- **Repos** (pestaña *Repos*): añade repositorios de GitHub pegando o dictando su enlace
  (`https://github.com/usuario/repo`, `usuario/repo` o URL SSH). La app consulta la actividad
  del repositorio cada pocas horas (y al abrir la pestaña o pulsar actualizar) y muestra
  **releases, etiquetas, pull requests, issues, commits y forks** traducidos y resumidos al
  español, ignorando estrellas, ramas, sincronizaciones y comentarios. Los textos se traducen
  y resumen con **IA opcional** (Gemini, Anthropic u OpenAI-compatible, con límite diario) o,
  sin clave o si la IA falla, con **traducción local ML Kit** y resumen extractivo gratis.
  Los eventos nuevos se marcan sin leer (contador en la pestaña), se agrupan en una
  **notificación** que abre la pestaña Repos y se pueden marcar como leídos. Admite un **token
  de GitHub opcional** (cifrado) para repos privados y más margen de peticiones; los
  repositorios, novedades y claves se guardan solo en el móvil y quedan fuera de backups y
  sincronización web.
- **Búsqueda** por título, categoría, etiqueta o subtarea.
- **Etiquetas** por objetivo.
- **Orden manual arrastrando** (además de prioridad, fecha y título).
- **Modo oscuro** y paletas cómic: Clásico, Neón, Pastel, Retro, Océano y **Personalizada**.
  El botón **🎨** de la barra superior de cada pestaña principal abre un selector visual con
  muestras de color, cambio de modo oscuro y vista previa en directo; en *Ajustes* los cambios de
  paleta, modo oscuro y accesibilidad se aplican al instante. La paleta personalizada
  permite editar cada color (claro y oscuro) con selector HSV o código hexadecimal.
- **Tipografía y estética cómic**: titulares con **Bangers** y textos con **Nunito** (fuentes
  propias empaquetadas con licencia OFL), fondo de papel con trama halftone, tarjetas con
  borde de tinta y sombra dura, y contraste adaptado a cada paleta y al modo oscuro. Diálogos,
  botones, botón flotante y barras superiores comparten borde de tinta, sombra dura y línea
  inferior de cómic.
- **Modo enfoque / Pomodoro**: desde el menú de Objetivos se elige un objetivo y una duración
  (15/25/45/60 min); el temporizador sigue en segundo plano, avisa con notificación al terminar
  y registra las sesiones y minutos en estadísticas.
- **Búsqueda global**: icono de lupa en las barras superiores para buscar a la vez en objetivos,
  notas, proyectos IA, recetas y guías, con apertura directa del resultado.
- **Enlaces pulsables**: cualquier URL (`https://...` o `www....`) escrita en notas, recetas o
  proyectos IA se muestra subrayada y se abre directamente en el navegador al tocarla.
- **Acciones rápidas** (botón ⚡ en las barras superiores de Objetivos, Notas, Proyectos IA,
  Recetas y Guías): escribe o dicta una orden en español, revisa la vista previa y ejecútala.
  Reconoce **alarma** («alarma a las 7:30»), **temporizador** («temporizador de 10 minutos»),
  **eventos de calendario** («reunión mañana de 10 a 11:30») que se guardan **directamente en
  Google Calendar** con el calendario/cuenta elegido (o abren el formulario prellenado si falta
  permiso), **recordatorios/objetivos** («recordar mañana a las 9 llamar al médico»), **notas**
  («nota: ideas»), **abrir enlaces, mapas o apps** («abrir WhatsApp», «cómo llego a…») y
  **llamadas** («llamar al 600123123»). También recibe **texto o capturas compartidas** desde
  otras apps (`Compartir`): las imágenes se leen con **OCR local offline** (ML Kit) y el texto
  reconocido se lleva directo a la acción rápida, pudiendo guardar la nota con la imagen adjunta.
- **Convertidor de texto a Markdown**: desde *Ajustes → Herramientas* (o el botón `MD` del editor
  de notas) se convierte texto plano en Markdown ordenado con títulos, listas, etiquetas
  `**Clave:** valor` y enlaces. Incluye el script `scripts/text_to_markdown.py` para usar la misma
  conversión desde la terminal:
  ```bash
  python3 scripts/text_to_markdown.py texto.txt -o salida.md
  cat texto.txt | python3 scripts/text_to_markdown.py
  ```
- **Modo compacto / minimalista**: opción en Ajustes que oculta el resumen de progreso y
  descripciones secundarias para ver más elementos de un vistazo.
- **Accesibilidad**: descripciones para TalkBack en notificaciones, widget y controles; acciones
  personalizadas para mover objetivos arriba/abajo sin arrastrar; botones de 48 dp; opciones
  **Texto grande** y **Alto contraste** en Ajustes.
- **Bloc de notas completo** (pestaña *Notas*): notas de texto y checklists, colores legibles en
  claro y oscuro con todas las paletas, fijar,
  etiquetas, búsqueda, filtros, ordenación, duplicar, adjuntar varios archivos con miniatura de
  imágenes, reproducir audio y abrir adjuntos con apps del sistema, y **notas protegidas con
  contraseña** (hash salado PBKDF2; se pide al abrirlas).
- **Proyectos IA** (pestaña *Proyectos IA*): descripción, estado, etiquetas, **pasos** con
  progreso, **ideas y mejoras**, **archivos adjuntos**, instrucciones/prompt para IA,
  **dictado de voz a texto** con el reconocimiento del sistema, **grabación de notas de voz**
  reproducibles (con texto editable) y **vista previa/exportación a Markdown** listo para pegar
  en un asistente de código.
- **Plantillas de estructura IA** (botón *Plantillas* en la pestaña *Proyectos IA*): prompts y
  métodos reutilizables (incluye una plantilla maestra precargada con changelog, roadmap,
  reglas de PR a nombre del autor, sin pies ni firmas de IA, estructura de documentación, etc.)
  que se pueden copiar, editar, duplicar o borrar. Se pueden **vincular a cada proyecto IA** y,
  al exportar su Markdown, las plantillas vinculadas se añaden automáticamente al documento.
- **Recetas** (pestaña *Recetas*): recetario propio con búsqueda, filtros y orden, favoritas,
  ficha estructurada **por páginas** (Resumen, Compra, Pasos, Consejos y Notas), **lista de la
  compra** con casillas y opción de copiarla, pasos numerados, recomendaciones, contador de
  veces cocinada y **sugerencias para la próxima vez** con fecha. Incluye un **prompt copiable**
  para pedir a una IA que devuelva la receta en el formato de la app y un botón **Pegar receta
  IA** que interpreta ese texto (Markdown del prompt o JSON equivalente), lo estructura y abre
  el editor para revisarlo y guardarlo. También permite crear/editar recetas a mano.
- **Guías** (pestaña *Guías*): biblioteca de guías en **Markdown** organizadas por temas, con
  búsqueda, filtro por tema, vista de detalle que **renderiza el Markdown** y botón para editar
  el texto fuente Markdown y guardar cambios. Incluye guías precargadas y se pueden añadir más
  guías Markdown. El modelo incluye `sourceUrl` para enlazar o sincronizar guías con el sitio
  web del usuario.
- **Cuenta web y foro ListApp** (*Ajustes → Cuenta web y foro ListApp*): inicio de sesión con
  la misma cuenta del blog secreto del portfolio (`portfolio-maurosh.web.app`), estado de
  aprobación de la cuenta, listado de hilos publicados de la categoría **ListApp**, lectura
  renderizada en Markdown de cada hilo, respuestas y creación de hilos nuevos (quedan
  pendientes de revisión en la web). Usa Firebase Auth y Firestore por REST con la API key
  pública del proyecto; la sesión se guarda en las preferencias de la app y se borra al cerrar
  sesión. Los detalles de la integración están en `docs/LISTAPP.md` del repositorio del
  portfolio.
- **Dictado por voz mejorado** en todos los campos de texto editables (objetivos, subtareas,
  notas, proyectos IA, plantillas, recetas y sugerencias): el micrófono está dentro del propio
  campo, transcribe en directo mientras hablas e inserta el texto al terminar. Usa el
  reconocedor del sistema con pistas de vocabulario (nombres propios y extranjerismos como
  *One Piece*), detección/cambio automático español-inglés en Android 14+ y un vocabulario
  personalizado configurable en *Ajustes → Dictado por voz*; corrige variantes frecuentes
  como «one pis» → «One Piece».
- **Recetas: fotos y compra**: imagen de portada, fotos por paso con miniaturas, conversión de la
  lista de la compra en **nota checklist** u **objetivo con subtareas**, tanto desde el detalle
  como desde el menú semanal.
- **Menú semanal**: planificador de lunes a domingo (icono 📅 en Recetas) que asigna recetas a
  cada día, genera la lista de la compra semanal y permite copiarla, pasarla a nota u objetivo y
  marcar recetas como cocinadas.
- **ListApp web y sincronización**: la cuenta del portfolio (la misma del foro) permite entrar
  en el apartado **ListApp** de `/secreto/listapp` en la web, con objetivos, notas, recetas,
  menú semanal, proyectos y plantillas IA, guías y copias JSON. Desde *Ajustes → Cuenta web y
  foro ListApp* se sube la copia actual a `listapp/{uid}` (hasta 1 MB UTF-8) o se descarga la
  de la web; los adjuntos (fotos, audios y archivos) viajan en base64 dentro del límite de
  1 MB (hasta 600 KB decodificados al subir) y se restauran al descargar o fusionar. Las
  cuentas admin se reconocen siempre como aprobadas al iniciar sesión.
- **Copia de seguridad**: exportar/importar en un único JSON objetivos, notas, proyectos y
  plantillas IA, recetas, menú semanal y guías (compatible con backups antiguos de solo
  objetivos; incluye ajustes y adjuntos en base64, con opción de fusionar o reemplazar al importar). Además, **copia automática diaria**
  opcional en Ajustes (conserva las 7 últimas en una carpeta interna y permite compartir la
  última copia).
- **Actualizaciones integradas**: al abrir la app se comprueba automáticamente la última release
  estable publicada en GitHub y, si hay una versión nueva, aparece un aviso con las notas y el
  botón *Actualizar* (si se elige *Ahora no*, no se vuelve a avisar de esa misma versión). También
  se puede comprobar manualmente en *Ajustes → Actualizaciones → Buscar actualización*. El APK se
  descarga con barra de progreso y se abre el instalador del sistema; se instala encima de la
  versión actual conservando todos los datos (misma firma y `versionCode` mayor). La primera vez
  Android pedirá permitir «Instalar aplicaciones desconocidas» para ListApp.
- Persistencia local en `SharedPreferences` + JSON (sin base de datos externa); adjuntos
  copiados al almacenamiento interno de la app y compartidos mediante `FileProvider`.

## Stack

- Kotlin + Jetpack Compose (Material 3)
- `minSdk 26` (Android 8.0), `targetSdk 35`
- WorkManager para recordatorios diarios e individuales
- ML Kit Text Recognition v2 (`text-recognition:16.0.1`) para OCR local offline
- JUnit 4 para tests unitarios del parser de acciones rápidas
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

Verificación estática y tests:

```bash
./gradlew testDebugUnitTest
./gradlew lintDebug
```

### Release firmada

1. Crea una vez un keystore de release (guárdalo fuera del repo o en la raíz, está
   ignorado por Git, y **haz copia de seguridad**: es imprescindible para futuras
   actualizaciones):

   ```bash
   keytool -genkeypair -v -keystore listapp-release.jks -alias listapp \
     -keyalg RSA -keysize 2048 -validity 10000
   ```

2. Crea `keystore.properties` en la raíz (también ignorado por Git):

   ```properties
   storeFile=listapp-release.jks
   storePassword=TU_CONTRASEÑA
   keyAlias=listapp
   keyPassword=TU_CONTRASEÑA
   ```

3. Compila el APK de release:

   ```bash
   ./gradlew assembleRelease
   ```

   El APK firmado queda en `app/build/outputs/apk/release/app-release.apk`.
   Si no existe `keystore.properties`, se genera un APK sin firmar
   (`app-release-unsigned.apk`) que no se puede instalar hasta firmarlo.

4. Para publicar en GitHub Releases:

   ```bash
   gh release create v0.13.0 app/build/outputs/apk/release/app-release.apk \
     --title "ListApp 0.13.0" --notes "Notas de la versión."
   ```

La versión se define en `app/build.gradle.kts` con `versionCode` (entero que debe
crecer en cada release) y `versionName` (texto visible). El actualizador integrado
lee la última release estable de GitHub (`/releases/latest`), busca un asset `.apk`
(preferiblemente `app-release.apk`) y solo ofrece instalar si el tag es una versión
mayor. Por eso cada release debe publicarse con el APK firmado con el mismo keystore
y con `versionCode` incrementado; si se publica como borrador o pre-release, no se
ofrecerá a los usuarios.

## Estructura

- `app/src/main/java/com/chicoestudioso/listapp/`
  - `MainActivity.kt`: entrada Compose, permisos `POST_NOTIFICATIONS`/`RECORD_AUDIO`,
    estado de tema, texto grande y alto contraste.
  - `data/`: modelos y JSON de `Goal`, `Note`, `AiProject`, `AiStructureTemplate`,
    `Recipe`/`RecipeSuggestion`/`RecipeStepPhoto`, `MealPlan` y `Guide`; `BackupJson` (copia
    unificada); `NoteFileStore` (adjuntos internos y miniaturas), `NoteSecurity` (hash de
    contraseñas); `RecipeImport`/`RecipePrompt` (parser de recetas y prompt para IA);
    `DictationVocabulary` (vocabulario y correcciones de dictado); `PortfolioApi` (cliente REST
    de Firebase Auth y Firestore del portfolio) y `PortfolioViewModel`; repositorios, ViewModels
    y `AppSettings`; `AiProjectMarkdown` (exportación Markdown con plantillas vinculadas).
  - `actions/`: Acciones rápidas. `QuickAction` (modelo), `QuickActionParser` (parser en
    español: alarmas, temporizadores, eventos, recordatorios, notas, enlaces, mapas, llamadas
    y apps), `QuickActionExecutor` (intents del sistema), `QuickActionCalendar` (inserción
    directa con `CalendarContract` y fallback a `ACTION_INSERT`), `OcrHelper` (ML Kit local),
    `SharedPayload` (texto/imagen compartida) y `AppTargets` (catálogo de apps frecuentes).
  - `audio/AudioRecorder.kt`: grabación de voz en `.m4a` dentro del almacenamiento interno.
  - `repos/`: novedades de repositorios de GitHub (`RepoModels`, `GitHubEventsParser`,
    `GitHubClient`, `ReposRepository` con token y clave de IA cifrados con Android Keystore,
    `RepoSummarizer` con IA opcional + ML Kit local, `RepoNewsService`, `ReposNotifier`,
    `ReposScheduler`/`RepoNewsWorker` y `RepoNewsViewModel`).
  - `claude/`: monitor de uso de Claude Code (credenciales cifradas, consulta periódica,
    avisos de umbral y de reinicio).
  - `data/TextToMarkdown.kt`: conversor genérico de texto plano a Markdown (`TextToMarkdown.convert`).
  - `ui/components/LinkifiedText.kt`: texto con detección de URLs y enlaces pulsables; `MarkdownConverterDialog.kt`: diálogo de conversión y copiado.
  - `focus/`: `FocusManager`/`FocusWorker` (modo enfoque/Pomodoro persistente con WorkManager).
  - `backup/`: `BackupManager`/`BackupScheduler`/`BackupWorker` (copias automáticas diarias).
  - `notifications/`: `NotificationHelper` (resumen con checkboxes + notificación
    individual), `GoalIntents`, `NotificationActionReceiver` (toggle, hecho, posponer),
    `GoalReminderScheduler`/`GoalReminderWorker` y `ReminderScheduler`/`ReminderWorker`
    (recordatorio diario).
  - `widget/GoalsWidgetProvider.kt`: widget de inicio.
  - `ui/`: `MainScreen` (pestañas Objetivos/Notas/Proyectos/Recetas/Guías/Repos),
    `NotesScreen`, `AiProjectsScreen`, `AiTemplatesScreen`, `RecipesScreen`,
    `MealPlannerScreen`, `GuidesScreen`, `ReposScreen`, `ForumScreen` (cuenta web y foro ListApp),
    `StatsScreen`, `components/` (tarjeta, editores,
    detalle de receta con páginas y fotos, subtareas, adjuntos, `DictationButton`
    reutilizable, renderizador `MarkdownText`, ajustes, selector de colores, búsqueda
    global, diálogo de enfoque y `QuickActionDialog`/`QuickActionButton` de acciones
    rápidas) y `theme/` (paletas, paleta personalizada, modo oscuro,
    modo compacto, alto contraste, tipografías Bangers/Nunito, esquema Material3 completo,
    fondo halftone y sombras duras de cómic en `ComicModifiers.kt`).
- `app/src/main/res/font/`: `bangers_regular.ttf` y `nunito_variable.ttf` (licencias OFL en
  `docs/licenses/`).
- `app/src/main/res/layout/notification_*.xml` y `widget_*.xml`: layouts `RemoteViews`.
- `app/src/main/res/xml/goals_widget_info.xml` y `file_paths.xml`: widget y `FileProvider`.

## Notas

- En Android 13+ se pide el permiso de notificaciones al abrir la app.
- La notificación resumen solo se mantiene sincronizada si está visible; el botón de
  la campana en la barra superior (o Ajustes) la muestra/oculta manualmente.
- Importar una copia permite **fusionar** los datos (conserva lo local y añade lo nuevo) o
  **reemplazar** objetivos, notas y proyectos IA actuales. Los adjuntos viajan dentro del JSON
  en base64.
- La contraseña de una nota se guarda como hash salado y su título, contenido, checklist,
  etiquetas y adjuntos se cifran con AES-256-GCM y PBKDF2 en disco y en las copias.
- **Voz y transcripción**: los botones de micrófono (`DictationButton`) usan
  `SpeechRecognizer` del sistema con resultados parciales en directo, pistas de vocabulario
  y detección de idioma (español/inglés) en Android 14+. En Android 11+ el manifest declara
  `<queries>` para `android.speech.RecognitionService`. Puede requerir conexión o servicio de
  voz del dispositivo según el fabricante. *Grabar audio* guarda un `.m4a` reproducible; su
  transcripción se puede pegar/editar manualmente. La transcripción automática offline de un
  archivo de audio no se incluye para no añadir un motor de reconocimiento pesado; se usa el
  servicio del sistema.
- Markdown de Proyectos IA: botón de vista previa, copiar al portapapeles o guardar como `.md`.
  Las plantillas de estructura vinculadas al proyecto se incluyen al final del Markdown.
- Las plantillas de estructura se pueden copiar al portapapeles para pegarlas directamente en
  el asistente de IA; la plantilla maestra incluye marcadores como `[AUTOR]`, `[REPO]` o
  `[STACK]` para personalizarla.
- **Flujo de recetas con IA**: en *Recetas* pulsa *Prompt IA*, cópialo y pásalo a tu IA junto
  con la receta; pega la respuesta en *Pegar receta IA*. El parser reconoce el formato Markdown
  del prompt (`# Título`, `> Descripción`, metadatos, `## Lista de la compra`, `## Pasos`,
  `## Recomendaciones`, `## Sugerencias para la próxima vez`) y también un objeto JSON con esos
  campos. Después se abre el editor para revisar antes de guardar.
- Las sugerencias de una receta se añaden desde su pestaña *Notas*; el botón *He cocinado esta
  receta* incrementa el contador y guarda la fecha de la última vez.
- Para añadir el widget: mantén pulsado el escritorio → Widgets → ListApp.
- **Monitor de Claude Code**: en *Ajustes → Uso de Claude Code* pega o importa el contenido de
  `~/.claude/.credentials.json` (en Windows, `%USERPROFILE%\.claude\.credentials.json`). Las
  credenciales se guardan cifradas con Android Keystore y no se incluyen en backups ni en la
  sincronización web. El consumo se consulta al endpoint OAuth que usa Claude Code (no es una
  API pública documentada para terceros): si Anthropic cambia el formato, hay límite de
  peticiones o caduca la sesión, la app lo muestra en Ajustes. El monitor renueva el token con
  el refresh token estándar de Claude Code; si el Claude Code del PC pide volver a iniciar
  sesión, vuelve a copiar el archivo de credenciales actualizado.
- **Acciones rápidas**: el calendario directo pide `READ_CALENDAR`/`WRITE_CALENDAR` la primera
  vez; si no se concede (o no hay calendarios editables), se abre el formulario del calendario
  prellenado. Alarma y temporizador usan los intents estándar (`AlarmClock`), las llamadas abren
  el marcador (`ACTION_DIAL`, nunca marcan solas) y la apertura de apps usa paquetes conocidos o
  la búsqueda en el launcher, sin `QUERY_ALL_PACKAGES`. El OCR de imágenes compartidas usa ML Kit
  con el modelo latino empaquetado (funciona sin conexión y aumenta el tamaño del APK).
- **Repos**: en la pestaña *Repos* pega o dicta el enlace de un repositorio de GitHub y pulsa
  *Añadir repositorio*. Al añadirlo se guardan sus últimas novedades como leídas para no recibir
  avisos antiguos; las novedades posteriores aparecen sin leer y se notifican agrupadas. En
  *Ajustes → Novedades de repos* puedes activar/desactivar los avisos, guardar un **token de
  GitHub** de solo lectura (necesario para repos privados y recomendable para evitar el límite
  anónimo) y configurar la **IA opcional** para traducir/resumir: elige proveedor
  (Gemini/Anthropic/OpenAI-compatible), modelo y clave de API. Sin clave se usa la traducción
  local de ML Kit (puede descargar el modelo de inglés→español la primera vez que se use) y un
  resumen extractivo. El contador diario de IA es de 20 llamadas y, si se agota o falla, se
  vuelve automáticamente al plan local. Los datos y secretos de Repos son solo locales, no se
  incluyen en backups ni en la sincronización web.
- **Cuenta web / foro ListApp**: la sesión usa la API key pública del proyecto Firebase del
  portfolio (con cabecera `Referer` a `https://portfolio-maurosh.web.app/` por la restricción
  de la key) y las reglas de Firestore. Los hilos creados desde la app nacen pendientes de
  revisión; el admin los aprueba en `/secreto/ajustes` de la web. Para crear cuenta o pedir
  aprobación hay que entrar en la web secreta (`/secreto/entrar`).
