package com.auravpn.app.ads

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.auravpn.app.BuildConfig
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView

/** Adaptive banner. Shows nothing until ads may be requested (consent + SDK ready). */
@Composable
fun BannerAd(ads: AdsManager, modifier: Modifier = Modifier) {
    val ready by ads.ready.collectAsState()
    if (!ready) return
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val width = maxWidth.value.toInt()
        val context = LocalContext.current
        val adView = remember(width) {
            AdView(context).apply {
                adUnitId = BuildConfig.AD_BANNER
                setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, width))
                loadAd(AdRequest.Builder().build())
            }
        }
        DisposableEffect(adView) { onDispose { adView.destroy() } }
        AndroidView({ adView }, Modifier.fillMaxWidth())
    }
}

/** Native ad styled like a server card, labelled "إعلان" as AdMob policy requires. */
@Composable
fun NativeAdCard(ads: AdsManager, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val ready by ads.ready.collectAsState()
    var ad by remember { mutableStateOf<NativeAd?>(null) }
    LaunchedEffect(ready) { if (ready && ad == null) ads.loadNative(context) { ad = it } }
    DisposableEffect(Unit) { onDispose { ad?.destroy() } }
    val current = ad ?: return
    AndroidView(factory = ::buildNativeView, update = { it.bind(current) }, modifier = modifier.fillMaxWidth())
}

private class NativeRefs(val icon: ImageView, val headline: TextView, val body: TextView, val cta: Button)

private fun dp(ctx: Context, v: Int) = (v * ctx.resources.displayMetrics.density).toInt()

private fun buildNativeView(ctx: Context): NativeAdView {
    val root = NativeAdView(ctx)
    val row = LinearLayout(ctx).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(ctx, 16), dp(ctx, 12), dp(ctx, 16), dp(ctx, 12))
        background = GradientDrawable().apply { setColor(0xFFF3F3F3.toInt()); cornerRadius = dp(ctx, 16).toFloat() }
    }
    val icon = ImageView(ctx).apply { layoutParams = LinearLayout.LayoutParams(dp(ctx, 44), dp(ctx, 44)) }
    val texts = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(ctx, 12); marginEnd = dp(ctx, 8) }
    }
    val badge = TextView(ctx).apply {
        text = "Ad"; textSize = 10f; setTextColor(Color.BLACK)
        setPadding(dp(ctx, 6), dp(ctx, 1), dp(ctx, 6), dp(ctx, 1))
        background = GradientDrawable().apply { setColor(0xFFF5B400.toInt()); cornerRadius = dp(ctx, 3).toFloat() }
    }
    val headline = TextView(ctx).apply { textSize = 14f; setTextColor(0xFF222222.toInt()); maxLines = 1 }
    val body = TextView(ctx).apply { textSize = 12f; setTextColor(0xFF555555.toInt()); maxLines = 2 }
    val cta = Button(ctx).apply {
        isAllCaps = false; textSize = 13f; setTextColor(0xFF04140D.toInt()); minHeight = 0; minimumHeight = 0
        background = GradientDrawable().apply { setColor(0xFF24E39B.toInt()); cornerRadius = dp(ctx, 16).toFloat() }
        setPadding(dp(ctx, 14), dp(ctx, 6), dp(ctx, 14), dp(ctx, 6))
    }
    texts.addView(badge, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
    texts.addView(headline); texts.addView(body)
    row.addView(icon); row.addView(texts); row.addView(cta)
    root.addView(row)
    root.iconView = icon; root.headlineView = headline; root.bodyView = body; root.callToActionView = cta
    root.tag = NativeRefs(icon, headline, body, cta)
    return root
}

private fun NativeAdView.bind(ad: NativeAd) {
    val r = tag as NativeRefs
    r.headline.text = ad.headline
    r.body.text = ad.body.orEmpty()
    r.cta.text = ad.callToAction ?: "افتح"
    ad.icon?.drawable?.let { r.icon.setImageDrawable(it); r.icon.visibility = android.view.View.VISIBLE }
        ?: run { r.icon.visibility = android.view.View.GONE }
    setNativeAd(ad)
}
