package com.auravpn.app.ui.home

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.auravpn.app.MainUi
import com.auravpn.app.servers.ServerRanker
import com.auravpn.app.ui.components.AuraIcons
import com.auravpn.app.ui.components.FlagCircle
import com.auravpn.app.ui.components.IconSquare
import com.auravpn.app.ui.components.countryNameAr
import com.auravpn.app.ui.components.formatElapsed
import com.auravpn.app.ui.components.formatMb
import com.auravpn.app.ui.theme.Aura
import com.auravpn.app.ui.theme.LocalScale
import com.auravpn.app.ui.theme.u
import com.auravpn.app.ui.theme.us
import com.auravpn.app.vpn.VpnState

private val Ltr = TextStyle(textDirection = TextDirection.Ltr)
private val Centered = androidx.compose.ui.text.style.LineHeightStyle(androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center, androidx.compose.ui.text.style.LineHeightStyle.Trim.None)

@Composable
fun HomeScreen(
    ui: MainUi,
    onPower: () -> Unit,
    onPickCountry: (String) -> Unit,
    onOpenServers: () -> Unit,
    onOpenSettings: () -> Unit,
    onRetryServers: () -> Unit,
    loadingAd: Boolean = false,
) {
    val vpn = ui.vpn
    val on = vpn is VpnState.Connected
    val connecting = vpn is VpnState.Connecting || ui.waitingForServers || loadingAd
    var powerCenterY by remember { mutableFloatStateOf(-1f) }

    // When the screen is too short for everything, it all shrinks a little (down to 80%) so the
    // server button stays on screen without scrolling.
    val base = LocalScale.current
    var fit by remember { mutableFloatStateOf(1f) }
    val scroll = rememberScrollState()
    LaunchedEffect(scroll.maxValue, scroll.viewportSize) {
        val viewport = scroll.viewportSize
        if (scroll.maxValue > 0 && viewport > 0) fit = (fit * viewport / (viewport + scroll.maxValue)).coerceAtLeast(0.8f)
    }
    CompositionLocalProvider(LocalScale provides base * fit) {
    Box(Modifier.fillMaxSize()) {
        AuroraAndMap(on = on, powerCenterY = powerCenterY)
        Column(Modifier.fillMaxSize()) {
            Column(
                Modifier.fillMaxWidth().weight(1f).verticalScroll(scroll).padding(start = 18.u, end = 18.u, top = 18.u),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Header: logo at the start, settings button at the end
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("◆", color = Aura.Text, fontSize = 17.us)
                    Spacer(Modifier.width(8.u))
                    Text("Aura VPN", color = Aura.Text, fontSize = 19.us, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    IconSquare(AuraIcons.Settings, "الإعدادات", onOpenSettings)
                }
                Spacer(Modifier.height(22.u))
                StatusBadge(vpn, ui.waitingForServers)
                Spacer(Modifier.height(16.u))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    val c = vpn as? VpnState.Connected
                    Stat("تنزيل", formatMb(c?.bytesIn ?: 0))
                    Stat("رفع", formatMb(c?.bytesOut ?: 0))
                    Stat("Ping", c?.server?.pingMs?.takeIf { it > 0 }?.let { "$it ms" } ?: "--", if (c != null) Aura.Accent else Aura.Text)
                }
                Spacer(Modifier.height(36.u))
                PowerButton(on, connecting, onPower, Modifier.onGloballyPositioned { powerCenterY = it.boundsInRoot().center.y })
                Spacer(Modifier.height(24.u))
                Text(formatElapsed(if (on) ui.elapsedSec else 0), color = Aura.Text, fontSize = 28.us, fontWeight = FontWeight.Bold,
                    letterSpacing = 2.us, style = Ltr)
                Text(
                    if (loadingAd) "جارٍ تحميل الإعلان…" else if (ui.waitingForServers) "جارٍ تحميل السيرفرات…" else when (vpn) {
                        is VpnState.Connected -> if (vpn.reconnecting) "انقطع الاتصال لحظة، جارٍ إعادته…" else "IP الجديد: \u2066${vpn.server.ip}\u2069"
                        is VpnState.Connecting -> "جارٍ الاتصال بـ ${countryNameAr(vpn.server.countryCode, vpn.server.countryLong)}… (${vpn.attempt}/${vpn.total})"
                        is VpnState.Error -> if (vpn.reason == VpnState.Reason.NoServers) "تأكد من الإنترنت واضغط للمحاولة مرة أخرى" else "تعذّر الاتصال، اضغط للمحاولة مرة أخرى"
                        VpnState.Disconnected -> "اضغط للاتصال"
                    },
                    color = if (vpn is VpnState.Error && !ui.waitingForServers) Aura.Red else Aura.Muted, fontSize = 12.us,
                )
                // Connecting plays an ad: say so on the button's caption, so the tap is the user's choice to watch it.
                if (!loadingAd && !ui.waitingForServers && (vpn is VpnState.Disconnected || vpn is VpnState.Error))
                    Text("شاهد إعلان", color = Aura.Accent, fontSize = 11.us, modifier = Modifier.padding(top = 2.u))
                Spacer(Modifier.height(16.u))
                FlagChips(ui, onPickCountry, onRetryServers)
                Spacer(Modifier.height(10.u))
                ServerChip(ui, onOpenServers)
                Spacer(Modifier.height(14.u))
            }
        }
    }
    }
}

/** The aurora glow and dotted world map behind the power button (docs/design-b.html .aur and .map). */
@Composable
private fun AuroraAndMap(on: Boolean, powerCenterY: Float) {
    val density = LocalDensity.current.density
    val scale = LocalScale.current
    var top by remember { mutableFloatStateOf(0f) }
    // Drawn on its own layer and from a cached dot list: the pulse and timer don't redraw the map.
    Spacer(Modifier.fillMaxSize().onGloballyPositioned { top = it.positionInRoot().y }.graphicsLayer().drawWithCache {
        if (powerCenterY < 0) return@drawWithCache onDrawBehind { }
        val powerCenterY = powerCenterY - top
        val s = scale * density                 // design px → screen px (vertical)
        val sx = size.width / 312f              // design px → screen px (horizontal)
        // Aurora: box 392 × 320 starting 40 px left of the screen, centered 145 px above the button center
        val aTop = powerCenterY - 145 * s
        val g1 = if (on) Color(0xFF24E39B).copy(alpha = 0.55f) else Color(0xFFFF5A5A).copy(alpha = 0.25f)
        val g2 = Color(0xFF6E5AFF).copy(alpha = if (on) 0.35f else 0.22f)
        // Map: box 312 × 260, the button center sits 115 px below its top
        val mTop = powerCenterY - 115 * s
        val h = 260 * s
        val w = size.width
        val blobs = listOf(
            floatArrayOf(0.30f * w, mTop + 0.45f * h, 0.288f * w, 0.228f * h),
            floatArrayOf(0.72f * w, mTop + 0.40f * h, 0.18f * w, 0.18f * h),
            floatArrayOf(0.62f * w, mTop + 0.75f * h, 0.132f * w, 0.132f * h),
        )
        val step = 9 * s
        val r = 1.2f * s
        val dot = Color.White.copy(alpha = 0.28f)
        val points = ArrayList<Offset>()
        var y = mTop + step / 2
        while (y < mTop + h) {
            var x = step / 2
            while (x < w) {
                if (blobs.any { b -> val dx = (x - b[0]) / b[2]; val dy = (y - b[1]) / b[3]; dx * dx + dy * dy <= 1f }) points += Offset(x, y)
                x += step
            }
            y += step
        }
        onDrawBehind {
            ellipseGlow(g2, Offset(77.6f * sx, aTop + 128 * s), 213 * sx, 149 * s)
            ellipseGlow(g1, Offset(size.width / 2, aTop + 224 * s), 166 * sx, 190 * s)
            drawPoints(points, PointMode.Points, dot, strokeWidth = 2 * r, cap = StrokeCap.Round)
        }
    })
}

private fun DrawScope.ellipseGlow(color: Color, center: Offset, rx: Float, ry: Float) {
    withTransform({ scale(rx / ry, 1f, center) }) {
        drawCircle(Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), center, ry), ry, center)
    }
}

@Composable
private fun StatusBadge(vpn: VpnState, waiting: Boolean) {
    val (text, color) = when {
        waiting || vpn is VpnState.Connecting -> "… جارٍ الاتصال" to Aura.Purple2
        vpn is VpnState.Connected && vpn.reconnecting -> "… جارٍ إعادة الاتصال" to Aura.Purple2
        vpn is VpnState.Connected -> "✓ متصل" to Aura.Accent
        else -> "● غير متصل" to Aura.Red
    }
    val bg = if (waiting || vpn is VpnState.Connecting || (vpn is VpnState.Connected && vpn.reconnecting)) Aura.Purple1.copy(alpha = 0.18f) else if (vpn is VpnState.Connected) Aura.Accent.copy(alpha = 0.15f) else Color(0xFFFF5A5A).copy(alpha = 0.15f)
    Text(text, color = color, fontSize = 12.us, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clip(RoundedCornerShape(20.u)).background(bg).padding(horizontal = 14.u, vertical = 6.u))
}

@Composable
private fun Stat(label: String, value: String, valueColor: Color = Aura.Text) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        // Fixed line heights: Arabic and Latin labels otherwise sit at different heights.
        Text(label, color = Aura.Muted, fontSize = 11.us, style = TextStyle(lineHeight = 15.us, lineHeightStyle = Centered))
        Text(value, color = valueColor, fontSize = 17.us, fontWeight = FontWeight.Bold,
            style = TextStyle(textDirection = TextDirection.Ltr, lineHeight = 23.us, lineHeightStyle = Centered))
    }
}

@Composable
private fun PowerButton(on: Boolean, connecting: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val pulse = rememberInfiniteTransition(label = "pulse")
    val k by pulse.animateFloat(1f, if (connecting) 1.05f else 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "k")
    val s = LocalScale.current * LocalDensity.current.density
    val ring = when { on -> Aura.Accent; connecting -> Aura.Purple2; else -> Color.White }
    val (a1, a2) = if (on || connecting) 0.12f to 0.06f else 0.04f to 0.02f
    val fill = if (on) listOf(Aura.Accent, Aura.Accent2) else listOf(Color(0xFF2A303B), Color(0xFF1A1E26))
    Box(
        modifier.size(120.u).scale(k)
            .drawBehind {
                if (on) drawCircle(Brush.radialGradient(listOf(Aura.Accent.copy(alpha = 0.45f), Color.Transparent), center.copy(y = center.y + 20 * s), 110 * s), 110 * s, center.copy(y = center.y + 20 * s))
                ringRect(ring.copy(alpha = a2), 26 * s, (36 + 26) * s)
                ringRect(ring.copy(alpha = a1), 12 * s, (36 + 12) * s)
            }
            .clip(RoundedCornerShape(36.u))
            .background(Brush.linearGradient(fill))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(AuraIcons.Power, if (on) "قطع الاتصال" else "اتصال", tint = if (on) Aura.OnAccent else Aura.Muted, modifier = Modifier.size(50.u))
    }
}

private fun DrawScope.ringRect(color: Color, spread: Float, radius: Float) {
    drawRoundRect(color, Offset(-spread, -spread), Size(size.width + 2 * spread, size.height + 2 * spread), CornerRadius(radius))
}

@Composable
private fun FlagChips(ui: MainUi, onPick: (String) -> Unit, onRetry: () -> Unit) {
    val best = ServerRanker.bestPerCountry(ui.servers)
    when {
        best.isEmpty() && ui.loading -> Box(Modifier.height(44.u), contentAlignment = Alignment.Center) { Text("جارٍ تحميل السيرفرات…", color = Aura.Muted, fontSize = 12.us) }
        best.isEmpty() -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.height(44.u), verticalAlignment = Alignment.CenterVertically) {
                Text("تعذّر تحميل السيرفرات", color = Aura.Red, fontSize = 12.us)
                Spacer(Modifier.width(10.u))
                Text("إعادة المحاولة", color = Aura.Accent, fontSize = 12.us, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(RoundedCornerShape(10.u)).clickable(onClick = onRetry).padding(6.u))
            }
            ui.loadProblem?.let { Text("السبب: ${it.ar}", color = Aura.Muted, fontSize = 11.us) }
        }
        else -> {
            // The current country (chosen, or the fastest) sits in the middle, bigger, with a green ring.
            val center = ui.selected?.countryCode ?: best.first().countryCode
            val others = best.map { it.countryCode }.filter { it != center }.take(4)
            val row = others.take(2) + center + others.drop(2)
            Row(Modifier.height(44.u), horizontalArrangement = Arrangement.spacedBy(8.u), verticalAlignment = Alignment.CenterVertically) {
                row.forEach { code ->
                    val big = code == center
                    FlagCircle(
                        code, if (big) 44.u else 30.u,
                        Modifier.clip(RoundedCornerShape(50)).clickable { onPick(code) },
                        border = if (big) 2.5.u else 1.5.u,
                        borderColor = if (big) Aura.Accent else Color.White.copy(alpha = 0.25f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ServerChip(ui: MainUi, onClick: () -> Unit) {
    val sel = ui.selected
    Row(
        Modifier.clip(RoundedCornerShape(14.u)).border(1.u, Aura.Outline, RoundedCornerShape(14.u))
            .clickable(onClick = onClick).padding(horizontal = 14.u, vertical = 6.u),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(if (sel == null) "⚡ أسرع سيرفر" else countryNameAr(sel.countryCode, sel.countryLong), color = Aura.Text, fontSize = 12.us)
        Spacer(Modifier.width(4.u))
        Icon(AuraIcons.ExpandMore, null, tint = Aura.Text, modifier = Modifier.size(12.u))
    }
}
