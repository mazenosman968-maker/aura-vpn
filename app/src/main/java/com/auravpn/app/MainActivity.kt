package com.auravpn.app

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import kotlinx.coroutines.launch
import androidx.lifecycle.lifecycleScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auravpn.app.ads.BannerAd
import com.auravpn.app.ads.NativeAdCard
import com.auravpn.app.ui.components.CapsuleNav
import com.auravpn.app.ui.components.Tab
import com.auravpn.app.ui.home.HomeScreen
import com.auravpn.app.ui.servers.ServersScreen
import com.auravpn.app.ui.settings.SettingsActions
import com.auravpn.app.ui.settings.SettingsScreen
import com.auravpn.app.ui.theme.Aura
import com.auravpn.app.ui.theme.LocalScale
import com.auravpn.app.ui.theme.AuraTheme
import com.auravpn.app.vpn.VpnState

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()
    private val app get() = application as AuraApp
    private val ads get() = app.graph.ads

    private val vpnPermission = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        app.suppressAppOpen = false
        if (result.resultCode == RESULT_OK) startConnection()
    }
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        // Ads start after the first screen is up: starting them with the app made launch slow on weak phones.
        lifecycleScope.launch { kotlinx.coroutines.delay(1500); ads.gatherConsentAndInit(this@MainActivity) }
        // Ask for the status notification once, on a later launch: never on top of the VPN dialog or an ad.
        if (getSharedPreferences("aura", MODE_PRIVATE).getBoolean("has_connected", false)) askNotificationsOnce()
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AuraTheme { Root() }
            }
        }
    }

    @Composable
    private fun Root() {
        val ui by vm.ui.collectAsStateWithLifecycle()
        var tab by rememberSaveable { mutableStateOf(Tab.Home) }
        var dialog by rememberSaveable { mutableStateOf<String?>(null) }
        BackHandler(enabled = tab != Tab.Home) { tab = Tab.Home }
        val connected = ui.vpn is VpnState.Connected
        androidx.compose.runtime.LaunchedEffect(connected) {
            if (connected) getSharedPreferences("aura", MODE_PRIVATE).edit().putBoolean("has_connected", true).apply()
        }

        val prefs = remember { getSharedPreferences("aura", MODE_PRIVATE) }
        var favorites by remember { mutableStateOf(prefs.getStringSet("favorites", emptySet())!!.toSet()) }
        val toggleFavorite: (String) -> Unit = { code ->
            favorites = if (code in favorites) favorites - code else favorites + code
            prefs.edit().putStringSet("favorites", favorites).apply()
        }

        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize().background(Aura.Bg).systemBarsPadding()) {
        // The design's phone is 312 × 651 px below its status bar: scale it to fit this screen.
        val scale = minOf(maxWidth.value / 312f, maxHeight.value / 651f)
        CompositionLocalProvider(LocalScale provides scale) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) {
                when (tab) {
                    Tab.Home -> HomeScreen(
                        ui = ui,
                        onPower = ::onPowerTap,
                        onPickCountry = vm::selectCountry,
                        onOpenServers = { tab = Tab.Servers },
                        onOpenSettings = { tab = Tab.Settings },
                        onRetryServers = vm::refreshServers,
                        banner = { BannerAd(ads) },
                    )
                    Tab.Servers -> ServersScreen(
                        ui = ui,
                        favorites = favorites,
                        onToggleFavorite = toggleFavorite,
                        onBack = { tab = Tab.Home },
                        onSelect = { vm.select(it); tab = Tab.Home },
                        onRefresh = vm::refreshServers,
                        nativeAd = { NativeAdCard(ads) },
                    )
                    Tab.Settings -> SettingsScreen(
                        version = BuildConfig.VERSION_NAME,
                        actions = SettingsActions(
                            privacyPolicy = { dialog = "privacy" },
                            adPrivacy = if (ads.isPrivacyOptionsRequired()) ({ ads.showPrivacyOptions(this@MainActivity) }) else null,
                            rate = ::rateApp,
                            share = ::shareApp,
                            licenses = { dialog = "licenses" },
                        ),
                        onBack = { tab = Tab.Home },
                    )
                }
            }
            CapsuleNav(tab, { tab = it })
        }
        }
        }
        if (adIntro) AdIntroDialog(onWatch = ::watchAdAndConnect, onSkip = { adIntro = false })
        when (dialog) {
            "privacy" -> InfoDialog("سياسة الخصوصية", onDismiss = { dialog = null }) {
                AndroidView({ WebView(it).apply { setBackgroundColor(0); loadUrl("file:///android_asset/privacy-policy.html") } }, Modifier.height(420.dp))
            }
            "licenses" -> InfoDialog("المصدر المفتوح والتراخيص", onDismiss = { dialog = null }) {
                Text(LICENSES_TEXT + BuildConfig.SOURCE_URL.ifBlank { "" }.let { if (it.isEmpty()) "" else "\n\nالكود المصدري: $it" })
            }
        }
    }

    /** Google's required intro before a rewarded ad: what it is for, and a way out. Starts by itself after 3 s. */
    @Composable
    private fun AdIntroDialog(onWatch: () -> Unit, onSkip: () -> Unit) {
        var seconds by remember { mutableStateOf(3) }
        androidx.compose.runtime.LaunchedEffect(Unit) {
            while (seconds > 0) { kotlinx.coroutines.delay(1000); seconds-- }
            onWatch()
        }
        AlertDialog(
            onDismissRequest = onSkip,
            confirmButton = { TextButton(onClick = onWatch) { Text("مشاهدة الآن", color = Aura.Accent) } },
            dismissButton = { TextButton(onClick = onSkip) { Text("لا شكراً", color = Aura.Muted) } },
            title = { Text("اتصال مجاني") },
            text = { Text("شاهد إعلان قصير للآخر، وبعده هيتم الاتصال تلقائياً.\n\nالإعلان هيبدأ خلال $seconds…") },
            containerColor = Aura.Card,
        )
    }

    @Composable
    private fun InfoDialog(title: String, onDismiss: () -> Unit, body: @Composable () -> Unit) {
        AlertDialog(
            onDismissRequest = onDismiss,
            confirmButton = { TextButton(onClick = onDismiss) { Text("تم") } },
            title = { Text(title) },
            text = body,
            containerColor = Aura.Card,
        )
    }

    private fun onPowerTap() {
        if (vm.ui.value.waitingForServers) { vm.disconnect(); return }
        when (vm.ui.value.vpn) {
            is VpnState.Connected -> { vm.disconnect(); ads.showInterstitialIfReady(this) }
            is VpnState.Connecting -> vm.disconnect()
            else -> {
                val permission = VpnService.prepare(this)
                if (permission == null) startConnection()
                else { app.suppressAppOpen = true; vpnPermission.launch(permission) }
            }
        }
    }

    /** True while the "watch an ad to connect" notice is up (Google requires it before a rewarded ad). */
    private var adIntro by mutableStateOf(false)

    /** Connecting costs a rewarded ad when one is loaded; without one the app connects (and shows any interstitial). */
    private fun startConnection() {
        when (app.graph.connectGate.next(ads.rewardedReady())) {
            com.auravpn.app.ads.ConnectGate.Step.Connect -> { vm.connect(); ads.showInterstitialIfReady(this) }
            com.auravpn.app.ads.ConnectGate.Step.ShowRewardedAd -> adIntro = true
        }
    }

    private fun watchAdAndConnect() {
        adIntro = false
        ads.showRewarded(this,
            onReward = { app.graph.connectGate.rewarded(); vm.connect() },
            onClosed = { earned, shown ->
                when {
                    !shown -> vm.connect()   // the ad broke: never leave the user without a VPN because of it
                    !earned -> android.widget.Toast.makeText(this, "الإعلان اتقفل قبل ما يخلص. اضغط اتصال وكمّل الإعلان عشان تتصل", android.widget.Toast.LENGTH_LONG).show()
                }
            },
        )
    }

    private fun askNotificationsOnce() {
        if (Build.VERSION.SDK_INT < 33) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return
        val prefs = getSharedPreferences("aura", MODE_PRIVATE)
        if (prefs.getBoolean("asked_notifications", false)) return
        prefs.edit().putBoolean("asked_notifications", true).apply()
        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun rateApp() {
        val pkg = packageName
        try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg"))) }
        catch (_: ActivityNotFoundException) { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$pkg"))) }
    }

    private fun shareApp() {
        val text = "جرّب Aura VPN مجاناً: https://play.google.com/store/apps/details?id=$packageName"
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "شارك التطبيق"))
    }

    companion object {
        private const val LICENSES_TEXT =
            "Aura VPN برنامج مفتوح المصدر بترخيص GNU GPL الإصدار 2.\n\n" +
                "مبني على ics-openvpn © Arne Schwabe (GPLv2) وOpenVPN.\n" +
                "السيرفرات من مشروع VPN Gate الأكاديمي (جامعة تسوكوبا، اليابان)، يديرها متطوعون."
    }
}
