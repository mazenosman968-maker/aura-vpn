package com.auravpn.app

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.os.SystemClock
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.auravpn.app.ads.AdsManager
import com.auravpn.app.servers.ServerRepository
import com.auravpn.app.vpn.ConnectionManager
import com.auravpn.app.vpn.OpenVpnEngine
import de.blinkt.openvpn.core.ICSOpenVPNApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import com.auravpn.app.servers.BlockAwareDns
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * The DNS-over-HTTPS fallback, except in a debug build whose files folder holds "no_dns_fallback":
 * that lets tests run on a network that blocks vpngate.net without getting around the block.
 */
private fun dns(app: Application): okhttp3.Dns =
    if (BuildConfig.DEBUG && File(app.filesDir, "no_dns_fallback").exists()) okhttp3.Dns.SYSTEM
    else BlockAwareDns.create(OkHttpClient())

/** Long-lived objects, created once per process. */
class AppGraph(app: Application) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val repository = ServerRepository(
        fetch = ServerRepository.httpFetcher(
            // VPN Gate sends 1–2 MB from Japan and is often slow: allow a full minute.
            OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS)
                .callTimeout(60, TimeUnit.SECONDS).dns(dns(app)).build(),
            listOfNotNull(BuildConfig.SERVER_MIRROR_URL.ifBlank { null }, ServerRepository.VPNGATE_URL, ServerRepository.VPNGATE_HTTPS_URL),
        ),
        cacheFile = File(app.filesDir, "vpngate.csv"),
    )
    val connection = ConnectionManager(
        // A real VPN Gate handshake takes 3–4 s from a good network; slow mobile links need far longer.
        // Servers also refuse an attempt now and then, so several are tried.
        OpenVpnEngine(app), scope, timeoutMs = 20_000, maxAttempts = 6, clock = SystemClock::elapsedRealtime,
        store = com.auravpn.app.vpn.PrefsConnectionStore(app.getSharedPreferences("aura", android.content.Context.MODE_PRIVATE)),
    )
    val ads = AdsManager(app)
    val connectGate = com.auravpn.app.ads.ConnectGate(clock = SystemClock::elapsedRealtime)
}

class AuraApp : ICSOpenVPNApplication() {
    lateinit var graph: AppGraph
        private set

    private var currentActivity: Activity? = null
    private var startedOnce = false

    /** Set while the system VPN permission dialog is open, so returning from it shows no app-open ad. */
    var suppressAppOpen = false

    override fun onCreate() {
        super.onCreate()
        graph = AppGraph(this)
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityResumed(a: Activity) { if (a is MainActivity) currentActivity = a }
            override fun onActivityDestroyed(a: Activity) { if (currentActivity === a) currentActivity = null }
            override fun onActivityCreated(a: Activity, b: Bundle?) = Unit
            override fun onActivityStarted(a: Activity) { if (a is MainActivity) currentActivity = a }
            override fun onActivityPaused(a: Activity) = Unit
            override fun onActivityStopped(a: Activity) = Unit
            override fun onActivitySaveInstanceState(a: Activity, b: Bundle) = Unit
        })
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                // App-open ad only when the user comes back to the app, never on the first launch.
                if (!startedOnce) { startedOnce = true; return }
                if (suppressAppOpen) return
                currentActivity?.let { graph.ads.showAppOpenIfReady(it) }
            }
        })
    }
}
