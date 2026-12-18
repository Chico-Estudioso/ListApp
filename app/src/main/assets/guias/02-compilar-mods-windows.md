---
topic: Compilación
title: "Guía: compilar mods nativos + .NET en Windows (plantilla general)"
summary: Plantilla general para compilar proyectos con build.ps1, CMake, MSVC y .NET en Windows, basada en un mod nativo con loader para un juego Unity.
tags: windows, compilación, cmake, msvc, dotnet, mods
order: 2
---

Basada en la compilación de *Scam With Your Friends – AI mod* (build.ps1 + CMake + MSVC + .NET). Sirve para cualquier proyecto con `build.ps1`, CMake y un loader nativo.

## 1. Requisitos (una sola vez)

| Herramienta | Versión | Cómo instalar / comprobar |
|---|---|---|
| Visual Studio 2022 | 17.x | Carga de trabajo **Desktop development with C++** |
| MSVC v143 | última | En el instalador aparece como "MSVC Build Tools for x64/x86 (Latest)" |
| Windows SDK | 10/11 | Incluido en la carga de trabajo |
| MASM | - | Viene con las herramientas MSVC |
| CMake | 3.24+ | `winget install -e --id Kitware.CMake` |
| .NET SDK | 6+ | `dotnet --version` |
| PowerShell 7 (`pwsh`) | 7+ | `pwsh --version` |

Si el instalador muestra un botón **Modificar** activo, pulsa para aplicar los cambios pendientes.

## 2. Preparar el proyecto

1. Descomprime el proyecto en una ruta corta, sin caracteres raros si es posible.
2. **Borra la carpeta `build`** si viene incluida. Puede traer una caché de CMake creada en el equipo del autor, y CMake la rechaza desde otra ruta.

```powershell
Remove-Item -Recurse -Force ".\build" -ErrorAction SilentlyContinue
```

3. Localiza la carpeta del juego: la que contiene directamente el `.exe`, y al lado `<NombreDelExe>_Data\Managed`.

```powershell
Get-ChildItem "RUTA_DEL_JUEGO" | Select Name
Test-Path "RUTA_DEL_JUEGO\<NombreDelExe>_Data\Managed"
```

(Steam: clic derecho en el juego > Administrar > Examinar archivos locales.)

## 3. Abrir la consola correcta (x64)

1. Menú Inicio: **x64 Native Tools Command Prompt for VS 2022**.
2. Dentro, escribe `pwsh` para pasar a PowerShell sin perder el entorno x64.
3. Comprueba:

```cmd
where cl
```

La ruta debe contener `Hostx64\x64`. Si sale `HostX86\x86`, es una consola de 32 bits: ciérrala y abre la x64.

> La "Developer PowerShell for VS 2022" normal puede abrir en x86. No la uses sin forzar `-Arch amd64 -HostArch amd64`.

## 4. Comprobar herramientas en esa consola

```powershell
cl
cmake --version
dotnet --version
pwsh --version
```

Si `dotnet` no se reconoce:

```powershell
$env:PATH = "C:\Program Files\dotnet;" + $env:PATH
```

## 5. Compilar

```powershell
cd "RUTA_DEL_PROYECTO"
pwsh -File build.ps1 -GameDir "RUTA_DEL_JUEGO"
```

Para copiarlo al juego (con el juego cerrado):

```powershell
pwsh -File build.ps1 -GameDir "RUTA_DEL_JUEGO" -Deploy
```

Resultado en `out\`. Pasos esperados en la salida: `mod` → `strip_check` (0 missing) → `embed (bin2c)` → `loader (native)`.

## 6. Tabla de errores frecuentes

| Mensaje | Causa | Solución |
|---|---|---|
| `Game files not found in ...\_Data\Managed` | `-GameDir` apunta a otra carpeta | Usa la carpeta que contiene el `.exe` y su `_Data` |
| `cmake no se reconoce` | CMake no instalado o fuera del PATH | `winget install -e --id Kitware.CMake` y abre consola nueva |
| `dotnet no se reconoce` | .NET fuera del PATH | `$env:PATH = "C:\Program Files\dotnet;" + $env:PATH` |
| `CMakeCache.txt directory ... is different` | Caché de `build` del autor | Borra `build` |
| `Generator NMake Makefiles does not support platform specification` | CMake eligió NMake y el script pasa `-A x64` | Usa un generador de Visual Studio (ver abajo) |
| `could not find any instance of Visual Studio` | VS sin componente C++ o mal registrado | Reparar VS desde el instalador; comprobar con `vswhere` |
| `strip_check: N missing` | Una actualización del juego quitó miembros .NET | Revisar el procedimiento "After a game update" del README |

## 7. Diagnóstico de Visual Studio

```powershell
& "${env:ProgramFiles(x86)}\Microsoft Visual Studio\Installer\vswhere.exe" -all -products * -format text -property installationPath,installationVersion,productId
```

- Si sale **vacío**: la instalación no está registrada. Instalador de VS > Más (...) > **Reparar**, y reinicia.
- Comprueba también que `cmake --help` lista `Visual Studio 17 2022`.

Forzar el generador si hace falta:

```powershell
$env:CMAKE_GENERATOR = "Visual Studio 17 2022"
```

Para quitarlo:

```powershell
Remove-Item Env:CMAKE_GENERATOR -ErrorAction SilentlyContinue
```

## 8. Checklist rápida

- [ ] VS 2022 con Desktop development with C++ aplicado
- [ ] CMake 3.24+ y .NET SDK 6+ instalados
- [ ] Consola x64 (`where cl` -> `Hostx64\x64`)
- [ ] Carpeta `build` borrada
- [ ] `-GameDir` correcto (contiene el `.exe` y su `_Data\Managed`)
- [ ] Juego cerrado antes de `-Deploy`
- [ ] Copia de seguridad de la carpeta del juego antes de desplegar

## 9. Tras actualizar el juego

1. Vuelve a compilar y mira si `strip_check` da referencias faltantes.
2. Arranca el juego y revisa en `Player.log` las líneas `NzDetour:` ("signature changed" o "method not found").
3. Si algo falla, el redirect afectado queda desactivado y el resto sigue funcionando.
