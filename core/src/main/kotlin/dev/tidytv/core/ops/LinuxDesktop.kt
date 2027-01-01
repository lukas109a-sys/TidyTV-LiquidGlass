package dev.tidytv.core.ops

data class LinuxDesktopState(
    val abi: String,
    val freeStorageMb: Int?,
    val freeRamMb: Int?,
    val sdk: Int,
    val termuxInstalled: Boolean,
    val x11Installed: Boolean,
    val bootstrapReady: Boolean,
    val desktopInstalled: Boolean,
    val desktopRunning: Boolean,
) {
    val lowStorage: Boolean get() = freeStorageMb != null && freeStorageMb < MIN_RECOMMENDED_MB
    val readyToLaunch: Boolean get() = termuxInstalled && x11Installed && desktopInstalled

    companion object {
        const val MIN_RECOMMENDED_MB = 2048
    }
}

sealed interface LinuxDesktopOutcome {
    /** APKs installed, TV optimized, and interactive XFCE installer launched visibly on the TV. */
    data class InstallerStarted(val state: LinuxDesktopState) : LinuxDesktopOutcome
    data class Launched(val state: LinuxDesktopState) : LinuxDesktopOutcome
    data class Uninstalled(val state: LinuxDesktopState) : LinuxDesktopOutcome
    data class Failed(val reason: String) : LinuxDesktopOutcome
    data object Disconnected : LinuxDesktopOutcome
}

/**
 * Installs and manages a real native Linux Desktop (Termux + Termux:X11 + XFCE4 + Firefox +
 * optional Debian/LibreOffice via proot-distro) on Android TV / Google TV over ADB.
 *
 * Uses official GitHub debug builds of Termux so `run-as com.termux` works over ADB without root,
 * eliminating the need to type commands on a TV remote.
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
        val freeStorageMb = runCatching {
            Parse.dfAvailableKb(tv.run(Commands.DF_DATA))?.let { (it / 1024).toInt() }
        }.getOrNull()
        val freeRamMb = runCatching {
            Parse.memAvailableKb(tv.run(Commands.MEMINFO))?.let { (it / 1024).toInt() }
        }.getOrNull()

        val termuxInstalled = TERMUX_PKG in Parse.packages(tv.run(Commands.isInstalled(TERMUX_PKG)))
        val x11Installed = X11_PKG in Parse.packages(tv.run(Commands.isInstalled(X11_PKG)))
        val bootstrapReady = if (termuxInstalled) checkTermuxFile("-x $TERMUX_BASH") else false
        val desktopInstalled = if (bootstrapReady) checkTermuxFile("-f $READY_MARKER") else false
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
            desktopRunning = desktopRunning,
        )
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
        onProgress("Otimizando a TV para rodar Linux sem travar…")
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

        // 5. Write termux.properties + automated XFCE4 PT-BR installer + launcher scripts via run-as
        onProgress("Gravando instalador automático do Linux XFCE na TV…")
        val propsOk = writeTermuxFile("$TERMUX_HOME/.termux/termux.properties", TERMUX_PROPERTIES, executable = false)
        val startOk = writeTermuxFile("$TERMUX_HOME/start-desktop.sh", START_DESKTOP_SCRIPT, executable = true)
        val storeOk = writeTermuxFile("$TERMUX_HOME/loja-linux.sh", LINUX_STORE_SCRIPT, executable = true)
        val installOk = writeTermuxFile("$TERMUX_HOME/install-desktop.sh", INSTALL_DESKTOP_SCRIPT, executable = true)
        if (!propsOk || !startOk || !storeOk || !installOk) {
            return LinuxDesktopOutcome.Failed(
                "Não foi possível gravar os scripts dentro do Termux. Se você tinha um Termux antigo da Play Store/F-Droid instalado, remova-o primeiro e tente novamente.",
            )
        }

        // Restart Termux cleanly so allow-external-apps=true takes effect immediately
        tv.run("am force-stop $TERMUX_PKG")
        sleep(800)
        tv.run("am start -n $TERMUX_ACTIVITY")
        sleep(1_500)

        // 6. Start the visible XFCE4 + Firefox installer right on the TV screen
        onProgress("Iniciando instalação do XFCE + Firefox na tela da TV…")
        runInTermux("$TERMUX_HOME/install-desktop.sh", background = false)

        LinuxDesktopOutcome.InstallerStarted(read())
    } catch (e: TvConnectionLost) {
        LinuxDesktopOutcome.Disconnected
    }

    suspend fun launchDesktop(legacyDrawing: Boolean = false): LinuxDesktopOutcome = try {
        val state = read()
        if (!state.termuxInstalled || !state.x11Installed) {
            return LinuxDesktopOutcome.Failed("Instale o Linux Desktop primeiro antes de abrir.")
        }
        // Refresh start script in case we updated it
        writeTermuxFile("$TERMUX_HOME/start-desktop.sh", START_DESKTOP_SCRIPT, executable = true)
        val args = if (legacyDrawing) "$TERMUX_HOME/start-desktop.sh,--legacy" else "$TERMUX_HOME/start-desktop.sh"
        runInTermux(args, background = true)
        sleep(1_500)
        tv.run("am start --user 0 -n $X11_ACTIVITY")
        LinuxDesktopOutcome.Launched(read())
    } catch (e: TvConnectionLost) {
        LinuxDesktopOutcome.Disconnected
    }

    suspend fun uninstall(): LinuxDesktopOutcome = try {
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

    private suspend fun applyTvOptimizations(sdk: Int) {
        // Android 12+ kills Termux/Linux child processes (signal 9) unless phantom process monitor is relaxed.
        if (sdk >= 31) {
            recordAndPutSetting("global", "settings_enable_monitor_phantom_procs", "false")
            runCatching { tv.run("device_config set_sync_disabled_for_tests persistent") }
            runCatching { tv.run("device_config put activity_manager max_phantom_processes 2147483647") }
        }
        // Enable freeform multi-window flags best-effort.
        recordAndPutSetting("global", "enable_freeform_support", "1")
        recordAndPutSetting("global", "force_resizable_activities", "1")

        // Keep Termux & Termux:X11 from being throttled in background while the desktop window is active.
        runCatching { tv.run("dumpsys deviceidle whitelist +$TERMUX_PKG") }
        runCatching { tv.run("dumpsys deviceidle whitelist +$X11_PKG") }
        runCatching { tv.run("cmd appops set $TERMUX_PKG RUN_IN_BACKGROUND allow") }
        runCatching { tv.run("cmd appops set $TERMUX_PKG RUN_ANY_IN_BACKGROUND allow") }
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
            // Fallback: open Termux foreground and type the script command directly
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
        const val READY_MARKER = "$TERMUX_HOME/.tidytv-desktop-ready"
        const val TERMUX_APK_TMP = "/data/local/tmp/tidytv-termux.apk"
        const val X11_APK_TMP = "/data/local/tmp/tidytv-x11.apk"

        const val TERMUX_VERSION = "v0.118.3"
        const val TERMUX_X11_URL =
            "https://github.com/termux/termux-x11/releases/download/nightly/termux-x11-default-release.apk"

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

        private val START_DESKTOP_SCRIPT = """#!/data/data/com.termux/files/usr/bin/bash
export HOME=/data/data/com.termux/files/home
export PREFIX=/data/data/com.termux/files/usr
export PATH="${'$'}PREFIX/bin:${'$'}PATH"
export LANG=pt_BR.UTF-8
export PULSE_SERVER=127.0.0.1

LEGACY=""
if [ "${'$'}1" = "--legacy" ]; then
  LEGACY="-legacy-drawing"
fi

pkill -f "termux.x11" >/dev/null 2>&1 || true
pkill -f "xfce4-session" >/dev/null 2>&1 || true
sleep 0.5

# Audio forwarding to Android TV speakers
pulseaudio --kill >/dev/null 2>&1 || true
pulseaudio --start --load="module-native-protocol-tcp auth-ip-acl=127.0.0.1 auth-anonymous=1" --exit-idle-time=-1 >/dev/null 2>&1 || true

# Configure Termux:X11 defaults for TV + mouse/keyboard (best-effort)
if command -v termux-x11-preference >/dev/null 2>&1; then
  termux-x11-preference fullscreen:true showAdditionalKbd:false >/dev/null 2>&1 || true
fi

# Start X11 + XFCE4 desktop session
termux-x11 :1 ${'$'}LEGACY -xstartup "dbus-launch --exit-with-session xfce4-session" >/dev/null 2>&1 &
sleep 2

# Bring Termux:X11 fullscreen window to the front on the TV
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
  echo " 1) Firefox (Navegador completo de PC)"
  echo " 2) GIMP (Editor de imagens)"
  echo " 3) VLC (Player de video e musica)"
  echo " 4) VS Code (code-oss - editor de codigo)"
  echo " 5) Audacity (Editor de audio)"
  echo " 6) Geany (Editor leve de texto/codigo)"
  echo " 7) Instalar Debian + LibreOffice (proot)"
  echo " 8) Buscar e instalar outro app (pkg)"
  echo " 0) Sair"
  echo "=============================================="
  read -p "Escolha uma opcao: " OP
  case "${'$'}OP" in
    1) pkg install -y firefox ;;
    2) pkg install -y gimp ;;
    3) pkg install -y vlc-qt || pkg install -y vlc ;;
    4) pkg install -y code-oss ;;
    5) pkg install -y audacity ;;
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

        private val INSTALL_DESKTOP_SCRIPT = """#!/data/data/com.termux/files/usr/bin/bash
set -e
export HOME=/data/data/com.termux/files/home
export PREFIX=/data/data/com.termux/files/usr
export PATH="${'$'}PREFIX/bin:${'$'}PATH"
export DEBIAN_FRONTEND=noninteractive

clear
echo "=================================================="
echo "  TidyTV — Instalando Linux Desktop (XFCE4) na TV"
echo "=================================================="
echo "Isso leva cerca de 3 a 8 minutos dependendo do Wi-Fi."
echo "Nao feche esta tela; ao terminar o Desktop abre sozinho!"
echo ""

echo "[1/4] Atualizando repositorios do Termux..."
yes | pkg update -y
yes | pkg upgrade -y -o Dpkg::Options::="--force-confold" || true

echo ""
echo "[2/4] Ativando repositorio grafico (x11-repo)..."
pkg install -y x11-repo

echo ""
echo "[3/4] Instalando XFCE4, Termux:X11, gerenciador de arquivos e audio..."
pkg install -y termux-x11-nightly xfce4 xfce4-terminal thunar mousepad pulseaudio dbus proot-distro
pkg install -y xfce4-whiskermenu-plugin xfce4-pulseaudio-plugin || true

echo ""
echo "[4/4] Instalando navegador de computador (Firefox)..."
pkg install -y firefox || pkg install -y chromium || true

mkdir -p "${'$'}HOME/Desktop"

cat > "${'$'}HOME/Desktop/Navegador-PC.desktop" <<'DESK'
[Desktop Entry]
Name=Navegador PC
Comment=Abrir Firefox em modo computador
Exec=sh -c "firefox || chromium"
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
  echo 'alias pc="bash ~/start-desktop.sh"' >> "${'$'}HOME/.bashrc"
fi

touch "${'$'}HOME/.tidytv-desktop-ready"

echo ""
echo "=================================================="
echo "  PRONTO! Abrindo seu Linux Desktop (XFCE4)..."
echo "=================================================="
sleep 2
bash "${'$'}HOME/start-desktop.sh"
""".trimIndent()
    }
}
