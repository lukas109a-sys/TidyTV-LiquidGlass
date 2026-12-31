package com.tidytv.clone.ui

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tidytv.clone.adb.TvAdbManager
import com.tidytv.clone.adb.TvDiscovery
import com.tidytv.clone.model.AppScreen
import com.tidytv.clone.model.CleanCategory
import com.tidytv.clone.model.DiscoveredTv
import com.tidytv.clone.model.TvDeviceInfo
import com.tidytv.clone.model.TvPackageInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class TvViewModel(application: Application) : AndroidViewModel(application) {

    private val adb = TvAdbManager(application.applicationContext)

    var screen by mutableStateOf(AppScreen.CONNECT)
        private set
    var isBusy by mutableStateOf(false)
        private set
    var busyMessage by mutableStateOf("")
        private set
    var statusToast by mutableStateOf<String?>(null)
        private set

    var discoveredTvs by mutableStateOf<List<DiscoveredTv>>(emptyList())
        private set
    var isScanning by mutableStateOf(false)
        private set
    var manualIp by mutableStateOf("192.168.0.")

    var deviceInfo by mutableStateOf<TvDeviceInfo?>(null)
        private set
    var packages by mutableStateOf<List<TvPackageInfo>>(emptyList())
        private set
    var dnsAdBlockEnabled by mutableStateOf(false)
        private set

    var selectedCleanCategories by mutableStateOf(
        setOf(CleanCategory.ADS, CleanCategory.PREINSTALLED)
    )
        private set
    var selectedStreamingToDisable by mutableStateOf<Set<String>>(emptySet())
        private set

    var favoritePackages by mutableStateOf(
        listOf(
            "com.netflix.ninja",
            "com.google.android.youtube.tv",
            "com.amazon.amazonvideo.livingroom",
            "com.disney.disneyplus"
        )
    )
        private set

    var sentFilesLog by mutableStateOf<List<String>>(emptyList())
        private set

    val disabledPackagesCount: Int
        get() = packages.count { !it.isEnabled }

    fun navigate(target: AppScreen) {
        screen = target
    }

    fun clearToast() {
        statusToast = null
    }

    fun scanNetwork() {
        viewModelScope.launch {
            isScanning = true
            discoveredTvs = TvDiscovery.scanSubnet(getApplication())
            isScanning = false
            if (discoveredTvs.isEmpty()) {
                statusToast = "Nenhuma TV encontrada automaticamente. Use o IP manual."
            }
        }
    }

    fun connectToTv(ip: String) {
        val cleanIp = ip.trim()
        if (cleanIp.isBlank()) {
            statusToast = "Digite o endereço IP da Smart TV."
            return
        }
        viewModelScope.launch {
            isBusy = true
            busyMessage = "Conectando em $cleanIp... Autorize a Depuração USB na TV!"
            val result = adb.connect(cleanIp)
            result.onSuccess { info ->
                deviceInfo = info
                refreshTvState()
                screen = AppScreen.DASHBOARD
                statusToast = "Conectado à ${info.model}!"
            }.onFailure { err ->
                statusToast = "Falha ao conectar: ${err.message ?: "verifique o IP e a Depuração USB"}"
            }
            isBusy = false
            busyMessage = ""
        }
    }

    fun disconnect() {
        adb.disconnect()
        deviceInfo = null
        packages = emptyList()
        screen = AppScreen.CONNECT
    }

    fun refreshTvState() {
        viewModelScope.launch {
            runCatching {
                deviceInfo = adb.fetchDeviceInfo(deviceInfo?.model)
                packages = adb.listPackages()
                dnsAdBlockEnabled = adb.isAdBlockDnsEnabled()
            }
        }
    }

    fun toggleCleanCategory(cat: CleanCategory) {
        selectedCleanCategories = if (cat in selectedCleanCategories) {
            selectedCleanCategories - cat
        } else {
            selectedCleanCategories + cat
        }
    }

    fun toggleStreamingPackage(pkg: String) {
        selectedStreamingToDisable = if (pkg in selectedStreamingToDisable) {
            selectedStreamingToDisable - pkg
        } else {
            selectedStreamingToDisable + pkg
        }
    }

    fun getCleanCandidates(): List<TvPackageInfo> {
        return packages.filter { pkg ->
            pkg.isEnabled && (
                (pkg.category != null && pkg.category != CleanCategory.STREAMING && pkg.category in selectedCleanCategories) ||
                (pkg.packageName in selectedStreamingToDisable)
            )
        }
    }

    fun runTidyUpClean() {
        val targets = getCleanCandidates()
        if (targets.isEmpty()) return
        viewModelScope.launch {
            isBusy = true
            var count = 0
            targets.forEach { app ->
                busyMessage = "Desativando ${app.label}..."
                runCatching {
                    adb.disablePackage(app.packageName)
                    count++
                }
            }
            selectedStreamingToDisable = emptySet()
            refreshTvState()
            isBusy = false
            busyMessage = ""
            statusToast = "$count aplicativos desativados com segurança!"
        }
    }

    fun setPackageEnabled(pkg: String, enable: Boolean) {
        viewModelScope.launch {
            isBusy = true
            busyMessage = if (enable) "Reativando $pkg..." else "Desativando $pkg..."
            runCatching {
                if (enable) adb.enablePackage(pkg) else adb.disablePackage(pkg)
            }
            refreshTvState()
            isBusy = false
            busyMessage = ""
            statusToast = if (enable) "Aplicativo reativado!" else "Aplicativo desativado!"
        }
    }

    fun uninstallPackage(pkg: String) {
        viewModelScope.launch {
            isBusy = true
            busyMessage = "Desinstalando $pkg..."
            runCatching { adb.uninstallPackage(pkg) }
            refreshTvState()
            isBusy = false
            busyMessage = ""
            statusToast = "Aplicativo desinstalado."
        }
    }

    fun sendKey(keyCode: Int) {
        viewModelScope.launch {
            runCatching { adb.sendKeyEvent(keyCode) }
        }
    }

    fun sendText(text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            runCatching { adb.sendText(text) }
            statusToast = "Texto enviado para a TV"
        }
    }

    fun launchApp(pkg: String) {
        viewModelScope.launch {
            runCatching { adb.launchApp(pkg) }
        }
    }

    fun openLauncherInStore(pkg: String, label: String) {
        viewModelScope.launch {
            runCatching { adb.openPlayStorePackage(pkg) }
            statusToast = "Abrindo $label na Play Store da TV..."
        }
    }

    fun applyBundledLauncher(mode: String) {
        viewModelScope.launch {
            isBusy = true
            busyMessage = "Instalando e ativando launcher ($mode)..."
            val res = runCatching {
                adb.installAndActivateBundledLauncher(mode) { step ->
                    busyMessage = step
                }
            }
            res.onSuccess {
                refreshTvState()
                statusToast = "Nova tela inicial ($mode) ativada na TV!"
            }.onFailure { err ->
                statusToast = "Erro ao instalar launcher: ${err.message}. Rode :app:bundleTvLauncher no build."
            }
            isBusy = false
            busyMessage = ""
        }
    }

    fun restoreOriginalLauncher() {
        viewModelScope.launch {
            isBusy = true
            busyMessage = "Restaurando tela inicial padrão..."
            runCatching { adb.restoreOriginalLauncher() }
            refreshTvState()
            isBusy = false
            busyMessage = ""
            statusToast = "Tela inicial original restaurada!"
        }
    }

    fun freeUpCache() {
        viewModelScope.launch {
            isBusy = true
            busyMessage = "Limpando cache de todos os apps..."
            runCatching { adb.trimCaches() }
            refreshTvState()
            isBusy = false
            busyMessage = ""
            statusToast = "Cache limpo com sucesso!"
        }
    }

    fun toggleAdBlockDns() {
        viewModelScope.launch {
            val target = !dnsAdBlockEnabled
            isBusy = true
            busyMessage = if (target) "Ativando DNS bloqueador..." else "Restaurando DNS padrão..."
            runCatching { adb.setAdBlockDns(target) }
            dnsAdBlockEnabled = target
            isBusy = false
            busyMessage = ""
            statusToast = if (target) "Bloqueio de anúncios via DNS ativado!" else "DNS padrão restaurado."
        }
    }

    fun restoreAll() {
        viewModelScope.launch {
            isBusy = true
            busyMessage = "Restaurando todas as alterações..."
            val restored = runCatching { adb.restoreAllBackup() }.getOrDefault(0)
            refreshTvState()
            isBusy = false
            busyMessage = ""
            statusToast = "Restauração concluída ($restored pacotes reativados)."
        }
    }

    fun sendFileUri(uri: Uri) {
        viewModelScope.launch {
            isBusy = true
            busyMessage = "Enviando arquivo para a Smart TV..."
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val cr = getApplication<Application>().contentResolver
                    var fileName = "arquivo_enviado"
                    cr.query(uri, null, null, null, null)?.use { cursor ->
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (cursor.moveToFirst() && idx >= 0) {
                            fileName = cursor.getString(idx)
                        }
                    }
                    val tempFile = File(getApplication<Application>().cacheDir, fileName)
                    cr.openInputStream(uri)?.use { input ->
                        tempFile.outputStream().use { output -> input.copyTo(output) }
                    }
                    adb.pushFile(tempFile, fileName)
                    tempFile.delete()
                    fileName
                }
            }
            res.onSuccess { name ->
                sentFilesLog = listOf("$name → /sdcard/Download/$name") + sentFilesLog
                statusToast = "Enviado: $name"
            }.onFailure { err ->
                statusToast = "Erro ao enviar arquivo: ${err.message}"
            }
            isBusy = false
            busyMessage = ""
        }
    }
}
