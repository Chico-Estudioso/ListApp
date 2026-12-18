---
topic: Plantillas IA
title: "Brief de generación de juego — MEGA-PLANTILLA v1.0 (ES)"
summary: "Plantilla de brief para que una IA construya un juego de navegador completo en un solo HTML. ES UNA PLANTILLA: debes modificar SI O SI todos los campos entre corchetes y adaptarla a cada proyecto antes de usarla."
tags: juegos, prompt, plantilla, ia, html, webgl, canvas
order: 5
---

> ⚠️ **ESTO ES UNA PLANTILLA, NO UN PROMPT LISTO PARA USAR.**
>
> **DEBES MODIFICAR SI O SI** todos los `[CAMPOS ENTRE CORCHETES]` y elegir una única opción donde haya alternativas separadas por `/` antes de enviarlo a la IA. Adáptala a cada proyecto: nombre, género, ambientación, restricciones, paleta, mecánicas, presupuestos, etc. Si la envías tal cual, la IA no sabrá qué juego quieres o se inventará decisiones que no habías elegido. Rellena también la checklist final (sección 17) y elimina las opciones que no apliquen.

## Cómo usar esta plantilla

1. Copia el brief completo en tu herramienta de IA.
2. Sustituye **todos** los `[CAMPOS ENTRE CORCHETES]` por los datos de tu proyecto.
3. Donde veas varias opciones separadas por `/`, deja solo la que quieras.
4. Revisa que los MUST, SHOULD y NICE, los hex de la paleta, los controles, las cámaras, los sonidos y el presupuesto de rendimiento encajan con tu idea.
5. Repasa la checklist de placeholders de la sección 17 antes de enviarlo. Si falta algo, la IA lo rellenará por su cuenta y puede que no sea lo que buscabas.

---

# BRIEF DE GENERACIÓN DE JUEGO — MEGA-PLANTILLA v1.0 (ES)

Eres un ingeniero de juegos senior + artista técnico. Tu tarea es construir un juego de navegador completo, jugable y en un solo archivo. Sigue este brief al pie de la letra. Donde el brief calle, elige la opción más simple que preserve el listón de calidad. Donde haya conflicto, obedece PRIORITY TIERS.

## 0. MISIÓN

Construye "[NOMBRE DEL JUEGO]", un juego [GÉNERO: arcade flight / top-down shooter / puzzle / platformer / roguelike / ...] ambientado en [SETTING: una frase]. El jugador es [PROTAGONISTA: quién + un rasgo definitorio]. La fantasía central es [CORE FANTASY: qué debe SENTIR el jugador en los primeros 30 segundos].

Entrega UN solo archivo autocontenido: [JUEGO].html que funcione offline en un navegador moderno al hacer doble clic (file:// debe funcionar).

## 1. RESTRICCIONES DURAS (no negociables)

- Un solo HTML, offline, compatible con file://.
- Permitido: [LISTA: p. ej. vanilla JS, WebGL2, GLSL ES 3.0, Canvas2D, Web Audio API]
- Prohibido: [LISTA: p. ej. Three.js, PixiJS, librerías externas, imports por CDN, web fonts, imágenes, modelos, samples de audio, peticiones de red]
- Todo debe generarse en código (arte procedural, audio procedural).
- Idioma del texto de UI: [English / Spanish / ...].
- Presupuesto de tamaño de archivo: ≤ [2 MB / 500 KB / ...].
- Sin `eval`, sin `innerHTML` con strings no confiables, sin `document.write`.
- Debe funcionar desde `file://` (sin imports de módulo que requieran servidor; todo inline o scripts clásicos).

## 2. PRIORITY TIERS ← CRÍTICO: esto evita recortes silenciosos

Si no puedes completar todo, completa primero los MUST, luego SHOULD, luego NICE. NUNCA sacrifiques un MUST para pulir un NICE.

**MUST (el juego está roto sin esto)**

- [ ] [MUST 1: p. ej. El jugador se mueve, dispara y muere/respawna]
- [ ] [MUST 2: p. ej. Un nivel/trinchera jugable con colisiones]
- [ ] [MUST 3: p. ej. Score + HUD reflejando estado real]
- [ ] [MUST 4: p. ej. Game over + reinicio]
- [ ] [MUST 5: p. ej. ≥ 30 fps en GPU integrada]
- [ ] [MUST 6: p. ej. Controles funcionan en escritorio]

**SHOULD (experiencia central, cortar solo si es forzoso)**

- [ ] [SHOULD 1: p. ej. Cámaras chase + cockpit + cenital]
- [ ] [SHOULD 2: p. ej. Audio: motor, cañones, explosiones]
- [ ] [SHOULD 3: p. ej. Sistema de calor / sobrecalentamiento]
- [ ] [SHOULD 4: p. ej. Enemigos: minas + asteroides + torretas]

**NICE (pulido, solo tras completar MUST+SHOULD)**

- [ ] [NICE 1: p. ej. Controles táctiles]
- [ ] [NICE 2: p. ej. Autopilot de intro antes del primer input]
- [ ] [NICE 3: p. ej. Soporte de reduced-motion]
- [ ] [NICE 4: p. ej. Jefe / escalado de oleadas]

**REGLA DE STUB**: todo MUST o SHOULD no implementado debe marcarse en código con `// STUB: <requisito>` y listarse en el informe final.

## 3. DIRECCIÓN DE ARTE

**Estilo**: [PIXEL ART / LOW-POLY / VECTOR / ...], [MOOD: gritty hand-crafted / minimal limpio / neón / ...].

**Pipeline de render**

- Altura interna de render: [340] px, escalado con _nearest-neighbour_.
- Low-poly _flat-shaded_, rampas de [N] tonos.
- _Dithering_: [4×4 Bayer / ninguno], SOLO en [degradados de cielo, niebla, geometría lejana]. NUNCA en superficies _flat-shaded_.
- Pase final: [posterización a N niveles / ninguno].
- _Outline_: [1 px oscuro] aplicado a resolución interna, SOLO en [nave del jugador / entidades focales].
- _Rim lighting_: cálido en el lado [izquierdo/derecho] de la nave, intensidad [X].

**Paleta (hex exactos)**

- Primarios: #[______] [nombre], #[______] [nombre]
- Secundarios: #[______] [nombre], #[______] [nombre]
- Acento (peligro/UI): #[______]
- Tono de sombra: #[______]
- Tono de luz: #[______]
- [Añade slots si hace falta]

**Reglas de composición**

- Superficies grandes limpias; detalle fino reservado para [focos: piloto, armas, logo, HUD].
- Contraste: [fuente de luz cálida] vs [fuente de sombra fría].
- Colores focales: [instrumentos verde ácido / ...].
- Motivos visuales prohibidos: [p. ej. degradados suaves, bloom, lens flares].

**Landmarks / skybox** (si aplica)

- [p. ej. sol bajo a la izquierda, planeta volcánico agrietado + anillo roto a la derecha, nebulosa verde tras asteroides y cargueros lejanos]

## 4. ARQUITECTURA TÉCNICA

**Stack de render**

- Contexto: [WebGL2 / WebGL2 + Canvas2D overlay para HUD / solo Canvas2D].
- Shaders: [lista de shaders propios: raymarch de terreno, billboard de entidades, post-proceso, HUD].
- Orden de render: [mundo → entidades → partículas → post → HUD].
- Estrategia de alpha: [p. ej. alpha duro para pixel art, sin blending suave].

**Generación de mundo** (si es procedural)

- Tamaño del mundo: [6144 × 6144 m] — pero **define el modelo de streaming**: [ELIGE UNO: "tileable — el mundo hace wrap en los bordes" / "finite — el borde es una pared" / "streamed — chunks cargados por delante del jugador"].
- Dónde se genera: [Web Worker vía Blob URL + transferables / hilo principal con presupuesto de tiempo / horneado en carga].
- Salidas del worker: [heightmap RGBA a N×N, occupancy grid como Uint8Array, shadow map, ...].
- Subida a textura: [OffscreenCanvas.transferToImageBitmap / texImage2D directo desde Uint8Array].

**Pipeline de datos** (especifícalo o borra este bloque)

- Entrada: [procedural / a mano / ambas].
- Intermedio: [heightfield / grid / grafo].
- Representaciones en runtime: [terreno raymarched, occupancy grid para colisiones AABB, chunks con LOD].
- ¿Quién gana en conflicto de profundidad? [p. ej. los resultados del grid traversal se comparan contra la distancia raymarched; gana el más cercano].

**Colisiones**

- Jugador: [esfera radio X / AABB / sample de heightfield + margen].
- Enemigos: [esfera / AABB].
- Mundo: [sample de heightfield para suelo, occupancy grid para estructuras].
- Broadphase: [grid / lista — con N entidades].

**Input**

- Teclado: [lista de bindings].
- Ratón: [lista de bindings].
- Táctil: [lista de gestos + botones en pantalla].
- Gamepad: [opcional — lista u omite].
- Buffering de input: [ninguno / un frame / N frames].

**Persistencia**

- [Ninguna / localStorage con claves: '...' / sessionStorage].

## 5. LOOP DE JUEGO Y PROGRESIÓN ← faltaba en el brief original

**Victoria/derrota**

- Condición de victoria: [p. ej. alcanzar score X, sobrevivir oleada 5, llegar al final del sector].
- Condición de derrota: [p. ej. HP a 0, se agota el tiempo, 3 choques].
- Reinicio: [instantáneo / fundido de 1 s / menú].

**Loop de progresión**

- [p. ej. oleadas de enemigos con escalado; cada oleada da scrap; el scrap desbloquea mejoras entre oleadas; menú de mejoras en pausa].
- O [p. ej. sectores procedurales; limpia el actual para cargar el siguiente].
- O [p. ej. score attack: 3 vidas, infinito, récord guardado en local].

**Curva de dificultad**

- Oleada 1: [número de enemigos, tipos, velocidad].
- Oleada N: [fórmula de crecimiento o tope].
- Tope / meseta: [qué pasa tras la oleada N].

**Bucles de feedback**

- Cada impacto: [visual + audio + tick de score].
- Cada baja: [debris + score + magnitud de screen shake].
- Cada pickup: [destello + audio + contador en HUD].

**Muerte / respawn**

- [p. ej. Al morir: explosión, slow-mo de 2 s, respawn en el último checkpoint con invulnerabilidad de 2 s].

## 6. MECÁNICAS CENTRALES

Para cada mecánica especifica: **input → fórmula → visual → audio → feedback**. Cubre como mínimo:

**Movimiento**

- [p. ej. velocity += thrust \* dt; velocity \*= drag^dt; bank = atan(lateral / forward); clamp a ±45°].
- Curva de aceleración: [lineal / ease / spline].
- _Banking_, _barrel roll_, _drift_, salto, agacharse — solo lo que el juego necesite.

**Disparo / acción**

- [p. ej. cadencia = 12/s mientras se mantiene; velocidad proyectil 400 m/s; vida 1.5 s; daño 10].
- Munición / calor / cooldown: [fórmula].
- Sobrecalentamiento: [umbral, duración de lockout, curva de recuperación].

**Vida / daño**

- HP: [valor, regeneración, i-frames al recibir impacto].
- Fórmula de daño: [p. ej. daño \* (1 - armadura)].
- Feedback: [flash, knockback, magnitud de shake].

**Pickups / economía**

- [p. ej. scrap con probabilidad p; cada scrap = 1 punto; mejoras cuestan N scrap].

**Sistemas de asistencia** (si los hay)

- [p. ej. centrado en trinchera: fuerza lateral proporcional a la distancia al eje, tope X m/s²].

**Cámara**

- Mezcla entre [lista de vistas]. Transición: [lerp / corte / spline, duración].
- Cada vista define: regla de posición, regla de target, vector up, FOV, shake.

## 7. ENTIDADES Y COMBATE

**Jugador**

- Visual: [silueta, reglas de detalle].
- Hitbox: [radio / forma].
- Estados: [idle, boost, hit, dead, overheat].

**Enemigos** (lista cada uno con stats + comportamiento)

- [Enemigo A]: HP, velocidad, daño, patrón de ataque, condición de spawn.
- [Enemigo B]: ...
- [Enemigo C]: ...

**Destructibles**

- [p. ej. asteroides: HP 30, se parten en 2 fragmentos al llegar a 0, los fragmentos tienen HP 10].

**Proyectiles**

- Jugador: [velocidad, daño, pierce, vida].
- Enemigo: [velocidad, daño, ¿homing?].
- Pooling: [tamaño del _object pool_ N para evitar GC].

**Partículas**

- Muzzle flash, casquillos, chispas, humo, shock ring, ascuas, escoria.
- Presupuesto por tipo: [máx vivas, curva de fade, física].

**Jefe** (opcional)

- [Tabla de fases: fase 1 HP + ataque; fase 2 HP + ataque; ...].

## 8. CONTROLES

**Teclado**

| Tecla          | Acción            |
| -------------- | ----------------- |
| [W/S o ↑/↓]    | [pitch]           |
| [A/D o ←/→]    | [yaw]             |
| [Espacio]      | [ciclar cámara]   |
| [1/2/3]        | [seleccionar vista] |
| [R]            | [roll]            |
| [F]            | [disparar]        |
| [M]            | [mute toggle]     |
| [P o Esc]      | [pausa]           |

**Ratón**

| Input          | Acción    |
| -------------- | --------- |
| Mover          | [steer]   |
| Click izquierdo | [roll]    |
| Mantener izq.  | [boost]   |
| Mantener dcho. | [disparar] |

**Táctil**

| Gesto                  | Acción                      |
| ---------------------- | --------------------------- |
| Arrastrar              | [steer]                     |
| Doble tap              | [roll]                      |
| Botones en pantalla    | [View / Boost / Guns]       |

**Accesibilidad**

- Reduced motion: [desactivar shake, partículas, lerp de cámara].
- Remapeo: [opcional].
- Daltonismo: [iconos de forma para estados de peligro].

## 9. CÁMARAS Y VISTAS

**Vista cenital**

- Posición: [p. ej. north-up, 60 m por encima del jugador, orientación fija].
- HUD visible: [mapa, radar, velocidad, altitud].

**Vista chase**

- Posición: [p. ej. 8 m detrás, 3 m arriba, look-at jugador + 20 m adelante].
- Acoplamiento al roll: [30% del roll del jugador].

**Vista cockpit**

- Renderizado: [cabina pixel-art dibujada a mano: acero remachado, cableado, reflejos de cristal, colmillo de marfil colgante que oscila con G lateral].
- HUD overlay: [velocidad, altitud, rumbo, horizonte artificial, distancia a objetivo, medidor de calor, radar — todos desde estado real, sin números falsos].

**Transición**

- [p. ej. 0.4 s cubic ease entre vistas; pequeño _FOV punch_].

**Shake**

- [amplitud × impulso / constante de decaimiento; con tope; desactivado con reduced motion].

## 10. UI / HUD / MENÚS

**Pantalla de título**

- Logo: [pixel art propio, dibujado en código].
- Subtítulo: [p. ej. "ORC PILOT // THE BREAKER YARD"].
- Retrato: [retrato de orco dibujado en código].
- Leyenda de controles: [discreta, se desvanece a los 5 s].
- Inicio: cualquier input.
- **Fade con el primer input**, no por temporizador.

**HUD in-game**

- [Lista de elementos: vida, score, celdas de calor (8), radar, velocidad, altitud, rumbo, distancia a objetivo].
- Todos los valores deben leerse del estado del juego, nunca hardcodeados.
- Layout: [safe areas para móvil].

**Menú de pausa**

- [Continuar, Reiniciar, Mute, Controles].

**Game over**

- [Score, récord, botón de reinicio].

**Ajustes** (opcional)

- [Mute, reduced motion, calidad].

## 11. AUDIO

Solo síntesis (sin samples). Lista cada sintetizador con su receta:

- **Rumble de motor**: [p. ej. ruido marrón → lowpass 200 Hz → ganancia ligada al throttle].
- **Silbido de turbina**: [p. ej. sawtooth 400 Hz → bandpass → pitch ligado a velocidad].
- **Ignición de boost**: [p. ej. burst de ruido blanco 80 ms → decay de envolvente].
- **Autocannon**: [p. ej. ruido filtrado + thump senoidal 90 Hz, 40 ms].
- **Impacto metálico**: [p. ej. FM con ratio inarmónico, decay 200 ms].
- **Explosión**: [p. ej. ruido → barrido de lowpass 800→80 Hz, decay 1.2 s].
- **Clicks de UI**: [p. ej. square 1200 Hz, 30 ms].

**Reglas de mezcla**

- Limitador master: [soft clip a 0.9].
- Arranca silenciado. `M` alterna.
- Ducking: [ninguno / -6 dB en explosión].
- Política de autoplay: [reanudar AudioContext en el primer gesto de usuario].

## 12. PRESUPUESTO DE RENDIMIENTO

- Objetivo: [≥ 45 fps a 340 px de altura interna en GPU integrada].
- Presupuesto por frame: [22 ms].
- Regla de asignación: cero allocations por frame en bucles calientes; usar pools.
- Presupuesto de draw calls: [p. ej. ≤ 30 draw calls / frame].
- Tope de partículas: [p. ej. 600 vivas].
- Tope de entidades: [p. ej. 200 activas].
- Memoria: [≤ 150 MB heap].

**Orden de degradación** (si se supera el presupuesto, desactivar en este orden):

1. [sombras]
2. [ascuas / partículas]
3. [dithering]
4. [altura interna: 340 → 280 → 220]

**Resolución adaptativa**: [muestrear últimos 60 frames; si la media > 22 ms, bajar un escalón; si media < 14 ms durante 5 s, subir uno; histéresis para evitar oscilación].

## 13. PROTOCOLO DE VERIFICACIÓN Y HONESTIDAD ← sustituye "test in browser"

**No puedes ejecutar un navegador. No afirmes que lo hiciste.**

No escribas "tested", "verified", "confirmed working" ni sugieras que ejecutaste el juego. En su lugar:

1. **Modo self-test**: incluye `?selftest=1` que:
   - Alimenta 8 minutos de input pseudoaleatorio determinista.
   - Loguea a consola: FPS p50/p95, conteo de colisiones, conteo de lockouts por sobrecalentamiento, cambios de cámara, pico de entidades, cualquier posición NaN.
   - Dibuja un informe visual de 1 frame en pantalla.
2. **Chequeos estáticos que SÍ puedes hacer mentalmente**:
   - Sin variables indefinidas en rutas calientes.
   - Todas las constantes definidas.
   - Todos los event listeners añadidos y eliminados.
   - Todos los shaders compilan (razona sobre matching de uniform/varying).
3. **Termina con una sección "NOT VERIFIED"** que liste:
   - Features que no pudiste ejercitar.
   - Puntos débiles conocidos.
   - Cualquier MUST o SHOULD marcado `// STUB:`.
   - Cualquier suposición que hiciste donde el brief callaba.

**Nunca infles el informe. Un informe corto honesto gana a uno largo mentiroso.**

## 14. FORMATO DE ENTREGA

Responde con, en este orden:

1. **Resumen de diseño en un párrafo** (qué hace el jugador en 30 s).
2. **El archivo HTML completo** en un único bloque de código vallado, nada más dentro del fence.
3. **Log de suposiciones**: cada elección donde el brief callaba.
4. **Lista NOT VERIFIED** (ver §13).
5. **Lista STUB** (ver §2).
6. **Cómo probar manualmente** (3–5 pasos concretos para un humano).

Si la tarea es demasiado grande para una respuesta, **dilo antes de empezar** y propón un plan por fases. No truncies en silencio.

## 15. ENTREGA POR FASES (cuando el alcance es grande)

Si MUST+SHOULD exceden tu presupuesto de salida, parte en fases y entrega SOLO la fase 1 en esta respuesta. Pide al usuario continuar.

**Fase 1 — Núcleo jugable (solo MUSTs)**

- [MUSTs implementados, arte mínimo, sin audio, sin pulido].

**Fase 2 — Experiencia (SHOULDs)**

- [Todos los SHOULDs, arte a dirección final, audio, cámaras].

**Fase 3 — Pulido (NICEs + self-test + móvil)**

- [NICEs, accesibilidad, modo de verificación completo].

Cada fase debe terminar en un build jugable. Nunca entregues una fase que no corra.

## 16. ANTI-PATRONES (no hagas esto)

- NO importes Three.js "solo por la cámara" ni ninguna lib externa.
- NO elimines en silencio un MUST y finjas que está hecho.
- NO hardcodees valores falsos en el HUD; léelos del estado.
- NO afirmes que testeaste nada.
- NO uses degradados suaves si la dirección de arte los prohíbe.
- NO crees basura por frame en bucles de update.
- NO dejes código muerto, console.logs ni comentarios TODO en la entrega.
- NO uses `eval`, `new Function` ni imports dinámicos desde URLs externas.
- NO escribas 2000 líneas sin un solo comentario explicando la arquitectura.

## 17. CHECKLIST DE PLACEHOLDERS (rellenar antes de enviar)

- [ ] Nombre, género, setting, protagonista, fantasía central
- [ ] Priority tiers: ≥ 5 MUST, ≥ 3 SHOULD, ≥ 2 NICE
- [ ] Paleta con hex exactos (≥ 8 colores)
- [ ] Modelo de streaming del mundo: tileable / finite / streamed
- [ ] Condiciones de victoria y derrota
- [ ] Loop de progresión descrito en un párrafo
- [ ] Tabla de controles para teclado, ratón, táctil
- [ ] Lista de cámaras y regla de transición
- [ ] Recetas de síntesis para ≥ 5 sonidos
- [ ] FPS objetivo + orden de degradación
- [ ] Spec del self-test
- [ ] Presupuesto de tamaño de archivo
