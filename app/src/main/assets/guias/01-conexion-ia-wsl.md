---
topic: IA y desarrollo
title: OpenCode + Ollama + Qwen3.6 + GitHub en WSL2
summary: Guía definitiva para usar la app de escritorio de OpenCode con Ollama, Qwen3.6 y el MCP de GitHub sobre WSL2, con configuración inicial, flujo diario y problemas frecuentes.
tags: opencode, ollama, qwen3.6, wsl2, github, mcp
order: 1
---

## Entorno actual

- Windows + WSL2 (Ubuntu, usuario: `mauro`)
- Ollama instalado y ejecutándose en segundo plano (puerto `11434`)
- Modelo local: `qwen3.6:27b-q4_K_M` (~17-19 GB)
- OpenCode instalado en WSL (`/home/mauro/.opencode/bin/opencode`)
- App de escritorio OpenCode conectada mediante *Añadir servidor WSL → Ubuntu*
- GitHub CLI (`gh`) autenticado en WSL

## 1. Rutas de archivos en WSL

| Qué | Ruta en WSL | Ruta desde Windows |
|---|---|---|
| Perfil de terminal (variables de entorno) | `/home/mauro/.bashrc` | `\\wsl$\Ubuntu\home\mauro\.bashrc` |
| Configuración de OpenCode | `/home/mauro/.config/opencode/opencode.json` | `\\wsl$\Ubuntu\home\mauro\.config\opencode\opencode.json` |
| Proyecto de ejemplo | `/home/mauro/Proyectos/ListApp/` | — |

## 2. Configuración inicial (solo una vez)

### Paso 2.1: verificar `gh`, Ollama y crear la carpeta

```bash
mkdir -p ~/.config/opencode
gh auth status
gh auth token          # Debe devolver un token (gho_ / ghp_ / github_pat_)
ollama list            # Debe aparecer qwen3.6:27b-q4_K_M
```

### Paso 2.2: editar `~/.bashrc`

Añadir al final de `/home/mauro/.bashrc`:

```bash
# --- OpenCode / Ollama / GitHub CLI ---
export PATH="$HOME/.opencode/bin:$PATH"
export GITHUB_PERSONAL_ACCESS_TOKEN=$(gh auth token 2>/dev/null)
export OLLAMA_CONTEXT_LENGTH=65536
```

Recargar y verificar:

```bash
source ~/.bashrc
opencode --version
echo $GITHUB_PERSONAL_ACCESS_TOKEN
```

### Paso 2.3: obtener el token para el JSON

> **Importante:** OpenCode V2 tiene un bug por el que `{env:...}` en cabeceras de MCP remotas se resuelve como vacío (envía `Authorization: Bearer ` y GitHub devuelve HTTP 400 *Authorization header is badly formatted*). Por eso usamos el token literal en el JSON.

Ejecutar `gh auth token` y copiar el valor devuelto (`gho_...` / `ghp_...` / `github_pat_...`).

### Paso 2.4: crear `~/.config/opencode/opencode.json`

```bash
nano ~/.config/opencode/opencode.json
```

Pegar exactamente este JSON sustituyendo `gho_TU_TOKEN_AQUI` por el token copiado:

```json
{
  "$schema": "https://opencode.ai/config.json",
  "model": "ollama/qwen3.6:27b-q4_K_M",
  "provider": {
    "ollama": {
      "npm": "@ai-sdk/openai-compatible",
      "name": "Ollama",
      "options": {
        "baseURL": "http://localhost:11434/v1"
      },
      "models": {
        "qwen3.6:27b-q4_K_M": {
          "name": "Qwen3.6 27B (local)",
          "limit": {
            "context": 65536,
            "output": 8192
          }
        }
      }
    }
  },
  "mcp": {
    "servers": {
      "github": {
        "type": "remote",
        "url": "https://api.githubcopilot.com/mcp/",
        "enabled": true,
        "oauth": false,
        "headers": {
          "Authorization": "Bearer gho_TU_TOKEN_AQUI",
          "X-MCP-Toolsets": "repos,issues,pull_requests"
        }
      }
    }
  }
}
```

Guardar (`Ctrl+O`, `Enter`) y salir (`Ctrl+X`).

### Paso 2.5: proteger el archivo

Contiene el token en texto plano:

```bash
chmod 600 ~/.config/opencode/opencode.json
```

No subir nunca este archivo a Git ni compartirlo.

### Paso 2.6: reiniciar servicio y app

```bash
pkill -f opencode
opencode service restart
```

Cerrar por completo la App de Escritorio de OpenCode en Windows y volver a abrirla.

### Paso 2.7: verificar

En la App: **Extensiones → MCP → github** debe aparecer conectado.

Si sale HTTP 400 *Authorization header is badly formatted*:

- Revisa que el token esté pegado sin espacios y precedido de `Bearer `.
- Comprueba que el JSON es válido (sin llaves de más o de menos).
- Mata opencode (`pkill -f opencode`) y reinicia la app.

## 3. Flujo de trabajo diario (app de escritorio)

1. Abrir terminal WSL (Ubuntu).
2. Comprobar Ollama (**no** lanzar `ollama serve` si ya corre):

   ```bash
   ollama list
   ```

3. Ir a la carpeta del proyecto (si vas a usar servidor manual):

   ```bash
   cd /home/mauro/Proyectos/ListApp/
   ```

4. Iniciar OpenCode:
   - **Opción A (recomendada con la App ya vinculada a WSL):** usar la App de Escritorio → Servidor *Ubuntu WSL*. La app gestiona/arranca el servidor WSL automáticamente.
   - **Opción B (servidor manual):**

     ```bash
     opencode serve --hostname 0.0.0.0 --port 4096
     ```

     > `opencode serve` **no** acepta `--dir`. Hay que hacer `cd` a la carpeta antes. Dejar la terminal abierta.

5. Primeros pasos en cada proyecto nuevo:
   - `/init` genera `AGENTS.md` con instrucciones del proyecto.
   - `Tab` alterna entre modo **PLAN** (solo propone) y modo **BUILD** (edita/ejecuta).
   - Prueba: *"Lista los archivos y explica qué hace cada uno"*.
6. Cerrar: cerrar la App de Escritorio. Si lanzaste `opencode serve` manual, `Ctrl+C`.

## 4. GitHub (MCP + `gh` CLI)

- El MCP de GitHub usa el token literal guardado en `opencode.json`.
- Para Git normal (clone, commit, push, pull), OpenCode usa tu `gh`/`git` de WSL.
- Cuando el MCP falle por token caducado (401/403/400):
  1. `gh auth status`
  2. `gh auth login` (si hace falta)
  3. Copiar el nuevo token: `gh auth token`
  4. Editar `~/.config/opencode/opencode.json` y sustituir el `Bearer` por el nuevo.
  5. `pkill -f opencode && opencode service restart`
  6. Reiniciar la App de Escritorio.

Permisos recomendados para `gh`:

```bash
gh auth refresh -s repo,workflow,read:org -h github.com
```

(si trabajas con repos de organización/SSO).

## 5. Contexto y rendimiento

- Contexto: `65536` tokens en `OLLAMA_CONTEXT_LENGTH` y en `opencode.json`.
- RAM/VRAM recomendada: ~24 GB para Qwen3.6-27B Q4 con fluidez.
- Si va lento o falta RAM: bajar contexto a `32768` o `16384` en ambos sitios y reiniciar Ollama.
- Modelo alternativo más ligero: `qwen3-coder:30b-a3b-q4_K_M`.
- Si el MCP de GitHub consume demasiado contexto: reducir `X-MCP-Toolsets` a `repos,issues` o desactivar temporalmente el MCP.

## 6. Problemas frecuentes

| Problema | Causa / solución |
|---|---|
| `command 'opencode' not found` | Ejecutar `source ~/.bashrc` |
| `listen tcp 127.0.0.1:11434: bind: address already in use` | Ollama ya está corriendo. No lanzar `ollama serve`. Verificar con `ollama list` |
| `Unrecognized flag: --dir in command opencode serve` | `opencode serve` no tiene `--dir`. Hacer `cd` a la carpeta del proyecto antes |
| HTTP 400 *Authorization header is badly formatted* en MCP github | Token vacío o mal pegado. Usar token literal en `Authorization: "Bearer <token_sin_espacios>"`. Validar JSON. Reiniciar servicio y app |
| El agente trabaja en carpeta incorrecta | Asegurar que se lanza desde la carpeta del proyecto (`cd` antes de `serve`) o que la app tiene seleccionado el proyecto correcto |
| Reinicio limpio del servicio | `pkill -f opencode` y `opencode service restart` |
