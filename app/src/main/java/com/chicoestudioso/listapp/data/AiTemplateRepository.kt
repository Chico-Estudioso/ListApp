package com.chicoestudioso.listapp.data

import android.content.Context

class AiTemplateRepository(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadTemplates(): List<AiStructureTemplate> {
        if (!prefs.contains(KEY_TEMPLATES)) return defaultTemplates()
        val raw = prefs.getString(KEY_TEMPLATES, null) ?: return emptyList()
        return runCatching { AiTemplateJson.decode(raw) }.getOrDefault(emptyList())
    }

    fun saveTemplates(templates: List<AiStructureTemplate>) {
        prefs.edit().putString(KEY_TEMPLATES, AiTemplateJson.encode(templates)).apply()
    }

    companion object {
        private const val PREFS_NAME = "listapp_ai_templates"
        private const val KEY_TEMPLATES = "templates"

        fun defaultTemplates(): List<AiStructureTemplate> = listOf(
            AiStructureTemplate(
                id = "default-structure-prompt",
                title = "Prompt maestro de estructura y flujo para IA",
                content = """
                    Actúa como desarrollador/a senior y copiloto técnico de este repositorio. Antes de tocar código, define y mantén una estructura de trabajo clara y repetible para [NOMBRE_DE_LA_APP] (stack: [STACK]; repositorio: [USUARIO_GITHUB]/[REPO]).

                    1) Estructura de documentación que debes crear o actualizar
                    - README.md: propósito, funcionalidades, stack, cómo compilar, instalar, verificar y estructura del proyecto.
                    - CHANGELOG.md: formato Keep a Changelog; sección [Unreleased] y versiones con Added/Changed/Fixed/Removed; actualízalo en cada cambio.
                    - ROADMAP.md: estado actual, próximos hitos, ideas y mejoras priorizadas.
                    - AGENTS.md o CONTRIBUTING.md: contexto, comandos, arquitectura, convenciones y trampas conocidas para futuras sesiones de IA.
                    - docs/: decisiones de arquitectura (ADR), guías de uso y diagramas si aportan.
                    - Plantillas de PR e issue (.github/) con resumen, cambios, verificación y checklist.

                    2) Flujo de trabajo y entrega
                    - Todo cambio llega mediante pull request contra main (nunca push directo a main), desde una rama descriptiva.
                    - Cada PR debe explicar qué cambia, por qué, cómo se verificó (build/lint/tests) e incluir actualización de CHANGELOG.md y ROADMAP.md si aplica.
                    - Usa commits claros (Conventional Commits si encaja) y no mezcles cambios no relacionados.
                    - No commitees secretos, archivos locales (local.properties), build/, .gradle/ ni binarios innecesarios.
                    - Al terminar, verifica que compila y que el lint no tiene errores antes de dar el trabajo por bueno.

                    3) Autoría (obligatorio)
                    - Todas las pull requests, commits, ramas y notas de release deben quedar a nombre de [AUTOR] ([USUARIO_GITHUB]).
                    - No añadas pies ni atribuciones de IA en commits, PRs, código, documentación ni UI: nada de "Co-authored-by: ...", "Generated with ...", "Hecho con IA", "🤖", ni firmas automáticas de asistentes.
                    - No incluyas marcas de agua ni texto promocional de herramientas de IA.

                    4) Cómo quiero que trabajes
                    - Primero inspecciona el repositorio y respeta la arquitectura y convenciones existentes.
                    - Antes de implementar, propón un plan breve y los archivos que vas a tocar.
                    - Haz cambios completos y funcionales, no solo ejemplos o fragmentos.
                    - Si algo es ambiguo, elige la opción más segura y explícala al final.
                    - Al terminar, entrega un resumen de cambios, verificación ejecutada y próximos pasos.

                    5) Lo que necesito de ti ahora
                    - Devuélveme una propuesta concreta de esta estructura adaptada a mi proyecto.
                    - Incluye el contenido base (o plantillas) de CHANGELOG.md, ROADMAP.md, AGENTS.md, plantilla de PR/issue y checklist de release.
                    - Añade cualquier método o documento extra que recomiendes (versionado, ramas, ADR, release notes, definición de hecho).
                    - Preséntalo en bloques de código Markdown listos para copiar y pegar en mi app.
                """.trimIndent()
            )
        )
    }
}
