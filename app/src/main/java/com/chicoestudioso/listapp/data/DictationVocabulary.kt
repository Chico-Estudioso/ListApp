package com.chicoestudioso.listapp.data

import android.content.Context

enum class DictationLanguage(val label: String, val tag: String?) {
    AUTO("Automático (español + inglés)", null),
    SPANISH("Español", "es-ES"),
    ENGLISH("Inglés", "en-US")
}

/**
 * Vocabulario que se pasa al reconocedor de voz para sesgar la transcripción hacia
 * nombres propios y extranjerismos (One Piece, Dragon Ball, Minecraft...), además de
 * corregir variantes frecuentes mal transcritas y respetar las mayúsculas del usuario.
 */
object DictationVocabulary {

    /** Términos que se añaden siempre como pistas al reconocedor del sistema. */
    val defaultPhrases: List<String> = listOf(
        "One Piece", "One Punch Man", "Dragon Ball", "Dragon Ball Z", "Dragon Ball Super",
        "Naruto", "Naruto Shippuden", "Bleach", "Attack on Titan", "Demon Slayer",
        "Kimetsu no Yaiba", "Jujutsu Kaisen", "Chainsaw Man", "My Hero Academia",
        "Hunter x Hunter", "Fullmetal Alchemist", "JoJo's Bizarre Adventure", "Spy x Family",
        "Tokyo Ghoul", "Neon Genesis Evangelion", "Studio Ghibli", "Ghibli", "Pokémon",
        "Pikachu", "Goku", "Vegeta", "Luffy", "Zoro", "Nami", "Sanji", "Usopp",
        "Nico Robin", "Franky", "Brook", "Jinbe", "Akatsuki", "Sharingan", "Bankai",
        "Manga", "Anime", "Cosplay", "Speedrun", "Shonen", "Seinen", "Isekai", "Kawaii",
        "Senpai", "Sensei", "Otaku", "Waifu", "Gacha", "Fanart", "Fanfic", "Spoiler",
        "Minecraft", "Fortnite", "Roblox", "League of Legends", "World of Warcraft",
        "Warhammer", "Dungeons & Dragons", "Zelda", "The Legend of Zelda",
        "Breath of the Wild", "Elden Ring", "Dark Souls", "Cyberpunk 2077",
        "Genshin Impact", "Honkai Star Rail", "Steam", "Epic Games", "PlayStation",
        "Nintendo", "Xbox", "Nintendo Switch", "Android", "Kotlin", "Jetpack Compose",
        "GitHub", "Git", "Docker", "Kubernetes", "Linux", "Ubuntu", "Windows", "Python",
        "JavaScript", "TypeScript", "ChatGPT", "OpenAI", "Gemini", "Claude", "Whisper",
        "Midjourney", "YouTube", "Netflix", "Spotify", "Wi-Fi", "Bluetooth", "RPG", "FPS",
        "DLC", "Indie", "Meme", "Streaming", "Podcast", "Backup", "Review", "Setup",
        "Update", "Upgrade", "Bug", "Fix", "Release", "Feature", "Pull Request", "Commit",
        "Merge", "Branch", "Deploy", "Server", "Hosting", "Dominio", "DNS", "SSL", "API",
        "JSON", "Webhook", "Markdown", "Prompt", "Token", "Widget", "Plugin", "Mod",
        "Boss", "Combo", "Lag", "Ping", "Spawn", "Respawn", "NPC", "PvP", "PvE", "MMO",
        "Open World", "Battle Royale", "Pixel Art"
    )

    /** Variantes mal transcritas por el reconocedor que se corrigen a su forma canónica. */
    private val aliases: List<Pair<String, String>> = listOf(
        "one pis" to "One Piece",
        "one pise" to "One Piece",
        "one peace" to "One Piece",
        "one pice" to "One Piece",
        "one piz" to "One Piece",
        "one pieces" to "One Piece",
        "onepiece" to "One Piece",
        "uan pis" to "One Piece",
        "uan piece" to "One Piece",
        "dragon bol" to "Dragon Ball",
        "dragon ball zeta" to "Dragon Ball Z",
        "one punch man" to "One Punch Man",
        "mine craft" to "Minecraft",
        "fort nait" to "Fortnite",
        "roblosh" to "Roblox",
        "yutub" to "YouTube",
        "chat yipt" to "ChatGPT",
        "gipi ti" to "GPT"
    )

    fun biasingStrings(context: Context): List<String> {
        val custom = AppSettings.dictationVocabulary(context)
        return (custom + defaultPhrases)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
    }

    /**
     * Corrige variantes conocidas y restaura las mayúsculas de los términos del vocabulario.
     * Por ejemplo, «one pis» o «ONE PIS» pasan a «One Piece».
     */
    fun applyCorrections(text: String, customWords: List<String> = emptyList()): String {
        var result = text
        aliases.forEach { (alias, canonical) ->
            result = replaceWholePhrase(result, alias, canonical)
        }
        val terms = (customWords + defaultPhrases)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .sortedByDescending { it.length }
        terms.forEach { term ->
            result = replaceWholePhrase(result, term, term)
        }
        return result
    }

    private fun replaceWholePhrase(text: String, phrase: String, replacement: String): String {
        val pattern = Regex(
            "(?<![\\p{L}\\p{N}])${Regex.escape(phrase)}(?![\\p{L}\\p{N}])",
            RegexOption.IGNORE_CASE
        )
        return pattern.replace(text) { replacement }
    }
}
