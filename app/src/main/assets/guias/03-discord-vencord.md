---
topic: Discord y Vencord
title: "Discord bloqueado en «Starting…»: guía para mi Vencord personalizado"
summary: Pasos para recuperar un Discord de escritorio atascado en «Starting…» con una compilación personalizada de Vencord, incluyendo el arreglo de pnpm que funcionó y alternativas prudentes.
tags: discord, vencord, pnpm, powershell
order: 3
---

## Contexto

- Proyecto: `M:\mauro\IDM\Vencord\Vencord`
- Vencord compilado desde código para incluir un addon personalizado.
- Entorno observado: Node.js v24.1.0 y npm 11.3.0. Son los valores de esta sesión, no requisitos universales.
- Discord web funcionaba, pero el cliente de escritorio no arrancaba.
- Reiniciar el PC y borrar la caché no solucionaron este caso.

## Qué funcionó en esta ocasión

Primero se arregló el lanzador de pnpm con `node install.js`. Después, reinstalar las dependencias, compilar el proyecto y volver a inyectarlo consiguió que Discord abriera.

La causa exacta del bloqueo de Discord no quedó confirmada. La hipótesis es una compilación desactualizada o incompleta. No se demostró que el addon fuera el culpable.

## 1. Si pnpm funciona: reconstruir mi versión personalizada

Cerrar Discord y finalizar sus procesos en el Administrador de tareas. Abrir PowerShell y ejecutar los comandos uno por uno:

```powershell
cd M:\mauro\IDM\Vencord\Vencord
pnpm install --frozen-lockfile
pnpm build
pnpm inject
```

- Si `install` o `build` falla, detenerse y guardar el error. No continuar con `inject`.
- Si el instalador abierto por `inject` lo solicita, seleccionar la instalación de Discord utilizada y aplicar la inyección.
- Abrir Discord al terminar.
- `build` compila el código, incluido el addon; `inject` aplica esa compilación a Discord. Inyectar no sustituye a compilar.
- No borrar el archivo de bloqueo por un error de `--frozen-lockfile`: revisar primero el mensaje.

## 2. Si pnpm no arranca: arreglo que funcionó en esta sesión

El error original mencionaba esta ruta:

```text
C:\Users\mauro\AppData\Local\pnpm\.tools\pnpm\12.15.0\bin\\..\node_modules\pnpm\pnpm
```

Solo si reaparece el mismo tipo de error y existe la carpeta indicada:

```powershell
cd "$env:LOCALAPPDATA\pnpm\.tools\pnpm\12.15.0\node_modules\pnpm"
node install.js
cd M:\mauro\IDM\Vencord\Vencord
pnpm --version
```

Si funciona, continuar con el apartado 1.

La versión `12.15.0` corresponde al incidente original. Si cambia la ruta del error, no reutilizar esta versión a ciegas. No descargar ni ejecutar un `install.js` de una fuente desconocida. Si falta el archivo o el comando falla, guardar el error antes de modificar instalaciones.

### Datos útiles para diagnosticar pnpm

```powershell
node -v
npm -v
Get-Command pnpm -All | Select-Object CommandType, Source
```

En esta sesión pnpm se resolvía desde `C:\Users\mauro\AppData\Roaming\npm\`. Esa ruta, por sí sola, no demostró ningún problema.

## 3. Limpieza limitada de caché: alternativa que aquí no funcionó

1. Cerrar Discord y finalizar todos sus procesos.
2. Pulsar `Win + R`, escribir `%appdata%\discord` y aceptar.
3. Borrar únicamente las carpetas `Cache`, `Code Cache` y `GPUCache`, si existen.
4. Abrir Discord de nuevo.

No borrar toda la carpeta de Discord como primer paso. Si esta prueba ya falló, no repetirla sin motivo.

## 4. Proteger el addon personalizado

Antes de reparaciones mayores, copiar la carpeta del addon a un lugar seguro. La ubicación habitual de los plugins personalizados es:

```text
M:\mauro\IDM\Vencord\Vencord\src\userplugins
```

Si se añadió en otra ubicación, guardar esa carpeta también.

- No sustituir a ciegas la compilación personalizada con el instalador oficial: la distribución oficial no incluye el addon privado y este podría dejar de estar disponible.
- Para este caso, priorizar la compilación e inyección desde el proyecto existente.
- No ejecutar `git reset --hard`, `git clean -fd` ni borrar o reemplazar el proyecto sin una copia de los cambios personalizados.
- No cambiar permisos, desactivar el antivirus ni ejecutar como administrador sin un error concreto que lo justifique.

## 5. Si sigue atascado después de compilar e inyectar

Guardar:

- Salida completa del primer comando que falle.
- Si `install`, `build` e `inject` terminaron correctamente.
- Nombre del addon y cambios recientes conocidos.
- Momento aproximado en que dejó de abrir Discord.

Como prueba posterior se puede plantear retirar temporalmente la inyección para comprobar si Discord arranca sin Vencord, conservando antes el código y los ajustes. Que Discord web funcione no descarta todos los problemas de red del cliente de escritorio.

No atribuir automáticamente el fallo a Vencord, al addon ni a una actualización sin comprobarlo.

## Documentación

- Instalación desde código: https://docs.vencord.dev/installing/
- Plugins personalizados: https://docs.vencord.dev/installing/custom-plugins/
- Soporte de Vencord: https://vencord.dev/support/

Esta guía recoge el arreglo que funcionó en esta sesión y alternativas prudentes; no garantiza que cualquier bloqueo futuro tenga la misma causa.
