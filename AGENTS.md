# AGENTS.md

## Contexto
- `ListApp` será una app **Android** de listas de objetivos con notificaciones desplegables y checkboxes, con estética informal/cómic. Es la dirección definida por el dueño; **aún no hay código**.
- Remoto GitHub: `Chico-Estudioso/ListApp`, rama por defecto `main`, `origin` ya configurado.
- Estado actual: solo `README.md`. No existen build, tests, CI, `opencode.json` ni `.gitignore`.

## Reglas para agentes
- Responde siempre en **español**.
- No asumas stack ni comandos: todavía no hay `build.gradle(.kts)`, `settings.gradle(.kts)`, `gradlew`, `package.json` ni wrapper. Verifica antes de ejecutar cualquier build/test.
- Antes del primer commit de código, crea un `.gitignore` de Android/Gradle (`build/`, `.gradle/`, `local.properties`, `*.iml`, `.idea/`, `captures/`, `.cxx/`); hoy no existe y los artefactos se trackearían.
- No hagas commit de `amdgpu-install_7.2.70200-1_all.deb`: es un artefacto ajeno al proyecto y está sin trackear.
- Flujo pedido por el dueño: entregar cambios vía **pull request** contra `main` en GitHub (no push directo a `main`).
