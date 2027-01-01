package dev.tidytv.core.ops

enum class DesktopProfile {
    /** Openbox + Tint2 taskbar + PCManFM at 1280x720 (~60 MB RAM, ideal for 2 GB TV boxes). */
    ULTRA_LIGHT,
    /** XFCE4 at 1280x720 with software compositor/shadows disabled. */
    XFCE_OPTIMIZED,
}

data class FocusBoostResult(
    val ramBeforeMb: Int?,
    val ramAfterMb: Int?,
    val stoppedApps: Int,
) {
    val freedMb: Int
        get() = if (ramBeforeMb != null && ramAfterMb != null) (ramAfterMb - ramBeforeMb).coerceAtLeast(0) else 0
}

data class LinuxDesktopState(
    val abi: String,
    val freeStorageMb: Int?,
    val freeRamMb: Int?,
    val sdk: Int,
    val termuxInstalled: Boolean,
    val x11Installed: Boolean,
    val bootstrapReady: Boolean,
    val desktopInstalled: Boolean,
    val ultraLightInstalled: Boolean = false,
    val desktopRunning: Boolean = false,
) {
    val lowStorage: Boolean get() = freeStorageMb != null && freeStorageMb < MIN_RECOMMENDED_MB
    val readyToLaunch: Boolean get() = termuxInstalled && x11Installed && (desktopInstalled || ultraLightInstalled)

    companion object {
        const val MIN_RECOMMENDED_MB = 2048
    }
}

sealed interface LinuxDesktopOutcome {
    /** APKs installed, TV optimized, and interactive installer launched visibly on the TV. */
    data class InstallerStarted(val state: LinuxDesktopState) : LinuxDesktopOutcome
    data class Launched(val state: LinuxDesktopState, val boost: FocusBoostResult? = null) : LinuxDesktopOutcome
    data class Exited(val state: LinuxDesktopState) : LinuxDesktopOutcome
    data class Uninstalled(val state: LinuxDesktopState) : LinuxDesktopOutcome
    data class Failed(val reason: String) : LinuxDesktopOutcome
    data object Disconnected : LinuxDesktopOutcome
}

/**
 * Installs and manages a native Linux Desktop (Termux + Termux:X11 + Ultra-Light Openbox/Tint2 or
 * optimized XFCE4 + RAM-diet Firefox) on Android TV / TV Boxes over ADB.
 *
 * Includes "PC Focus Mode" which suspends/force-stops heavy background TV apps and switches
 * Termux:X11 to crisp 1280x720 HD so low-RAM TV boxes stay smooth and responsive.
 */
class LinuxDesktop(
    private val tv: TvShell,
    private val log: ActionLog,
    private val clock: () -> Long = System::currentTimeMillis,
    private val sleep: suspend (Long) -> Unit = { kotlinx.coroutines.delay(it) },
) {
    suspend fun read(): LinuxDesktopState {
        val abi = tv.run("getprop ro.product.cpu.abi").trim().ifEmpty { "arm64-v8a" }
        val sdk = tv.run("getprop ro.build.version.sdk").trim().toIntOrNull() ?: 0
        val freeStorageMb = readFreeStorageMb()
        val freeRamMb = readFreeRamMb()

        val termuxInstalled = TERMUX_PKG in Parse.packages(tv.run(Commands.isInstalled(TERMUX_PKG)))
        val x11Installed = X11_PKG in Parse.packages(tv.run(Commands.isInstalled(X11_PKG)))
        val bootstrapReady = if (termuxInstalled) checkTermuxFile("-x $TERMUX_BASH") else false
        val desktopInstalled = if (bootstrapReady) checkTermuxFile("-f $READY_MARKER") else false
        val ultraLightInstalled = if (bootstrapReady) checkTermuxFile("-x $OPENBOX_BIN") else false
        val desktopRunning = if (termuxInstalled) {
            tv.run("pidof termux-x11 2>/dev/null || true").trim().isNotEmpty()
        } else {
            false
        }

        return LinuxDesktopState(
            abi = abi,
            freeStorageMb = freeStorageMb,
            freeRamMb = freeRamMb,
            sdk = sdk,
            termuxInstalled = termuxInstalled,
            x11Installed = x11Installed,
            bootstrapReady = bootstrapReady,
            desktopInstalled = desktopInstalled,
            ultraLightInstalled = ultraLightInstalled,
            desktopRunning = desktopRunning,
        )
    }

    /**
     * Frees maximum RAM on the TV Box right before entering Linux Desktop:
     * kills cached processes, force-stops heavy streaming/launcher/assistant apps, raises LMK
     * background eviction pressure, and disables Android transition animations.
     * Never stops SystemUI, Settings, Bluetooth/Input, Termux, or Termux:X11.
     */
    suspend fun activatePcFocusMode(): FocusBoostResult {
        val beforeRam = readFreeRamMb()
        val installed = Parse.packages(tv.run(Commands.LIST_ENABLED))
        runCatching { tv.run("am kill-all") }

        var stopped = 0
        for (pkg in HEAVY_TV_APPS) {
            if (pkg in installed) {
                runCatching { tv.run("am force-stop $pkg") }
                stopped++
            }
        }

        runCatching { tv.run("cmd activity memory-factor CRITICAL") }
        runCatching { tv.run("dumpsys deviceidle whitelist +$TERMUX_PKG") }
        runCatching { tv.run("dumpsys deviceidle whitelist +$X11_PKG") }
        runCatching { tv.run("cmd appops set $TERMUX_PKG RUN_ANY_IN_BACKGROUND allow") }
        runCatching { tv.run("cmd appops set $X11_PKG RUN_ANY_IN_BACKGROUND allow") }

        // Pause Android window animations while PC mode is active (restored on exitPcMode).
        for (scale in ANIMATION_SCALES) {
            recordAndPutSetting("global", scale, "0")
        }

        sleep(400)
        val afterRam = readFreeRamMb()
        return FocusBoostResult(ramBeforeMb = beforeRam, ramAfterMb = afterRam, stoppedApps = stopped)
    }

    /**
     * Stops the Linux desktop processes to release 100% of their RAM back to the TV Box,
     * restores Android memory pressure & animations, and returns to the TV Home screen.
     */
    suspend fun exitPcMode(): LinuxDesktopOutcome = try {
        runCatching { tv.run("am force-stop $X11_PKG") }
        runCatching { tv.run("am force-stop $TERMUX_PKG") }
        runCatching { tv.run("cmd activity memory-factor RESET") }
        for (scale in ANIMATION_SCALES) {
            runCatching { tv.run(Settings.put("global", scale, "1.0")) }
        }
        runCatching { tv.run(Commands.KEY_HOME) }
        LinuxDesktopOutcome.Exited(read())
    } catch (e: TvConnectionLost) {
        LinuxDesktopOutcome.Disconnected
    }

    suspend fun installAndSetup(
        downloadApk: suspend (url: String, label: String) -> ByteArray?,
        onProgress: (String) -> Unit = {},
    ): LinuxDesktopOutcome = try {
        val initial = read()

        // 1. Install official GitHub Termux matching the TV's CPU architecture
        if (!initial.termuxInstalled) {
            onProgress("Baixando Termux oficial (${initial.abi})…")
            val termuxUrl = termuxUrlForAbi(initial.abi)
            val apk = downloadApk(termuxUrl, "Termux (${initial.abi})")
                ?: return LinuxDesktopOutcome.Failed("Não foi possível baixar o Termux do GitHub. Verifique a internet do celular.")
            onProgress("Instalando Termux na TV…")
            installApk(apk, TERMUX_PKG, TERMUX_APK_TMP)?.let { return LinuxDesktopOutcome.Failed(it) }
        }

        // 2. Install official Termux:X11 display server
        if (!initial.x11Installed) {
            onProgress("Baixando Termux:X11 (tela gráfica)…")
            val x11Apk = downloadApk(TERMUX_X11_URL, "Termux:X11")
                ?: return LinuxDesktopOutcome.Failed("Não foi possível baixar o Termux:X11 do GitHub. Verifique a internet do celular.")
            onProgress("Instalando Termux:X11 na TV…")
            installApk(x11Apk, X11_PKG, X11_APK_TMP)?.let { return LinuxDesktopOutcome.Failed(it) }
        }

        // 3. Optimize Android TV for Linux desktop (Android 12+ Phantom Process Killer, Doze, Freeform)
        onProgress("Otimizando a TV Box para rodar Linux sem travar…")
        applyTvOptimizations(initial.sdk)

        // 4. Launch Termux once so it unpacks its built-in Linux bootstrap automatically
        if (!checkTermuxFile("-x $TERMUX_BASH")) {
            onProgress("Inicializando sistema base do Termux na TV…")
            tv.run("am start -n $TERMUX_ACTIVITY")
            var ready = false
            for (attempt in 1..20) {
                sleep(2_000)
                if (checkTermuxFile("-x $TERMUX_BASH")) {
                    ready = true
                    break
                }
            }
            if (!ready) {
                return LinuxDesktopOutcome.Failed(
                    "O Termux ainda está inicializando na TV. Aguarde a tela preta de terminal aparecer na TV e toque em Instalar novamente.",
                )
            }
        }

        // 5. Write termux.properties + Ultra-Light Openbox/Tint2 + optimized XFCE scripts
        onProgress("Gravando instalador Ultra-Leve (720p + Openbox + XFCE) na TV…")
        if (!writeAllScripts()) {
            return LinuxDesktopOutcome.Failed(
                "Não foi possível gravar os scripts dentro do Termux. Se você tinha um Termux antigo da Play Store/F-Droid instalado, remova-o primeiro e tente novamente.",
            )
        }

        // Restart Termux cleanly so allow-external-apps=true takes effect immediately
        tv.run("am force-stop $TERMUX_PKG")
        sleep(800)
        tv.run("am start -n $TERMUX_ACTIVITY")
        sleep(1_500)

        // 6. Start the visible installer right on the TV screen
        onProgress("Iniciando instalação do Desktop Linux Ultra-Leve na TV…")
        runInTermux("$TERMUX_HOME/install-desktop.sh", background = false)

        LinuxDesktopOutcome.InstallerStarted(read())
    } catch (e: TvConnectionLost) {
        LinuxDesktopOutcome.Disconnected
    }

    /**
     * Fast ~20-second upgrade for TVs that already installed v2.2.0:
     * adds Openbox + Tint2 + PCManFM (~12 MB), applies Firefox RAM diet, turns off XFCE compositor,
     * configures 720p HD resolution, and launches Ultra-Light PC mode immediately.
     */
    suspend fun installUltraLightUpgrade(onProgress: (String) -> Unit = {}): LinuxDesktopOutcome = try {
        val state = read()
        if (!state.termuxInstalled || !state.x11Installed || !state.bootstrapReady) {
            return LinuxDesktopOutcome.Failed("Instale o Linux Desktop primeiro usando o botão principal.")
        }
        onProgress("Ativando Modo Foco Total na TV Box…")
        activatePcFocusMode()

        onProgress("Gravando configuração Ultra-Leve (Openbox + 720p + dieta de RAM)…")
        if (!writeAllScripts()) {
            return LinuxDesktopOutcome.Failed("Não foi possível atualizar os scripts no Termux.")
        }

        tv.run("am force-stop $TERMUX_PKG")
        sleep(600)
        tv.run("am start -n $TERMUX_ACTIVITY")
        sleep(1_200)

        onProgress("Instalando Openbox + barra de tarefas leve na TV (~20 segundos)…")
        runInTermux("$TERMUX_HOME/install-ultralight.sh", background = false)
        LinuxDesktopOutcome.InstallerStarted(read())
    } catch (e: TvConnectionLost) {
        LinuxDesktopOutcome.Disconnected
    }

    suspend fun launchDesktop(
        profile: DesktopProfile = DesktopProfile.ULTRA_LIGHT,
        focusMode: Boolean = true,
        legacyDrawing: Boolean = false,
    ): LinuxDesktopOutcome = try {
        val state = read()
        if (!state.termuxInstalled || !state.x11Installed) {
            return LinuxDesktopOutcome.Failed("Instale o Linux Desktop primeiro antes de abrir.")
        }

        val boost = if (focusMode) activatePcFocusMode() else null

        // Always refresh start & config scripts so latest 720p/compositor/Firefox-diet tweaks apply
        writeAllScripts()

        val args = buildList {
            add("$TERMUX_HOME/start-desktop.sh")
            if (profile == DesktopProfile.ULTRA_LIGHT) add("--ultralight") else add("--xfce")
            if (legacyDrawing) add("--legacy")
        }.joinToString(",")

        runInTermux(args, background = true)
        sleep(1_500)
        tv.run("am start --user 0 -n $X11_ACTIVITY")
        LinuxDesktopOutcome.Launched(read(), boost = boost)
    } catch (e: TvConnectionLost) {
        LinuxDesktopOutcome.Disconnected
    }

    suspend fun uninstall(): LinuxDesktopOutcome = try {
        runCatching { tv.run("cmd activity memory-factor RESET") }
        for (scale in ANIMATION_SCALES) {
            runCatching { tv.run(Settings.put("global", scale, "1.0")) }
        }
        for (pkg in listOf(X11_PKG, TERMUX_PKG)) {
            if (pkg in Parse.packages(tv.run(Commands.isInstalled(pkg)))) {
                log.append(ActionRecord(clock(), Op.UNINSTALL, pkg, Phase.INTENT))
                val out = tv.run(Commands.uninstall(pkg))
                val phase = if (out.contains("Success")) Phase.DONE else Phase.FAILED
                log.append(ActionRecord(clock(), Op.UNINSTALL, pkg, phase, detail = out.take(200)))
            }
        }
        LinuxDesktopOutcome.Uninstalled(read())
    } catch (e: TvConnectionLost) {
        LinuxDesktopOutcome.Disconnected
    }

    private suspend fun writeAllScripts(): Boolean {
        val writes = listOf(
            Triple("$TERMUX_HOME/.termux/termux.properties", TERMUX_PROPERTIES, false),
            Triple("$TERMUX_HOME/.config/openbox/menu.xml", OPENBOX_MENU_XML, false),
            Triple("$TERMUX_HOME/.config/openbox/autostart", OPENBOX_AUTOSTART, true),
            Triple("$TERMUX_HOME/.config/tint2/tint2rc", TINT2_CONFIG, false),
            Triple("$TERMUX_HOME/apply-firefox-diet.sh", FIREFOX_DIET_SCRIPT, true),
            Triple("$TERMUX_HOME/start-desktop.sh", START_DESKTOP_SCRIPT, true),
            Triple("$TERMUX_HOME/loja-linux.sh", LINUX_STORE_SCRIPT, true),
            Triple("$TERMUX_HOME/install-ultralight.sh", INSTALL_ULTRALIGHT_SCRIPT, true),
            Triple("$TERMUX_HOME/install-desktop.sh", INSTALL_DESKTOP_SCRIPT, true),
        )
        return writes.all { (path, content, exec) -> writeTermuxFile(path, content, exec) }
    }

    private suspend fun readFreeStorageMb(): Int? = runCatching {
        Parse.dfAvailableKb(tv.run(Commands.DF_DATA))?.let { (it / 1024).toInt() }
    }.getOrNull()

    private suspend fun readFreeRamMb(): Int? = runCatching {
        Parse.memAvailableKb(tv.run(Commands.MEMINFO))?.let { (it / 1024).toInt() }
    }.getOrNull()

    private suspend fun applyTvOptimizations(sdk: Int) {
        // Android 12+ kills Termux/Linux child processes (signal 9) unless phantom process monitor is relaxed.
        if (sdk >= 31) {
            recordAndPutSetting("global", "settings_enable_monitor_phantom_procs", "false")
            runCatching { tv.run("device_config set_sync_disabled_for_tests persistent") }
            runCatching { tv.run("device_config put activity_manager max_phantom_processes 2147483647") }
        }
        recordAndPutSetting("global", "enable_freeform_support", "1")
        recordAndPutSetting("global", "force_resizable_activities", "1")

        runCatching { tv.run("dumpsys deviceidle whitelist +$TERMUX_PKG") }
        runCatching { tv.run("dumpsys deviceidle whitelist +$X11_PKG") }
        runCatching { tv.run("cmd appops set $TERMUX_PKG RUN_IN_BACKGROUND allow") }
        runCatching { tv.run("cmd appops set $TERMUX_PKG RUN_ANY_IN_BACKGROUND allow") }
        runCatching { tv.run("cmd appops set $X11_PKG RUN_ANY_IN_BACKGROUND allow") }
        runCatching { tv.run("pm grant $X11_PKG android.permission.WRITE_SECURE_SETTINGS") }
    }

    private suspend fun recordAndPutSetting(ns: String, name: String, value: String) {
        val key = "$ns/$name"
        val prev = TvVoiceBridge.normalizeSetting(tv.run(Settings.get(ns, name)))
        if (prev == value) return
        log.append(ActionRecord(clock(), Op.SETTING, key, Phase.INTENT, before = prev))
        tv.run(Settings.put(ns, name, value))
        log.append(ActionRecord(clock(), Op.SETTING, key, Phase.DONE, before = prev, detail = value))
    }

    private suspend fun installApk(apk: ByteArray, pkg: String, remoteTmp: String): String? {
        tv.push(apk, remoteTmp)
        log.append(ActionRecord(clock(), Op.INSTALL, pkg, Phase.INTENT))
        val installCmd = "pm install -r $remoteTmp"
        var out = tv.run(installCmd)
        if (out.contains("INSUFFICIENT_STORAGE") || out.contains("not enough space", ignoreCase = true)) {
            runCatching { tv.run(Commands.TRIM_CACHES) }
            out = tv.run(installCmd)
        }
        if (out.contains("VERIFICATION_FAILURE")) {
            val before = tv.run(Commands.VERIFIER_GET).trim()
            tv.run(Commands.verifierSet("0"))
            out = tv.run(installCmd)
            tv.run(Commands.verifierSet(if (before == "0") "0" else "1"))
        }
        tv.run("rm -f $remoteTmp")
        if (out.contains("Success")) {
            log.append(ActionRecord(clock(), Op.INSTALL, pkg, Phase.DONE))
            return null
        }
        log.append(ActionRecord(clock(), Op.INSTALL, pkg, Phase.FAILED, detail = out.take(300)))
        return when {
            out.contains("INSUFFICIENT_STORAGE") || out.contains("not enough space", ignoreCase = true) ->
                "Espaço insuficiente na TV. Abra 'Liberar espaço' no menu anterior e tente novamente."
            out.contains("UPDATE_INCOMPATIBLE") ->
                "Já existe uma versão incompatível de $pkg instalada (ex.: Play Store ou F-Droid). Desinstale-a primeiro e tente novamente."
            else -> "Falha ao instalar $pkg na TV: ${out.trim().take(180)}"
        }
    }

    private suspend fun checkTermuxFile(testExpr: String): Boolean {
        val out = tv.run("run-as $TERMUX_PKG sh -c 'test $testExpr && echo ok' 2>/dev/null || true")
        return Parse.lines(out).any { it == "ok" }
    }

    private suspend fun writeTermuxFile(path: String, content: String, executable: Boolean): Boolean {
        val dir = path.substringBeforeLast('/')
        val chmod = if (executable) " && chmod 700 '$path'" else ""
        val marker = "TIDYTV_EOF_9417"
        val cmd = "cat <<'$marker' | run-as $TERMUX_PKG sh -c \"mkdir -p '$dir' && cat > '$path'$chmod && echo ok\"\n$content\n$marker"
        val out = tv.run(cmd)
        return Parse.lines(out).any { it == "ok" }
    }

    private suspend fun runInTermux(scriptAndArgs: String, background: Boolean) {
        val bg = if (background) "true" else "false"
        val cmd = "am startservice --user 0 -n $TERMUX_RUN_SERVICE " +
            "-a com.termux.RUN_COMMAND " +
            "--es com.termux.RUN_COMMAND_PATH $TERMUX_BASH " +
            "--esa com.termux.RUN_COMMAND_ARGUMENTS $scriptAndArgs " +
            "--es com.termux.RUN_COMMAND_WORKDIR $TERMUX_HOME " +
            "--ez com.termux.RUN_COMMAND_BACKGROUND $bg"
        val out = tv.run(cmd)
        if (VoiceSearchRouting.isLaunchError(out)) {
            val shellLine = scriptAndArgs.replace(',', ' ')
            tv.run("am start -n $TERMUX_ACTIVITY")
            sleep(1_000)
            tv.run("input text '${("bash $shellLine").replace(" ", "%s")}'")
            tv.run("input keyevent 66")
        }
    }

    companion object {
        const val TERMUX_PKG = "com.termux"
        const val X11_PKG = "com.termux.x11"
        const val TERMUX_ACTIVITY = "$TERMUX_PKG/$TERMUX_PKG.app.TermuxActivity"
        const val TERMUX_RUN_SERVICE = "$TERMUX_PKG/$TERMUX_PKG.app.RunCommandService"
        const val X11_ACTIVITY = "$X11_PKG/$X11_PKG.MainActivity"
        const val TERMUX_HOME = "/data/data/com.termux/files/home"
        const val TERMUX_BASH = "/data/data/com.termux/files/usr/bin/bash"
        const val OPENBOX_BIN = "/data/data/com.termux/files/usr/bin/openbox"
        const val READY_MARKER = "$TERMUX_HOME/.tidytv-desktop-ready"
        const val TERMUX_APK_TMP = "/data/local/tmp/tidytv-termux.apk"
        const val X11_APK_TMP = "/data/local/tmp/tidytv-x11.apk"

        const val TERMUX_VERSION = "v0.118.3"
        const val TERMUX_X11_URL =
            "https://github.com/termux/termux-x11/releases/download/nightly/termux-x11-default-release.apk"

        private val ANIMATION_SCALES = listOf(
            "window_animation_scale",
            "transition_animation_scale",
            "animator_duration_scale",
        )

        /** Heavy non-system TV apps safely force-stopped while PC Focus Mode is active. */
        val HEAVY_TV_APPS = listOf(
            "com.google.android.apps.tv.launcherx",
            "com.google.android.tvlauncher",
            "com.gathin.tvhome",
            "com.android.vending",
            "com.google.android.katniss",
            "com.google.android.apps.mediashell",
            "com.google.android.youtube.tv",
            "com.google.android.youtube.tvmusic",
            "org.smarttube.stable",
            "org.smarttube.beta",
            "com.teamsmart.videomanager.tv",
            "com.netflix.ninja",
            "com.amazon.amazonvideo.livingroom",
            "com.disney.disneyplus",
            "com.globo.globotv",
            "com.hbo.hbonow",
            "com.wbd.stream",
            "com.spotify.tv.android",
            "com.google.android.videos",
            "com.google.android.play.games",
            "com.google.android.tvrecommendations",
        )

        fun termuxUrlForAbi(abi: String): String {
            val suffix = when (abi.trim().lowercase()) {
                "arm64-v8a" -> "arm64-v8a"
                "armeabi-v7a", "armeabi" -> "armeabi-v7a"
                "x86_64" -> "x86_64"
                "x86" -> "x86"
                else -> "universal"
            }
            return "https://github.com/termux/termux-app/releases/download/$TERMUX_VERSION/" +
                "termux-app_${TERMUX_VERSION}%2Bgithub-debug_${suffix}.apk"
        }

        private const val TERMUX_PROPERTIES = """allow-external-apps = true
use-black-ui = true
"""

        private const val OPENBOX_MENU_XML = """<?xml version="1.0" encoding="UTF-8"?>
<openbox_menu xmlns="http://openbox.org/3.4/menu">
  <menu id="root-menu" label="Menu Iniciar — TidyTV PC">
    <item label="Navegador PC (Firefox / Falkon)">
      <action name="Execute"><command>sh -c "firefox || falkon || chromium || netsurf"</command></action>
    </item>
    <item label="Arquivos (PCManFM / Thunar)">
      <action name="Execute"><command>sh -c "pcmanfm || thunar"</command></action>
    </item>
    <item label="Editor de Texto">
      <action name="Execute"><command>sh -c "mousepad || geany"</command></action>
    </item>
    <item label="Terminal">
      <action name="Execute"><command>xfce4-terminal</command></action>
    </item>
    <separator />
    <item label="Loja de Apps Linux (Instalar programas)">
      <action name="Execute"><command>xfce4-terminal -e "bash /data/data/com.termux/files/home/loja-linux.sh"</command></action>
    </item>
    <separator />
    <item label="Encerrar Modo PC (Voltar para TV)">
      <action name="Execute"><command>sh -c "pkill -f termux.x11; openbox --exit"</command></action>
    </item>
  </menu>
</openbox_menu>
"""

        private val OPENBOX_AUTOSTART = """#!/data/data/com.termux/files/usr/bin/bash
export DISPLAY=:1
export LANG=pt_BR.UTF-8
xsetroot -solid "#0F172A" >/dev/null 2>&1 || true
tint2 >/dev/null 2>&1 &
if command -v pcmanfm >/dev/null 2>&1; then
  pcmanfm --desktop >/dev/null 2>&1 &
fi
""".trimIndent()

        private const val TINT2_CONFIG = """# Barra de tarefas ultraleve TidyTV PC (Openbox + Tint2)
rounded = 4
border_width = 0
background_color = #0F172A 92
border_color = #334155 100

rounded = 6
border_width = 1
background_color = #1E293B 95
border_color = #60A5FA 80

rounded = 6
border_width = 0
background_color = #1E293B 70
border_color = #000000 0

panel_items = LTSBC
panel_size = 100% 42
panel_margin = 0 0
panel_padding = 8 4 8
panel_background_id = 1
panel_position = bottom center horizontal
panel_layer = top
panel_monitor = all

launcher_padding = 6 2 8
launcher_icon_size = 26
launcher_item_app = /data/data/com.termux/files/home/Desktop/Navegador-PC.desktop
launcher_item_app = /data/data/com.termux/files/home/Desktop/Arquivos.desktop
launcher_item_app = /data/data/com.termux/files/home/Desktop/Loja-de-Apps-Linux.desktop

taskbar_mode = single_desktop
taskbar_padding = 6 2 6
taskbar_active_background_id = 0
taskbar_background_id = 0
task_maximum_size = 200 34
task_padding = 8 4 6
task_font = Sans 10
task_font_color = #E2E8F0 100
task_active_font_color = #FFFFFF 100
task_background_id = 3
task_active_background_id = 2

time1_format = %H:%M
time1_font = Sans Bold 11
clock_font_color = #FFFFFF 100
clock_padding = 10 0
"""

        private val FIREFOX_DIET_SCRIPT = """#!/data/data/com.termux/files/usr/bin/bash
# Reduz drasticamente o consumo de RAM do Firefox em TV Boxes com 2 GB de RAM
MOZ_DIR="/data/data/com.termux/files/home/.mozilla/firefox"
if [ -d "${'$'}MOZ_DIR" ]; then
  for prof in "${'$'}MOZ_DIR"/*.default*; do
    [ -d "${'$'}prof" ] || continue
    cat > "${'$'}prof/user.js" <<'FFEOF'
user_pref("dom.ipc.processCount", 1);
user_pref("dom.ipc.processCount.webIsolated", 1);
user_pref("fission.autostart", false);
user_pref("browser.sessionhistory.max_total_viewers", 0);
user_pref("general.smoothScroll", false);
user_pref("layers.acceleration.disabled", true);
user_pref("gfx.webrender.software", true);
user_pref("browser.cache.memory.capacity", 24576);
user_pref("media.memory_cache_max_size", 16384);
user_pref("toolkit.cosmeticAnimations.enabled", false);
FFEOF
  done
fi
""".trimIndent()

        private val START_DESKTOP_SCRIPT = """#!/data/data/com.termux/files/usr/bin/bash
export HOME=/data/data/com.termux/files/home
export PREFIX=/data/data/com.termux/files/usr
export PATH="${'$'}PREFIX/bin:${'$'}PATH"
export LANG=pt_BR.UTF-8
export PULSE_SERVER=127.0.0.1

MODE="ultralight"
LEGACY=""
for arg in "${'$'}@"; do
  case "${'$'}arg" in
    --xfce) MODE="xfce" ;;
    --ultralight) MODE="ultralight" ;;
    --legacy) LEGACY="-legacy-drawing" ;;
  esac
done

pkill -f "termux.x11" >/dev/null 2>&1 || true
pkill -f "xfce4-session" >/dev/null 2>&1 || true
pkill -f "openbox" >/dev/null 2>&1 || true
pkill -f "tint2" >/dev/null 2>&1 || true
pkill -f "pcmanfm" >/dev/null 2>&1 || true
sleep 0.4

# Aplica dieta de RAM no Firefox se ja houver perfil criado
bash "${'$'}HOME/apply-firefox-diet.sh" >/dev/null 2>&1 || true

# Audio leve (trivial resampling economiza CPU)
pulseaudio --kill >/dev/null 2>&1 || true
pulseaudio --start --resample-method=trivial --load="module-native-protocol-tcp auth-ip-acl=127.0.0.1 auth-anonymous=1" --exit-idle-time=-1 >/dev/null 2>&1 || true

# Termux:X11 em 1280x720 HD esticado em tela cheia (2.25x a 9x mais rapido que 1080p/4K!)
if command -v termux-x11-preference >/dev/null 2>&1; then
  termux-x11-preference \
    displayResolutionMode:exact \
    displayResolutionExact:1280x720 \
    displayStretch:true \
    fullscreen:true \
    showAdditionalKbd:false \
    additionalKbdVisible:false \
    showIMEWhileExternalConnected:false >/dev/null 2>&1 || true
fi

if [ "${'$'}MODE" = "ultralight" ] && command -v openbox-session >/dev/null 2>&1; then
  termux-x11 :1 ${'$'}LEGACY -xstartup "dbus-launch --exit-with-session openbox-session" >/dev/null 2>&1 &
else
  # Desativa compositor/sombras do XFCE4 para evitar travamentos na CPU da TV Box
  termux-x11 :1 ${'$'}LEGACY -xstartup "dbus-launch --exit-with-session sh -c 'xfconf-query -c xfwm4 -p /general/use_compositing -s false >/dev/null 2>&1 || true; exec xfce4-session'" >/dev/null 2>&1 &
fi
sleep 2

am start --user 0 -n com.termux.x11/com.termux.x11.MainActivity >/dev/null 2>&1 || true
""".trimIndent()

        private val LINUX_STORE_SCRIPT = """#!/data/data/com.termux/files/usr/bin/bash
export PREFIX=/data/data/com.termux/files/usr
export PATH="${'$'}PREFIX/bin:${'$'}PATH"

while true; do
  clear
  echo "=============================================="
  echo "   LOJA DE APPS LINUX — TidyTV Desktop"
  echo "=============================================="
  echo " 1) Falkon (Navegador SUPER LEVE para TV Box!)"
  echo " 2) Firefox (Navegador completo de PC)"
  echo " 3) GIMP (Editor de imagens)"
  echo " 4) VLC (Player de video e musica)"
  echo " 5) VS Code (code-oss - editor de codigo)"
  echo " 6) Geany (Editor leve de texto/codigo)"
  echo " 7) Instalar Debian + LibreOffice (proot)"
  echo " 8) Buscar e instalar outro app (pkg)"
  echo " 0) Sair"
  echo "=============================================="
  read -p "Escolha uma opcao: " OP
  case "${'$'}OP" in
    1) pkg install -y falkon ;;
    2) pkg install -y firefox && bash ~/apply-firefox-diet.sh ;;
    3) pkg install -y gimp ;;
    4) pkg install -y vlc-qt || pkg install -y vlc ;;
    5) pkg install -y code-oss ;;
    6) pkg install -y geany ;;
    7)
      pkg install -y proot-distro
      proot-distro install debian
      proot-distro login debian -- apt update
      proot-distro login debian -- apt install -y libreoffice libreoffice-l10n-pt-br
      echo "Debian + LibreOffice prontos! Rode: proot-distro login debian --shared-tmp -- env DISPLAY=:1 libreoffice"
      ;;
    8)
      read -p "Nome do pacote para procurar: " Q
      pkg search "${'$'}Q"
      read -p "Digite o nome exato para instalar (ou Enter para voltar): " P
      [ -n "${'$'}P" ] && pkg install -y "${'$'}P"
      ;;
    0) exit 0 ;;
  esac
  echo ""
  read -p "Pressione Enter para continuar..." _
done
""".trimIndent()

        private val INSTALL_ULTRALIGHT_SCRIPT = """#!/data/data/com.termux/files/usr/bin/bash
set -e
export HOME=/data/data/com.termux/files/home
export PREFIX=/data/data/com.termux/files/usr
export PATH="${'$'}PREFIX/bin:${'$'}PATH"
export DEBIAN_FRONTEND=noninteractive

clear
echo "=================================================="
echo "  TidyTV — Ativando Modo Ultra-Leve (Openbox 720p)"
echo "=================================================="
echo "Instalando Openbox + barra Tint2 + PCManFM (~20s)..."
echo ""

pkg install -y x11-repo >/dev/null 2>&1 || true
pkg install -y openbox tint2 pcmanfm xorg-xsetroot xfce4-terminal mousepad
pkg install -y falkon || true

mkdir -p "${'$'}HOME/Desktop"
cat > "${'$'}HOME/Desktop/Arquivos.desktop" <<'DESK'
[Desktop Entry]
Name=Arquivos
Comment=Gerenciador de arquivos leve
Exec=sh -c "pcmanfm || thunar"
Icon=system-file-manager
Terminal=false
Type=Application
DESK

cat > "${'$'}HOME/Desktop/Navegador-PC.desktop" <<'DESK'
[Desktop Entry]
Name=Navegador PC
Comment=Abrir navegador de computador
Exec=sh -c "falkon || firefox || chromium"
Icon=web-browser
Terminal=false
Type=Application
DESK

cat > "${'$'}HOME/Desktop/Loja-de-Apps-Linux.desktop" <<'DESK'
[Desktop Entry]
Name=Loja de Apps Linux
Comment=Instalar programas de computador
Exec=xfce4-terminal -e "bash /data/data/com.termux/files/home/loja-linux.sh"
Icon=system-software-install
Terminal=false
Type=Application
DESK

chmod +x "${'$'}HOME/Desktop/"*.desktop
bash "${'$'}HOME/apply-firefox-diet.sh" || true
touch "${'$'}HOME/.tidytv-desktop-ready"

echo ""
echo "PRONTO! Abrindo Desktop Ultra-Leve (720p)..."
sleep 1
bash "${'$'}HOME/start-desktop.sh" --ultralight
""".trimIndent()

        private val INSTALL_DESKTOP_SCRIPT = """#!/data/data/com.termux/files/usr/bin/bash
set -e
export HOME=/data/data/com.termux/files/home
export PREFIX=/data/data/com.termux/files/usr
export PATH="${'$'}PREFIX/bin:${'$'}PATH"
export DEBIAN_FRONTEND=noninteractive

clear
echo "=================================================="
echo "  TidyTV — Instalando Linux Desktop Ultra-Leve"
echo "=================================================="
echo "Instalando Openbox + Tint2 + XFCE4 + Navegador (720p)..."
echo "Nao feche esta tela; ao terminar o Desktop abre sozinho!"
echo ""

echo "[1/4] Atualizando repositorios do Termux..."
yes | pkg update -y
yes | pkg upgrade -y -o Dpkg::Options::="--force-confold" || true

echo ""
echo "[2/4] Ativando repositorio grafico (x11-repo)..."
pkg install -y x11-repo

echo ""
echo "[3/4] Instalando Desktop Ultra-Leve (Openbox + Tint2 + PCManFM) e audio..."
pkg install -y termux-x11-nightly openbox tint2 pcmanfm xorg-xsetroot xfce4-terminal mousepad pulseaudio dbus proot-distro
pkg install -y xfce4 || true

echo ""
echo "[4/4] Instalando navegador leve de computador (Falkon / Firefox)..."
pkg install -y falkon || true
pkg install -y firefox || pkg install -y chromium || true

mkdir -p "${'$'}HOME/Desktop"

cat > "${'$'}HOME/Desktop/Arquivos.desktop" <<'DESK'
[Desktop Entry]
Name=Arquivos
Comment=Gerenciador de arquivos leve
Exec=sh -c "pcmanfm || thunar"
Icon=system-file-manager
Terminal=false
Type=Application
DESK

cat > "${'$'}HOME/Desktop/Navegador-PC.desktop" <<'DESK'
[Desktop Entry]
Name=Navegador PC
Comment=Abrir navegador de computador
Exec=sh -c "falkon || firefox || chromium"
Icon=web-browser
Terminal=false
Type=Application
DESK

cat > "${'$'}HOME/Desktop/Loja-de-Apps-Linux.desktop" <<'DESK'
[Desktop Entry]
Name=Loja de Apps Linux
Comment=Instalar LibreOffice, GIMP, VLC, VS Code e mais
Exec=xfce4-terminal -e "bash /data/data/com.termux/files/home/loja-linux.sh"
Icon=system-software-install
Terminal=false
Type=Application
DESK

chmod +x "${'$'}HOME/Desktop/"*.desktop

if ! grep -q "alias pc=" "${'$'}HOME/.bashrc" 2>/dev/null; then
  echo 'alias pc="bash ~/start-desktop.sh --ultralight"' >> "${'$'}HOME/.bashrc"
fi

bash "${'$'}HOME/apply-firefox-diet.sh" || true
touch "${'$'}HOME/.tidytv-desktop-ready"

echo ""
echo "=================================================="
echo "  PRONTO! Abrindo seu Linux Desktop Ultra-Leve..."
echo "=================================================="
sleep 2
bash "${'$'}HOME/start-desktop.sh" --ultralight
""".trimIndent()
    }
}
