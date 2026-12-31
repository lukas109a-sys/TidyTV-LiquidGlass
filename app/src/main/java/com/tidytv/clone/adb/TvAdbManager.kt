package com.tidytv.clone.adb

import android.content.Context
import com.tidytv.clone.model.KnownTvPackages
import com.tidytv.clone.model.TvDeviceInfo
import com.tidytv.clone.model.TvPackageInfo
import dadb.AdbKeyPair
import dadb.Dadb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class TvAdbManager(private val context: Context) {

    private var dadb: Dadb? = null
    private var currentIp: String = ""

    private val prefs = context.getSharedPreferences("tidytv_backup", Context.MODE_PRIVATE)

    companion object {
        const val BUNDLED_LAUNCHER_PKG = "com.tidytv.launcher"
        const val BUNDLED_LAUNCHER_ACTIVITY = "com.tidytv.launcher/.TvLauncherActivity"
    }

    private fun getOrCreateKeyPair(): AdbKeyPair {
        val privFile = File(context.filesDir, "adbkey")
        val pubFile = File(context.filesDir, "adbkey.pub")
        if (!privFile.exists() || !pubFile.exists()) {
            AdbKeyPair.generate(privFile, pubFile)
        }
        return AdbKeyPair.read(privFile, pubFile)
    }

    suspend fun connect(ip: String, port: Int = 5555): Result<TvDeviceInfo> = withContext(Dispatchers.IO) {
        runCatching {
            disconnect()
            val keyPair = getOrCreateKeyPair()
            val connection = Dadb.create(ip, port, keyPair)
            val model = connection.shell("getprop ro.product.model").output.trim().ifBlank { "Android TV" }
            dadb = connection
            currentIp = ip
            fetchDeviceInfo(model)
        }
    }

    fun disconnect() {
        try { dadb?.close() } catch (_: Exception) {}
        dadb = null
        currentIp = ""
    }

    suspend fun shell(command: String): String = withContext(Dispatchers.IO) {
        val conn = dadb ?: throw IllegalStateException("TV desconectada")
        conn.shell(command).output.trim()
    }

    suspend fun fetchDeviceInfo(cachedModel: String? = null): TvDeviceInfo = withContext(Dispatchers.IO) {
        val model = cachedModel ?: shell("getprop ro.product.model").ifBlank { "GoogleTV" }
        val manufacturer = shell("getprop ro.product.manufacturer").ifBlank { "Smart TV" }
        val androidVer = shell("getprop ro.build.version.release")
        val freeStorage = parseDfAvailable(shell("df -h /data"))
        val (totalMb, freeMb) = parseMemInfo(shell("cat /proc/meminfo"))

        TvDeviceInfo(
            ip = currentIp,
            model = model,
            manufacturer = manufacturer,
            androidVersion = androidVer,
            freeStorageText = "$freeStorage free",
            freeRamText = "$freeMb MB RAM free",
            totalRamMb = totalMb,
            freeRamMb = freeMb
        )
    }

    suspend fun listPackages(): List<TvPackageInfo> = withContext(Dispatchers.IO) {
        val userPkgs = shell("pm list packages -3")
            .lines().mapNotNull { it.removePrefix("package:").trim().takeIf(String::isNotEmpty) }.toSet()
        val sysPkgs = shell("pm list packages -s")
            .lines().mapNotNull { it.removePrefix("package:").trim().takeIf(String::isNotEmpty) }.toSet()
        val disabledPkgs = shell("pm list packages -d")
            .lines().mapNotNull { it.removePrefix("package:").trim().takeIf(String::isNotEmpty) }.toSet()

        (userPkgs + sysPkgs).sorted().map { pkg ->
            TvPackageInfo(
                packageName = pkg,
                label = KnownTvPackages.friendlyName(pkg),
                isSystem = pkg in sysPkgs,
                isEnabled = pkg !in disabledPkgs,
                category = KnownTvPackages.classify(pkg)
            )
        }
    }

    suspend fun disablePackage(pkg: String): String = withContext(Dispatchers.IO) {
        val out = shell("pm disable-user --user 0 $pkg")
        saveDisabledBackup(pkg)
        out
    }

    suspend fun enablePackage(pkg: String): String = withContext(Dispatchers.IO) {
        val out = shell("pm enable $pkg")
        removeDisabledBackup(pkg)
        out
    }

    suspend fun uninstallPackage(pkg: String): String = withContext(Dispatchers.IO) {
        shell("pm uninstall --user 0 $pkg")
    }

    suspend fun sendKeyEvent(keyCode: Int) = withContext(Dispatchers.IO) {
        shell("input keyevent $keyCode")
    }

    suspend fun sendText(text: String) = withContext(Dispatchers.IO) {
        val escaped = text.replace(" ", "%s").replace("\"", "\\\"")
        shell("input text \"$escaped\"")
    }

    suspend fun launchApp(pkg: String) = withContext(Dispatchers.IO) {
        shell("monkey -p $pkg -c android.intent.category.LEANBACK_LAUNCHER 1")
    }

    suspend fun trimCaches(): String = withContext(Dispatchers.IO) {
        shell("pm trim-caches 999G")
    }

    suspend fun setAdBlockDns(enabled: Boolean): String = withContext(Dispatchers.IO) {
        if (enabled) {
            shell("settings put global private_dns_mode hostname")
            shell("settings put global private_dns_specifier dns.adguard-dns.com")
        } else {
            shell("settings put global private_dns_mode off")
        }
    }

    suspend fun isAdBlockDnsEnabled(): Boolean = withContext(Dispatchers.IO) {
        val mode = shell("settings get global private_dns_mode")
        val spec = shell("settings get global private_dns_specifier")
        mode == "hostname" && spec.contains("adguard", ignoreCase = true)
    }

    suspend fun openPlayStorePackage(pkg: String) = withContext(Dispatchers.IO) {
        shell("am start -a android.intent.action.VIEW -d market://details?id=$pkg")
    }

    /**
     * Installs the bundled TidyTV Launcher APK directly to the Smart TV over ADB,
     * disables the stock OEM launcher (keeping backup), sets our launcher as HOME,
     * and applies the selected visual mode ("simple" or "appletv").
     */
    suspend fun installAndActivateBundledLauncher(mode: String, onProgress: (String) -> Unit) = withContext(Dispatchers.IO) {
        val conn = dadb ?: throw IllegalStateException("TV desconectada")

        onProgress("Verificando launcher na Smart TV...")
        val installed = shell("pm list packages $BUNDLED_LAUNCHER_PKG").contains(BUNDLED_LAUNCHER_PKG)

        if (!installed) {
            onProgress("Enviando e instalando TidyTV Launcher na TV...")
            val tempApk = File(context.cacheDir, "tvlauncher.apk")
            context.assets.open("tvlauncher.apk").use { input ->
                tempApk.outputStream().use { output -> input.copyTo(output) }
            }
            conn.install(tempApk)
            tempApk.delete()
        }

        runCatching { enablePackage(BUNDLED_LAUNCHER_PKG) }

        onProgress("Desativando launcher padrão (com backup)...")
        KnownTvPackages.defaultLaunchers.forEach { stock ->
            runCatching { disablePackage(stock) }
        }

        onProgress("Definindo modo $mode como tela inicial...")
        runCatching { shell("cmd package set-home-activity $BUNDLED_LAUNCHER_ACTIVITY") }
        shell("am start -n $BUNDLED_LAUNCHER_ACTIVITY --es launcher_mode $mode")
    }

    suspend fun restoreOriginalLauncher() = withContext(Dispatchers.IO) {
        KnownTvPackages.defaultLaunchers.forEach { stock ->
            runCatching { enablePackage(stock) }
        }
        runCatching { disablePackage(BUNDLED_LAUNCHER_PKG) }
        KnownTvPackages.defaultLaunchers.forEach { stock ->
            runCatching { shell("cmd package set-home-activity $stock") }
        }
        sendKeyEvent(3) // HOME
    }

    suspend fun pushFile(localFile: File, remoteName: String) = withContext(Dispatchers.IO) {
        val conn = dadb ?: throw IllegalStateException("TV desconectada")
        conn.push(localFile, "/sdcard/Download/$remoteName")
    }

    suspend fun restoreAllBackup(): Int = withContext(Dispatchers.IO) {
        val saved = getBackedUpDisabledPackages().toList()
        saved.forEach { pkg -> runCatching { enablePackage(pkg) } }
        runCatching { restoreOriginalLauncher() }
        runCatching { setAdBlockDns(false) }
        saved.size
    }

    fun getBackedUpDisabledPackages(): Set<String> {
        return prefs.getStringSet("disabled_pkgs", emptySet())?.toSet() ?: emptySet()
    }

    private fun saveDisabledBackup(pkg: String) {
        val next = getBackedUpDisabledPackages().toMutableSet()
        next.add(pkg)
        prefs.edit().putStringSet("disabled_pkgs", next).apply()
    }

    private fun removeDisabledBackup(pkg: String) {
        val next = getBackedUpDisabledPackages().toMutableSet()
        next.remove(pkg)
        prefs.edit().putStringSet("disabled_pkgs", next).apply()
    }

    private fun parseDfAvailable(dfOut: String): String {
        val lines = dfOut.lines().filter { it.isNotBlank() }
        if (lines.size >= 2) {
            val cols = lines.last().trim().split(Regex("\\s+"))
            if (cols.size >= 4) return cols[3]
        }
        return "--"
    }

    private fun parseMemInfo(memOut: String): Pair<Int, Int> {
        var totalKb = 0
        var availKb = 0
        memOut.lines().forEach { line ->
            if (line.startsWith("MemTotal:")) {
                totalKb = line.replace(Regex("[^0-9]"), "").toIntOrNull() ?: 0
            } else if (line.startsWith("MemAvailable:") || (availKb == 0 && line.startsWith("MemFree:"))) {
                availKb = line.replace(Regex("[^0-9]"), "").toIntOrNull() ?: 0
            }
        }
        return Pair(totalKb / 1024, availKb / 1024)
    }
}
