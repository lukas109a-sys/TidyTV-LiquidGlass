package com.tidytv.clone.model

enum class AppScreen {
    CONNECT,
    GUIDE,
    DASHBOARD,
    TIDY_UP,
    HOME_SCREEN,
    REMOTE,
    SEND_FILES,
    APPS,
    CHECK_TV,
    FREE_UP,
    BLOCK_ADS,
    RESTORE
}

enum class CleanCategory(val title: String, val subtitle: String) {
    ADS("Anúncios e rastreamento", "Telemetria, recomendações patrocinadas e banners"),
    PREINSTALLED("Pré-instalados (Bloatware)", "Apps OEM de fábrica e demos desnecessários"),
    VOICE("Assistente de voz", "Desmarque se você usa pesquisa por voz no controle"),
    FIRMWARE("Atualizações de sistema (OTA)", "Opcional — recomendado deixar desmarcado"),
    STREAMING("Apps de streaming", "Escolha apenas os que você não utiliza")
}

data class TvDeviceInfo(
    val ip: String,
    val model: String = "Android TV",
    val manufacturer: String = "Smart TV",
    val androidVersion: String = "",
    val freeStorageText: String = "--",
    val freeRamText: String = "--",
    val totalRamMb: Int = 0,
    val freeRamMb: Int = 0
)

data class TvPackageInfo(
    val packageName: String,
    val label: String,
    val isSystem: Boolean,
    val isEnabled: Boolean,
    val category: CleanCategory? = null
)

data class DiscoveredTv(
    val ip: String,
    val port: Int = 5555,
    val label: String = "Android TV / Google TV"
)

object KnownTvPackages {
    val adsPackages = setOf(
        "com.google.android.tvrecommendations",
        "com.google.android.partnersetup",
        "com.google.android.feedback",
        "com.google.android.gms.feedback",
        "com.tcl.tbrowser",
        "com.tcl.partnercustomizer",
        "com.tcl.overseas.appshow",
        "com.android.tv.settings.overlay"
    )

    val preinstalledBloat = setOf(
        "com.google.android.backdrop",
        "com.android.dreams.basic",
        "com.tcl.emanual",
        "com.tcl.demo",
        "com.tcl.gallery",
        "com.sony.dtv.demomode"
    )

    val voicePackages = setOf(
        "com.google.android.katniss"
    )

    val firmwarePackages = setOf(
        "com.google.android.gms.update",
        "com.tcl.ota"
    )

    val streamingPackages = mapOf(
        "com.netflix.ninja" to "Netflix",
        "com.amazon.amazonvideo.livingroom" to "Prime Video",
        "com.disney.disneyplus" to "Disney+",
        "com.wbd.stream" to "Max",
        "com.google.android.youtube.tv" to "YouTube",
        "com.google.android.youtube.tvmusic" to "YouTube Music",
        "com.valvesoftware.steamlink" to "Steam Link",
        "com.globo.globotv" to "Globoplay",
        "com.spotify.tv.android" to "Spotify"
    )

    val defaultLaunchers = listOf(
        "com.google.android.apps.tv.launcherx",
        "com.google.android.tvlauncher"
    )

    fun friendlyName(pkg: String): String {
        streamingPackages[pkg]?.let { return it }
        val last = pkg.substringAfterLast('.')
        return last.replaceFirstChar { it.uppercase() }
    }

    fun classify(pkg: String): CleanCategory? = when {
        pkg in adsPackages || pkg.contains("adservice", true) || pkg.contains("analytics", true) -> CleanCategory.ADS
        pkg in preinstalledBloat || pkg.contains("demo", true) || pkg.contains("emanual", true) -> CleanCategory.PREINSTALLED
        pkg in voicePackages -> CleanCategory.VOICE
        pkg in firmwarePackages -> CleanCategory.FIRMWARE
        pkg in streamingPackages -> CleanCategory.STREAMING
        else -> null
    }
}
