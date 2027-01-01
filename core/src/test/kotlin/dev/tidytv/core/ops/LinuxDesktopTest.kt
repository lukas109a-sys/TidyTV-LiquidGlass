package dev.tidytv.core.ops

import dev.tidytv.core.testing.FakeTv
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LinuxDesktopTest {

    @Test
    fun selectsExactTermuxUrlForTvAbi() {
        assertTrue(LinuxDesktop.termuxUrlForAbi("arm64-v8a").endsWith("_arm64-v8a.apk"))
        assertTrue(LinuxDesktop.termuxUrlForAbi("armeabi-v7a").endsWith("_armeabi-v7a.apk"))
        assertTrue(LinuxDesktop.termuxUrlForAbi("x86_64").endsWith("_x86_64.apk"))
        assertTrue(LinuxDesktop.termuxUrlForAbi("unknown").endsWith("_universal.apk"))
    }

    @Test
    fun installAndSetupInstallsApksOptimizesTvAndWritesScripts() = runTest {
        val tv = FakeTv.googleTv(sdk = 33).apply {
            props["ro.product.cpu.abi"] = "arm64-v8a"
        }
        val log = MemoryActionLog()
        val linux = LinuxDesktop(tv, log, sleep = {})
        val downloadedUrls = mutableListOf<String>()

        val outcome = linux.installAndSetup(
            downloadApk = { url, _ ->
                downloadedUrls += url
                "fake-apk".toByteArray()
            },
        )

        assertTrue(outcome is LinuxDesktopOutcome.InstallerStarted)
        assertEquals(2, downloadedUrls.size)
        assertTrue(downloadedUrls[0].endsWith("_arm64-v8a.apk"))
        assertEquals(LinuxDesktop.TERMUX_X11_URL, downloadedUrls[1])

        assertTrue(LinuxDesktop.TERMUX_PKG in tv.installed)
        assertTrue(LinuxDesktop.X11_PKG in tv.installed)
        assertEquals("false", tv.settings["global/settings_enable_monitor_phantom_procs"])
        assertEquals("1", tv.settings["global/enable_freeform_support"])
        assertTrue("${LinuxDesktop.TERMUX_HOME}/.termux/termux.properties" in tv.files)
        assertTrue("${LinuxDesktop.TERMUX_HOME}/start-desktop.sh" in tv.files)
        assertTrue("${LinuxDesktop.TERMUX_HOME}/loja-linux.sh" in tv.files)
        assertTrue("${LinuxDesktop.TERMUX_HOME}/install-desktop.sh" in tv.files)
        assertTrue("com.termux/.RunCommandService" in tv.launched)
    }

    @Test
    fun launchDesktopStartsX11AndUninstallRemovesPackages() = runTest {
        val tv = FakeTv.googleTv(sdk = 31).apply {
            installed += listOf(LinuxDesktop.TERMUX_PKG, LinuxDesktop.X11_PKG)
            files[LinuxDesktop.TERMUX_BASH] = "bash"
            files[LinuxDesktop.READY_MARKER] = "1"
        }
        val linux = LinuxDesktop(tv, MemoryActionLog(), sleep = {})

        val launched = linux.launchDesktop(legacyDrawing = true)
        assertTrue(launched is LinuxDesktopOutcome.Launched)
        assertTrue(LinuxDesktop.X11_ACTIVITY in tv.launched)

        val removed = linux.uninstall()
        assertTrue(removed is LinuxDesktopOutcome.Uninstalled)
        assertFalse(LinuxDesktop.TERMUX_PKG in tv.installed)
        assertFalse(LinuxDesktop.X11_PKG in tv.installed)
    }
}
