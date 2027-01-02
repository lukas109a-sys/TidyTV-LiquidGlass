package dev.tidytv.app

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.compose.runtime.getValue
import dev.tidytv.app.data.REPO
import dev.tidytv.app.data.ShareCard
import dev.tidytv.app.data.Store
import dev.tidytv.app.data.WinkleFeedback
import dev.tidytv.app.data.caption
import dev.tidytv.app.ui.Host
import dev.tidytv.app.data.Trace
import dev.tidytv.app.net.AdbBackend
import dev.tidytv.app.net.DemoBackend
import dev.tidytv.app.net.Discovery
import dev.tidytv.app.ui.TidyApp
import dev.tidytv.app.ui.TidyTheme
import java.io.File

class MainActivity : ComponentActivity() {
    private val vm: WizardViewModel by viewModels {
        viewModelFactory {
            initializer {
                val app = application
                val store = Store(app.filesDir)
                val trace = Trace(store.logsDir)
                val real by lazy { AdbBackend(Discovery(app, trace::line), store.keyFile, trace::line) }
                WizardViewModel(
                    store = store,
                    trace = trace,
                    real = { real },
                    demo = if (BuildConfig.DEBUG) DemoBackend(phoneApk = { pkg ->
                        runCatching { java.io.File(packageManager.getApplicationInfo(pkg, 0).sourceDir) }.getOrNull()
                    }) else null,
                    lists = { Store.loadLists(app.assets) },
                    launcherApk = { home -> runCatching { app.assets.open("launcher/${home.asset}").use { it.readBytes() } }.getOrNull() },
                    voiceApk = { runCatching { app.assets.open("voice/tidytv-voice.apk").use { it.readBytes() } }.getOrNull() },
                    downloadApk = ::httpDownload,
                    iconFromApk = dev.tidytv.app.data.ApkIcons(app, store)::iconFromApk,
                    labelFromApk = dev.tidytv.app.data.ApkIcons(app, store)::labelFromApk,
                    updates = if (!dev.tidytv.app.data.UpdateCheck.needed(installerOf(app.packageName))) null
                        else dev.tidytv.app.data.UpdateCheck(store.updateFile, BuildConfig.VERSION_NAME, ::httpGet),
                    looks = { id -> dev.tidytv.app.data.Looks.load(app.assets, id) },
                    photoWallpaper = { f, sharp -> dev.tidytv.app.data.Wallpaper.fromPhoto(f.size, sharp) { f.open() } },
                )
            }
        }
    }

    private fun applySystemBars(dark: Boolean) {
        val style = if (dark) {
            androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        } else {
            androidx.activity.SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            )
        }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val uiPrefs = getSharedPreferences("tidytv_ui", MODE_PRIVATE)
        val initialDark = uiPrefs.getBoolean("dark_mode", true)
        dev.tidytv.app.ui.Tidy.setDarkMode(initialDark)
        dev.tidytv.app.ui.Tidy.onDarkModeChange = { dark ->
            uiPrefs.edit().putBoolean("dark_mode", dark).apply()
            applySystemBars(dark)
        }
        applySystemBars(initialDark)
        super.onCreate(savedInstanceState)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() { if (!vm.back()) finish() }
        })
        setContent {
            TidyTheme {
                val state by vm.ui.collectAsStateWithLifecycle()
                TidyApp(state, vm, ::shareLogs, host)
            }
        }
    }

    /** While the remote is open, the phone's volume buttons turn the TV's volume. */
    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        val up = event.keyCode == android.view.KeyEvent.KEYCODE_VOLUME_UP
        if ((up || event.keyCode == android.view.KeyEvent.KEYCODE_VOLUME_DOWN) && vm.ui.value.wizard.step == dev.tidytv.core.flow.Step.REMOTE) {
            if (event.action == android.view.KeyEvent.ACTION_DOWN) vm.press(if (up) dev.tidytv.core.ops.RemoteKey.VOLUME_UP else dev.tidytv.core.ops.RemoteKey.VOLUME_DOWN)
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    private val feedback by lazy {
        WinkleFeedback(
            version = "${BuildConfig.VERSION_NAME}+${BuildConfig.VERSION_CODE}",
            device = "${Build.MANUFACTURER} ${Build.MODEL}",
            os = "Android ${Build.VERSION.RELEASE}",
            userId = installId(),
        )
    }

    // Lazy: filesDir is null until the activity's context is attached, so it can't be read in an initializer.
    private val host by lazy { Host(
        sendFeedback = { draft, includeLog ->
            val log = if (includeLog) runCatching { vm.exportLogs(File(cacheDir, "share"), BuildConfig.VERSION_NAME).readText() }.getOrNull() else null
            feedback.send(draft.copy(log = log))
        },
        renderCard = { ShareCard(this, vm.ui.value.icons).render(it) },
        shareCard = { stats ->
            val file = ShareCard(this, vm.ui.value.icons).save(stats, File(cacheDir, "share"))
            val uri = FileProvider.getUriForFile(this, "$packageName.files", file)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, stats.caption())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(send, "Compartilhar cartão TidyTV"))
        },
        shareScreenshot = { png ->
            val dir = File(cacheDir, "share").apply { mkdirs() }
            val file = File(dir, "tv-screenshot.png").apply { writeBytes(png) }
            val uri = FileProvider.getUriForFile(this, "$packageName.files", file)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(send, "Compartilhar captura da TV"))
        },
        openStar = { runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(REPO))) } },
        openUrl = { url -> runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } },
        rating = dev.tidytv.app.data.RatingStore(File(filesDir, "rating.json")),
        requestReview = ::requestReview,
    ) }

    /**
     * 4 and 5 stars: Google Play's own review dialog when Play installed TidyTV; otherwise (or if Play declines
     * to show it) the store page, so a happy person always gets somewhere to rate.
     */
    private fun requestReview() {
        val openStore = {
            runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName"))) }
                .onFailure { runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$packageName"))) } }
            Unit
        }
        if (installerOf(packageName) != "com.android.vending") return openStore()
        val manager = com.google.android.play.core.review.ReviewManagerFactory.create(this)
        manager.requestReviewFlow().addOnCompleteListener { req ->
            if (req.isSuccessful) manager.launchReviewFlow(this, req.result) else openStore()
        }
    }

    /** A random id for this install, so Joe can tell two messages from one person apart. No account, no device id. */
    private fun installId(): String {
        val f = File(filesDir, "install-id")
        return runCatching { f.readText().trim() }.getOrNull()?.takeIf { it.isNotEmpty() }
            ?: java.util.UUID.randomUUID().toString().also { runCatching { f.writeText(it) } }
    }

    /** Which app installed TidyTV ("com.android.vending" for Google Play); null when Android won't say. */
    private fun installerOf(pkg: String): String? = runCatching {
        if (android.os.Build.VERSION.SDK_INT >= 30) packageManager.getInstallSourceInfo(pkg).installingPackageName
        else @Suppress("DEPRECATION") packageManager.getInstallerPackageName(pkg)
    }.getOrNull()

    /** A small GET for the update check; null on any error. */
    private fun httpGet(url: String): String? = runCatching {
        val c = java.net.URL(url).openConnection() as java.net.HttpURLConnection
        try {
            c.connectTimeout = 8_000
            c.readTimeout = 8_000
            c.setRequestProperty("Accept", "application/vnd.github+json")
            c.setRequestProperty("User-Agent", "TidyTV/${BuildConfig.VERSION_NAME}")
            if (c.responseCode != 200) null else c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }.getOrNull()

    /** Downloads an APK binary (e.g. official Termux / Termux:X11 from GitHub Releases), following redirects. */
    private suspend fun httpDownload(url: String, onProgress: (Long, Long) -> Unit): ByteArray? =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                var current = url
                var redirects = 0
                while (redirects < 6) {
                    val c = java.net.URL(current).openConnection() as java.net.HttpURLConnection
                    c.instanceFollowRedirects = false
                    c.connectTimeout = 15_000
                    c.readTimeout = 60_000
                    c.setRequestProperty("User-Agent", "TidyTV/${BuildConfig.VERSION_NAME}")
                    val code = c.responseCode
                    if (code in setOf(301, 302, 303, 307, 308)) {
                        val next = c.getHeaderField("Location")
                        c.disconnect()
                        if (next.isNullOrBlank()) return@runCatching null
                        current = java.net.URL(java.net.URL(current), next).toString()
                        redirects++
                        continue
                    }
                    if (code != 200) {
                        c.disconnect()
                        return@runCatching null
                    }
                    val total = c.contentLengthLong
                    val out = java.io.ByteArrayOutputStream()
                    try {
                        c.inputStream.use { input ->
                            val buf = ByteArray(32 * 1024)
                            var readTotal = 0L
                            var lastReport = 0L
                            while (true) {
                                val n = input.read(buf)
                                if (n < 0) break
                                out.write(buf, 0, n)
                                readTotal += n
                                if (readTotal - lastReport >= 256 * 1024 || readTotal == total) {
                                    lastReport = readTotal
                                    onProgress(readTotal, total)
                                }
                            }
                        }
                        out.toByteArray()
                    } finally {
                        c.disconnect()
                    }
                    return@runCatching out.toByteArray()
                }
                null
            }.getOrNull()
        }

    private fun shareLogs() {
        val file = vm.exportLogs(File(cacheDir, "share"), BuildConfig.VERSION_NAME)
        val uri = FileProvider.getUriForFile(this, "$packageName.files", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Log do TidyTV")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(send, "Compartilhar logs"))
    }
}
