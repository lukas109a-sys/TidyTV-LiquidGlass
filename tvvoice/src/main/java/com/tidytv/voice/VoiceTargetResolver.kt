package com.tidytv.voice

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import java.net.URLEncoder

enum class TargetKind(val label: String) {
    SMARTTUBE("SmartTube"),
    YOUTUBE("YouTube"),
}

data class ResolvedTarget(val pkg: String, val kind: TargetKind)

object VoiceTargetResolver {
    private val SMARTTUBE_PACKAGES = listOf(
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

    private val YOUTUBE_PACKAGES = listOf(
        "com.google.android.youtube.tv",
        "com.amazon.firetv.youtube",
        "com.google.android.youtube.tvmusic",
        "com.google.android.youtube",
    )

    private const val SMARTTUBE_SEARCH_ACTIVITY =
        "com.liskovsoft.smartyoutubetv2.tv.launchers.SearchLauncherActivity"

    private val LEADING_COMMAND = Regex(
        "^(?:por\\s+favor\\s+)?(?:quero\\s+)?(?:procurar|procure|buscar|busque|pesquisar|pesquise|tocar|toque|colocar|coloque|abrir|abra|assistir|ouvir|ver|mostrar|mostra)\\s+(?:por\\s+)?",
        RegexOption.IGNORE_CASE,
    )

    private val TRAILING_PLAYER = Regex(
        "\\s+(?:no|na|pelo|pela)\\s+(?:smart\\s*tube|youtube(?:\\s+music)?)(?:\\s+por\\s+favor)?\\s*$",
        RegexOption.IGNORE_CASE,
    )

    fun cleanQuery(raw: String): String {
        val trimmed = raw.trim().replace(Regex("\\s+"), " ")
        if (trimmed.isEmpty()) return ""
        var cleaned = trimmed.replace(TRAILING_PLAYER, "").trim()
        val withoutVerb = cleaned.replace(LEADING_COMMAND, "").trim()
        if (withoutVerb.isNotEmpty()) cleaned = withoutVerb
        return cleaned.trim()
    }

    fun resolve(context: Context): ResolvedTarget? {
        val pm = context.packageManager
        for (pkg in SMARTTUBE_PACKAGES) {
            if (isEnabled(pm, pkg)) return ResolvedTarget(pkg, TargetKind.SMARTTUBE)
        }
        val extraSmartTube = runCatching {
            @Suppress("DEPRECATION")
            pm.getInstalledApplications(0)
                .filter { it.enabled }
                .map { it.packageName }
                .filter {
                    val lower = it.lowercase()
                    lower.contains("smarttube") || lower.contains("teamsmart.videomanager")
                }
                .sorted()
                .firstOrNull()
        }.getOrNull()
        if (extraSmartTube != null) {
            return ResolvedTarget(extraSmartTube, TargetKind.SMARTTUBE)
        }
        for (pkg in YOUTUBE_PACKAGES) {
            if (isEnabled(pm, pkg)) return ResolvedTarget(pkg, TargetKind.YOUTUBE)
        }
        return null
    }

    private fun isEnabled(pm: PackageManager, pkg: String): Boolean = runCatching {
        pm.getApplicationInfo(pkg, 0).enabled
    }.getOrDefault(false)

    fun openSearch(context: Context, rawQuery: String): ResolvedTarget? {
        val query = cleanQuery(rawQuery)
        if (query.isEmpty()) return null
        val target = resolve(context) ?: return null
        val encoded = URLEncoder.encode(query, "UTF-8")

        val webIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.youtube.com/results?search_query=$encoded"),
        ).apply {
            setPackage(target.pkg)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        if (tryStart(context, webIntent)) return target

        if (target.kind == TargetKind.SMARTTUBE) {
            val schemeIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("youtube://search?query=$encoded&isVoice=true"),
            ).apply {
                setPackage(target.pkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            if (tryStart(context, schemeIntent)) return target
        }

        return if (openDirectSearchUi(context, target)) target else null
    }

    fun openDirectSearchUi(context: Context, target: ResolvedTarget? = resolve(context)): Boolean {
        val t = target ?: return false
        if (t.kind == TargetKind.SMARTTUBE) {
            val searchActivity = Intent(Intent.ACTION_MAIN).apply {
                component = ComponentName(t.pkg, SMARTTUBE_SEARCH_ACTIVITY)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (tryStart(context, searchActivity)) return true

            val voiceUri = Intent(Intent.ACTION_VIEW, Uri.parse("youtube://search?query=&isVoice=true")).apply {
                setPackage(t.pkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (tryStart(context, voiceUri)) return true
        }
        val pm = context.packageManager
        val launch = pm.getLeanbackLaunchIntentForPackage(t.pkg)
            ?: pm.getLaunchIntentForPackage(t.pkg)
            ?: return false
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return tryStart(context, launch)
    }

    private fun tryStart(context: Context, intent: Intent): Boolean = runCatching {
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}
