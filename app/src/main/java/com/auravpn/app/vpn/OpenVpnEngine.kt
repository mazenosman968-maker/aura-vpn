package com.auravpn.app.vpn

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import com.auravpn.app.servers.VpnGateServer
import de.blinkt.openvpn.core.ConfigParser
import de.blinkt.openvpn.core.ConnectionStatus
import de.blinkt.openvpn.core.IOpenVPNServiceInternal
import de.blinkt.openvpn.core.OpenVPNService
import de.blinkt.openvpn.core.ProfileManager
import de.blinkt.openvpn.core.VPNLaunchHelper
import de.blinkt.openvpn.core.VpnStatus
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import java.io.StringReader

/** Runs a VPN Gate server through ics-openvpn. The app's own traffic (ads) bypasses the tunnel. */
class OpenVpnEngine(private val context: Context) : VpnEngine {

    private val _events = MutableSharedFlow<EngineEvent>(extraBufferCapacity = 64)
    override val events: SharedFlow<EngineEvent> = _events

    private var lastLevel: ConnectionStatus? = null

    private val stateListener = object : VpnStatus.StateListener {
        override fun updateState(state: String?, logmessage: String?, localizedResId: Int, level: ConnectionStatus?, intent: Intent?) {
            if (level == lastLevel) return
            lastLevel = level
            when (level) {
                ConnectionStatus.LEVEL_CONNECTED -> _events.tryEmit(EngineEvent.Connected)
                ConnectionStatus.LEVEL_AUTH_FAILED -> _events.tryEmit(EngineEvent.Failed)
                ConnectionStatus.LEVEL_NOTCONNECTED -> _events.tryEmit(EngineEvent.Disconnected)
                ConnectionStatus.LEVEL_CONNECTING_SERVER_REPLIED, ConnectionStatus.LEVEL_CONNECTING_NO_SERVER_REPLY_YET,
                ConnectionStatus.LEVEL_NONETWORK, ConnectionStatus.LEVEL_VPNPAUSED -> _events.tryEmit(EngineEvent.Reconnecting)
                else -> Unit
            }
        }
        override fun setConnectedVPN(uuid: String?) = Unit
    }

    private val byteListener = VpnStatus.ByteCountListener { inBytes, outBytes, _, _ ->
        _events.tryEmit(EngineEvent.Bytes(inBytes, outBytes))
    }

    init {
        VpnStatus.addStateListener(stateListener)
        VpnStatus.addByteCountListener(byteListener)
    }

    override fun start(server: VpnGateServer) {
        try {
            val parser = ConfigParser()
            parser.parseConfig(StringReader(server.ovpnConfig))
            val profile = parser.convertProfile().apply {
                mName = "${server.countryLong} · ${server.hostName}"
                // VPN Gate hands every client a certificate signed with SHA1, which newer OpenSSL refuses at
                // OpenVPN's default level; the server side (Let's Encrypt) is unaffected.
                mTlSCertProfile = "insecure"
                // Exclude this app from the tunnel so ad requests use the user's real connection.
                mAllowedAppsVpnAreDisallowed = true
                mAllowedAppsVpn.add(context.packageName)
            }
            // A profile the library can't use (e.g. no certificates) would crash its service: skip the server.
            if (profile.checkProfile(context) != de.blinkt.openvpn.R.string.no_error_found) {
                _events.tryEmit(EngineEvent.Failed)
                return
            }
            ProfileManager.setTemporaryProfile(context, profile)
            lastLevel = null
            VPNLaunchHelper.startOpenVpn(profile, context, "aura-connect", true)
        } catch (e: Exception) {
            _events.tryEmit(EngineEvent.Failed)
        }
    }

    override fun stop() {
        val intent = Intent(context, OpenVPNService::class.java).setAction(OpenVPNService.START_SERVICE)
        context.bindService(intent, object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                runCatching { IOpenVPNServiceInternal.Stub.asInterface(binder).stopVPN(false) }
                runCatching { context.unbindService(this) }
            }
            override fun onServiceDisconnected(name: ComponentName?) = Unit
        }, Context.BIND_AUTO_CREATE)
    }
}
