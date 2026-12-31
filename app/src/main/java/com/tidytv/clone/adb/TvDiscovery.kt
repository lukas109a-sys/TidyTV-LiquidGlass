package com.tidytv.clone.adb

import android.content.Context
import android.net.wifi.WifiManager
import com.tidytv.clone.model.DiscoveredTv
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

object TvDiscovery {

    /**
     * Scans the local Wi-Fi /24 subnet on ADB port 5555 to locate Smart TVs
     * with USB/Network Debugging enabled.
     */
    suspend fun scanSubnet(context: Context): List<DiscoveredTv> = withContext(Dispatchers.IO) {
        val prefix = getLocalSubnetPrefix(context) ?: return@withContext emptyList()
        coroutineScope {
            (1..254).map { host ->
                async {
                    val ip = "$prefix$host"
                    if (isPortOpen(ip, 5555, timeoutMs = 180)) {
                        DiscoveredTv(ip = ip, port = 5555, label = "Smart TV ($ip)")
                    } else {
                        null
                    }
                }
            }.awaitAll().filterNotNull()
        }
    }

    private fun isPortOpen(ip: String, port: Int, timeoutMs: Int): Boolean {
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(ip, port), timeoutMs)
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    @Suppress("DEPRECATION")
    private fun getLocalSubnetPrefix(context: Context): String? {
        return try {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            val ipInt = wm.connectionInfo.ipAddress
            if (ipInt == 0) return null
            val b1 = ipInt and 0xff
            val b2 = (ipInt shr 8) and 0xff
            val b3 = (ipInt shr 16) and 0xff
            "$b1.$b2.$b3."
        } catch (_: Exception) {
            null
        }
    }
}
