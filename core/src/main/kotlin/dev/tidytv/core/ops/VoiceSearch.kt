package dev.tidytv.core.ops

import dev.tidytv.core.lists.PackageName
import java.net.URLEncoder

enum class VoiceTargetKind(val displayName: String) {
    SMARTTUBE("SmartTube"),
    YOUTUBE("YouTube"),
}

data class VoiceTarget(val pkg: String, val kind: VoiceTargetKind)

sealed interface VoiceSearchResult {
    data class Opened(val query: String, val target: VoiceTarget) : VoiceSearchResult
    data object NoPlayerInstalled : VoiceSearchResult
    data object EmptyQuery : VoiceSearchResult
    data class Failed(val reason: String) : VoiceSearchResult
}

/**
 * Voice search routing for Smart TVs: always prefers SmartTube when any known SmartTube package
 * is installed and enabled, falling back to official YouTube only when SmartTube is absent.
 */
object VoiceSearchRouting {
    val SMARTTUBE_PACKAGES = listOf(
        "org.smarttube.stable",
        "org.smarttube.beta",
        "com.teamsmart.videomanager.tv",
        "com.liskovsoft.smarttubetv.beta",
        "com.liskovsoft.smarttubetv",
        "com.liskovsoft.smarttubetv2.beta",
        "org.smarttube.fdroid",
        "app.smarttube.fdroid",
        "app.smarttube",
    )

    val YOUTUBE_PACKAGES = listOf(
        "com.google.android.youtube.tv",
        "com.amazon.firetv.youtube",
        "com.google.android.youtube.tvmusic",
        "com.google.android.youtube",
    )

    private val LEADING_COMMAND = Regex(
        "^(?:por\\s+favor\\s+)?(?:quero\\s+)?(?:procurar|procure|buscar|busque|pesquisar|pesquise|tocar|toque|colocar|coloque|abrir|abra|assistir|ouvir|ver|mostrar|mostra)\\s+(?:por\\s+)?",
        RegexOption.IGNORE_CASE,
    )

    private val TRAILING_PLAYER = Regex(
        "\\s+(?:no|na|pelo|pela)\\s+(?:smart\\s*tube|youtube(?:\\s+music)?)(?:\\s+por\\s+favor)?\\s*$",
        RegexOption.IGNORE_CASE,
    )

    fun pickTarget(enabledPackages: Set<String>): VoiceTarget? {
        for (pkg in SMARTTUBE_PACKAGES) {
            if (pkg in enabledPackages) return VoiceTarget(pkg, VoiceTargetKind.SMARTTUBE)
        }
        val detectedSmartTube = enabledPackages
            .filter { p ->
                val lower = p.lowercase()
                lower.contains("smarttube") || lower.contains("teamsmart.videomanager")
            }
            .sorted()
            .firstOrNull()
        if (detectedSmartTube != null) {
            return VoiceTarget(detectedSmartTube, VoiceTargetKind.SMARTTUBE)
        }
        for (pkg in YOUTUBE_PACKAGES) {
            if (pkg in enabledPackages) return VoiceTarget(pkg, VoiceTargetKind.YOUTUBE)
        }
        return null
    }

    fun cleanQuery(raw: String): String {
        val trimmed = raw.trim().replace(Regex("\\s+"), " ")
        if (trimmed.isEmpty()) return ""
        var cleaned = trimmed.replace(TRAILING_PLAYER, "").trim()
        val withoutVerb = cleaned.replace(LEADING_COMMAND, "").trim()
        if (withoutVerb.isNotEmpty()) {
            cleaned = withoutVerb
        }
        return cleaned.trim()
    }

    fun buildSearchCommand(pkg: String, query: String): String {
        val safePkg = PackageName.require(pkg)
        val encoded = URLEncoder.encode(query, "UTF-8")
        return "am start -a android.intent.action.VIEW -d 'https://www.youtube.com/results?search_query=$encoded' -p $safePkg"
    }

    fun buildSmartTubeSchemeCommand(pkg: String, query: String): String {
        val safePkg = PackageName.require(pkg)
        val encoded = URLEncoder.encode(query, "UTF-8")
        return "am start -a android.intent.action.VIEW -d 'youtube://search?query=$encoded&isVoice=true' -p $safePkg"
    }

    fun isLaunchError(output: String): Boolean {
        val lower = output.lowercase()
        return lower.contains("error:") ||
            lower.contains("exception") ||
            lower.contains("unable to resolve") ||
            lower.contains("does not exist")
    }
}

class VoiceSearch(private val tv: TvShell) {
    suspend fun detectTarget(): VoiceTarget? {
        val out = tv.run(Commands.LIST_ENABLED)
        val enabled = Parse.packages(out)
        if (enabled.isNotEmpty()) return VoiceSearchRouting.pickTarget(enabled)
        // Fallback for TVs/shells that don't support `-e` properly.
        val all = Parse.packages(tv.run(Commands.LIST_PACKAGES))
        val disabled = Parse.packages(tv.run(Commands.LIST_DISABLED))
        return VoiceSearchRouting.pickTarget(all - disabled)
    }

    suspend fun search(rawQuery: String): VoiceSearchResult {
        val cleaned = VoiceSearchRouting.cleanQuery(rawQuery)
        if (cleaned.isEmpty()) return VoiceSearchResult.EmptyQuery
        val target = detectTarget() ?: return VoiceSearchResult.NoPlayerInstalled
        val out = tv.run(VoiceSearchRouting.buildSearchCommand(target.pkg, cleaned))
        if (!VoiceSearchRouting.isLaunchError(out)) {
            return VoiceSearchResult.Opened(cleaned, target)
        }
        if (target.kind == VoiceTargetKind.SMARTTUBE) {
            val altOut = tv.run(VoiceSearchRouting.buildSmartTubeSchemeCommand(target.pkg, cleaned))
            if (!VoiceSearchRouting.isLaunchError(altOut)) {
                return VoiceSearchResult.Opened(cleaned, target)
            }
            return VoiceSearchResult.Failed(altOut.trim().ifEmpty { out.trim() })
        }
        return VoiceSearchResult.Failed(out.trim())
    }
}
