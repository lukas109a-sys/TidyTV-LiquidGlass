package dev.tidytv.core.ops

import dev.tidytv.core.lists.PackageName

data class TvVoiceState(
    val installed: Boolean,
    val assistantActive: Boolean,
    val a11yActive: Boolean,
    val currentAssistant: String?,
    val voiceTarget: VoiceTarget?,
) {
    val active: Boolean get() = installed && (assistantActive || a11yActive)
}

sealed interface TvVoiceOutcome {
    data class Enabled(val state: TvVoiceState) : TvVoiceOutcome
    data class Disabled(val state: TvVoiceState) : TvVoiceOutcome
    data class InstallFailed(val reason: String) : TvVoiceOutcome
    data object NoSpace : TvVoiceOutcome
    data object Disconnected : TvVoiceOutcome
}

/**
 * Installs and configures TidyTV's lightweight on-TV voice helper (`com.tidytv.voice`) so the
 * physical TV remote's voice/Google Assistant button opens SmartTube directly (falling back to
 * YouTube only when SmartTube is absent).
 *
 * Critical: `secure/voice_recognition_service` is intentionally NEVER modified so Android TV keeps
 * Google's speech-to-text engine and remote Bluetooth microphone routing intact.
 */
class TvVoiceBridge(
    private val tv: TvShell,
    private val log: ActionLog,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    suspend fun read(): TvVoiceState {
        val installed = PKG in Parse.packages(tv.run(Commands.isInstalled(PKG)))
        val assistant = normalizeSetting(tv.run(Settings.get("secure", "assistant")))
        val interaction = normalizeSetting(tv.run(Settings.get("secure", "voice_interaction_service")))
        val a11y = normalizeSetting(tv.run(Settings.get("secure", "enabled_accessibility_services")))
        val a11yOn = normalizeSetting(tv.run(Settings.get("secure", "accessibility_enabled"))) == "1"

        val assistantActive = isOurs(assistant) || isOurs(interaction)
        val a11yActive = a11yOn && a11yServices(a11y).any { isOurA11y(it) }
        val target = VoiceSearch(tv).detectTarget()
        return TvVoiceState(
            installed = installed,
            assistantActive = assistantActive,
            a11yActive = a11yActive,
            currentAssistant = assistant ?: interaction,
            voiceTarget = target,
        )
    }

    suspend fun installAndEnable(apk: ByteArray, sdk: Int): TvVoiceOutcome = try {
        val installFailure = installApk(apk)
        if (installFailure != null) {
            installFailure
        } else {
            tv.run("pm grant $PKG android.permission.RECORD_AUDIO")
            // Best-effort auto-start allowance on TCL / MediaTek firmwares.
            runCatching { tv.run("cmd appops set $PKG APP_AUTO_START allow") }

            val prevAssistant = normalizeSetting(tv.run(Settings.get("secure", "assistant")))
            val prevInteraction = normalizeSetting(tv.run(Settings.get("secure", "voice_interaction_service")))
            val prevA11y = normalizeSetting(tv.run(Settings.get("secure", "enabled_accessibility_services")))
            val prevA11yEnabled = normalizeSetting(tv.run(Settings.get("secure", "accessibility_enabled")))

            if (sdk >= ROLE_MIN_SDK) {
                tv.run(addAssistantRole(PKG))
            }

            if (!isOurs(prevAssistant)) {
                log.append(ActionRecord(clock(), Op.SETTING, "secure/assistant", Phase.INTENT, before = prevAssistant))
                tv.run(Settings.put("secure", "assistant", ASSIST_COMPONENT))
                log.append(ActionRecord(clock(), Op.SETTING, "secure/assistant", Phase.DONE, before = prevAssistant, detail = ASSIST_COMPONENT))
            } else {
                tv.run(Settings.put("secure", "assistant", ASSIST_COMPONENT))
            }

            if (!isOurs(prevInteraction)) {
                log.append(ActionRecord(clock(), Op.SETTING, "secure/voice_interaction_service", Phase.INTENT, before = prevInteraction))
                tv.run(Settings.put("secure", "voice_interaction_service", ASSIST_COMPONENT))
                log.append(ActionRecord(clock(), Op.SETTING, "secure/voice_interaction_service", Phase.DONE, before = prevInteraction, detail = ASSIST_COMPONENT))
            } else {
                tv.run(Settings.put("secure", "voice_interaction_service", ASSIST_COMPONENT))
            }

            // Append RemoteKeyService without removing existing accessibility services (e.g. CleanYourTV's HomeKeyService).
            val existingServices = a11yServices(prevA11y)
            if (existingServices.none { isOurA11y(it) }) {
                val merged = (existingServices + A11Y_COMPONENT).joinToString(":")
                log.append(ActionRecord(clock(), Op.SETTING, "secure/enabled_accessibility_services", Phase.INTENT, before = prevA11y))
                tv.run(Settings.put("secure", "enabled_accessibility_services", merged))
                log.append(ActionRecord(clock(), Op.SETTING, "secure/enabled_accessibility_services", Phase.DONE, before = prevA11y, detail = merged))
            }
            if (prevA11yEnabled != "1") {
                log.append(ActionRecord(clock(), Op.SETTING, "secure/accessibility_enabled", Phase.INTENT, before = prevA11yEnabled))
                tv.run(Settings.put("secure", "accessibility_enabled", "1"))
                log.append(ActionRecord(clock(), Op.SETTING, "secure/accessibility_enabled", Phase.DONE, before = prevA11yEnabled, detail = "1"))
            }

            TvVoiceOutcome.Enabled(read())
        }
    } catch (e: TvConnectionLost) {
        TvVoiceOutcome.Disconnected
    }

    suspend fun disableAndRestore(sdk: Int): TvVoiceOutcome = try {
        val saved = log.records().changedSettings()
        val origAssistant = saved["secure/assistant"]
        val origInteraction = saved["secure/voice_interaction_service"]

        if (sdk >= ROLE_MIN_SDK) {
            tv.run(removeAssistantRole(PKG))
            val restorePkg = origAssistant?.substringBefore('/')?.takeIf { it.isNotBlank() && it != PKG && it != "null" }
                ?: origInteraction?.substringBefore('/')?.takeIf { it.isNotBlank() && it != PKG && it != "null" }
                ?: detectGoogleAssistantPackage()
            if (restorePkg != null) {
                tv.run(addAssistantRole(restorePkg))
            }
        }

        restoreSetting("secure", "assistant", origAssistant, fallback = detectGoogleAssistantComponent())
        restoreSetting("secure", "voice_interaction_service", origInteraction, fallback = detectGoogleAssistantComponent())

        // Remove only our AccessibilityService so we never disable CleanYourTV's Home/Input key helpers.
        val currentA11y = normalizeSetting(tv.run(Settings.get("secure", "enabled_accessibility_services")))
        val remaining = a11yServices(currentA11y).filterNot { isOurA11y(it) }
        if (remaining.isEmpty()) {
            tv.run(Settings.delete("secure", "enabled_accessibility_services"))
            val origA11yEnabled = saved["secure/accessibility_enabled"]
            if (origA11yEnabled == null || origA11yEnabled == "null" || origA11yEnabled == "0") {
                tv.run(Settings.put("secure", "accessibility_enabled", "0"))
            }
        } else {
            tv.run(Settings.put("secure", "enabled_accessibility_services", remaining.joinToString(":")))
        }
        log.append(ActionRecord(clock(), Op.SETTING, "secure/enabled_accessibility_services", Phase.DONE, detail = "restored"))

        if (PKG in Parse.packages(tv.run(Commands.isInstalled(PKG)))) {
            log.append(ActionRecord(clock(), Op.UNINSTALL, PKG, Phase.INTENT))
            val out = tv.run(Commands.uninstall(PKG))
            val phase = if (out.contains("Success")) Phase.DONE else Phase.FAILED
            log.append(ActionRecord(clock(), Op.UNINSTALL, PKG, phase, detail = out.take(200)))
        }

        TvVoiceOutcome.Disabled(read())
    } catch (e: TvConnectionLost) {
        TvVoiceOutcome.Disconnected
    }

    suspend fun testOnTv(): Boolean = try {
        val out = tv.run("am start -n $ROUTER_ACTIVITY")
        !VoiceSearchRouting.isLaunchError(out)
    } catch (e: TvConnectionLost) {
        false
    }

    private suspend fun installApk(apk: ByteArray): TvVoiceOutcome? {
        tv.push(apk, APK_TMP)
        log.append(ActionRecord(clock(), Op.INSTALL, PKG, Phase.INTENT))
        var install = tv.run(INSTALL_TMP)
        if (install.contains("INSUFFICIENT_STORAGE") || install.contains("not enough space", ignoreCase = true)) {
            runCatching { tv.run(Commands.TRIM_CACHES) }
            install = tv.run(INSTALL_TMP)
        }
        if (install.contains("VERIFICATION_FAILURE")) {
            val before = tv.run(Commands.VERIFIER_GET).trim()
            tv.run(Commands.verifierSet("0"))
            install = tv.run(INSTALL_TMP)
            tv.run(Commands.verifierSet(if (before == "0") "0" else "1"))
        }
        tv.run(REMOVE_TMP)
        if (install.contains("Success")) {
            log.append(ActionRecord(clock(), Op.INSTALL, PKG, Phase.DONE))
            return null
        }
        log.append(ActionRecord(clock(), Op.INSTALL, PKG, Phase.FAILED, detail = install.take(300)))
        return if (install.contains("INSUFFICIENT_STORAGE") || install.contains("not enough space", ignoreCase = true)) {
            TvVoiceOutcome.NoSpace
        } else {
            TvVoiceOutcome.InstallFailed(install.trim())
        }
    }

    private suspend fun restoreSetting(ns: String, name: String, original: String?, fallback: String?) {
        val target = when {
            !original.isNullOrBlank() && original != "null" && !isOurs(original) -> original
            original == null && fallback != null -> fallback
            else -> null
        }
        val cmd = if (target == null) Settings.delete(ns, name) else Settings.put(ns, name, target)
        tv.run(cmd)
        log.append(ActionRecord(clock(), Op.SETTING, "$ns/$name", Phase.DONE, detail = "restored"))
    }

    private suspend fun detectGoogleAssistantPackage(): String? {
        val listed = Parse.packages(tv.run(Commands.isInstalled(KATNISS_PKG)))
        return if (KATNISS_PKG in listed) KATNISS_PKG else null
    }

    private suspend fun detectGoogleAssistantComponent(): String? =
        detectGoogleAssistantPackage()?.let { KATNISS_COMPONENT }

    companion object {
        const val PKG = "com.tidytv.voice"
        const val ASSIST_COMPONENT = "$PKG/.AssistService"
        const val A11Y_COMPONENT = "$PKG/.RemoteKeyService"
        const val ROUTER_ACTIVITY = "$PKG/.VoiceRouterActivity"
        const val APK_TMP = "/data/local/tmp/tidytv-voice.apk"
        const val INSTALL_TMP = "pm install -r $APK_TMP"
        const val REMOVE_TMP = "rm -f $APK_TMP"
        private const val ROLE_MIN_SDK = 29
        private const val KATNISS_PKG = "com.google.android.katniss"
        private const val KATNISS_COMPONENT = "$KATNISS_PKG/com.google.android.apps.gsa.voiceinteraction.hotword.HotwordAudioService"

        fun addAssistantRole(pkg: String): String =
            "cmd role add-role-holder --user 0 android.app.role.ASSISTANT ${PackageName.require(pkg)}"

        fun removeAssistantRole(pkg: String): String =
            "cmd role remove-role-holder --user 0 android.app.role.ASSISTANT ${PackageName.require(pkg)}"

        internal fun normalizeSetting(raw: String): String? {
            val trimmed = raw.trim()
            return if (trimmed.isEmpty() || trimmed == "null") null else trimmed
        }

        internal fun a11yServices(raw: String?): List<String> =
            raw?.split(':')?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()

        internal fun isOurs(value: String?): Boolean =
            value != null && (value == ASSIST_COMPONENT || value.startsWith("$PKG/"))

        internal fun isOurA11y(component: String): Boolean =
            component == A11Y_COMPONENT || component == "$PKG/com.tidytv.voice.RemoteKeyService" || component.startsWith("$PKG/")
    }
}
