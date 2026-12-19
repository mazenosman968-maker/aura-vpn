package com.auravpn.app.ui.servers

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import com.auravpn.app.MainUi
import com.auravpn.app.servers.ServerRanker
import com.auravpn.app.servers.VpnGateServer
import com.auravpn.app.ui.components.AuraIcons
import com.auravpn.app.ui.components.FlagCircle
import com.auravpn.app.ui.components.ScreenHeader
import com.auravpn.app.ui.components.countryNameAr
import com.auravpn.app.ui.theme.Aura
import com.auravpn.app.ui.theme.u
import com.auravpn.app.ui.theme.us

private enum class Filter(val label: String) { All("الكل"), Streaming("ستريم"), Gaming("ألعاب") }

private data class CountryRow(val best: VpnGateServer, val count: Int, val note: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServersScreen(
    ui: MainUi,
    favorites: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onBack: () -> Unit,
    onSelect: (VpnGateServer) -> Unit,
    onRefresh: () -> Unit,
    nativeAd: @Composable () -> Unit,
) {
    var filter by rememberSaveable { mutableStateOf(Filter.All) }
    var query by rememberSaveable { mutableStateOf("") }
    val counts = ui.servers.groupingBy { it.countryCode }.eachCount()
    fun rows(list: List<VpnGateServer>, note: (VpnGateServer) -> String) =
        list.distinctBy { it.countryCode }.map { CountryRow(it, counts[it.countryCode] ?: 1, note(it)) }
    val all = rows(ServerRanker.bestPerCountry(ui.servers)) { "${counts[it.countryCode] ?: 1} سيرفر" }
    val gaming = rows(ServerRanker.gaming(ui.servers)) { "مناسب للألعاب" }
    val streaming = rows(ServerRanker.streaming(ui.servers)) { "مناسب للمشاهدة" }

    // Typing a service name finds the right group, as the search hint promises.
    val q = query.trim().lowercase()
    // A keyword matches once it is typed in full, or from 4 letters on: "ال" alone begins most country names.
    fun matches(words: List<String>) = words.any { q.contains(it) || (q.length >= 4 && it.startsWith(q)) }
    val searchFilter = when {
        q.isEmpty() -> null
        matches(listOf("نتفليكس", "netflix", "يوتيوب", "youtube", "ستريم", "شاهد")) -> Filter.Streaming
        matches(listOf("ببجي", "pubg", "فري فاير", "free fire", "ألعاب", "العاب", "games")) -> Filter.Gaming
        else -> null
    }
    val sections: List<Pair<String, List<CountryRow>>> = when {
        q.isNotEmpty() && searchFilter == null -> listOf("نتائج البحث" to all.filter {
            countryNameAr(it.best.countryCode, it.best.countryLong).contains(q) || it.best.countryLong.lowercase().contains(q)
        })
        (searchFilter ?: filter) == Filter.Gaming -> listOf("ألعاب" to gaming)
        (searchFilter ?: filter) == Filter.Streaming -> listOf("ستريم" to streaming)
        else -> buildList {
            val fav = all.filter { it.best.countryCode in favorites }
            if (fav.isNotEmpty()) add("المفضلة" to fav)
            add("ألعاب" to gaming.take(2))
            add("ستريم" to streaming.take(2))
            add("كل الدول" to all)
        }
    }

    Column(Modifier.fillMaxSize().padding(start = 18.u, end = 18.u, top = 18.u)) {
        ScreenHeader("السيرفرات", onBack)
        Spacer(Modifier.height(14.u))
        SearchField(query) { query = it }
        Spacer(Modifier.height(12.u))
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.u)).background(Aura.Card).padding(4.u)) {
            Filter.entries.forEach { f ->
                val on = f == (searchFilter ?: filter)
                Text(
                    f.label, color = if (on) Aura.OnAccent else Aura.Text, fontSize = 12.us,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Normal, textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.u))
                        .background(if (on) Aura.Accent else Color.Transparent)
                        .clickable { filter = f; query = "" }.padding(8.u),
                )
            }
        }
        PullToRefreshBox(isRefreshing = ui.loading && ui.servers.isNotEmpty(), onRefresh = onRefresh, modifier = Modifier.weight(1f)) {
            when {
                ui.servers.isEmpty() && ui.loading -> Message("جارٍ تحميل السيرفرات…", null, null)
                ui.servers.isEmpty() -> Message("تعذّر تحميل السيرفرات", "تأكد من اتصالك بالإنترنت", onRefresh)
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    sections.forEachIndexed { i, (title, list) ->
                        item(key = "h$i") { Text(title, color = Aura.Muted, fontSize = 11.us, modifier = Modifier.padding(top = 12.u)) }
                        item(key = "g$i") {
                            if (list.isEmpty()) Text("لا توجد نتائج", color = Aura.Muted, fontSize = 13.us, modifier = Modifier.padding(vertical = 12.u))
                            else Group(list, favorites, onToggleFavorite, onSelect)
                        }
                        // The in-list ad sits after the streaming group (as in the design), or after the only group.
                        if (i == (if (sections.size > 1) sections.size - 2 else 0))
                            item(key = "ad") { Box(Modifier.padding(top = 10.u)) { nativeAd() } }
                    }
                    item { Spacer(Modifier.height(12.u)) }
                }
            }
        }
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.u)).background(Aura.Card).padding(horizontal = 14.u, vertical = 11.u),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("🔍", fontSize = 13.us)
        Spacer(Modifier.width(8.u))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text("ابحث: دولة، نتفليكس، ببجي…", color = Aura.Muted, fontSize = 13.us, maxLines = 1)
            BasicTextField(value, onChange, singleLine = true, cursorBrush = SolidColor(Aura.Accent),
                textStyle = TextStyle(color = Aura.Text, fontSize = 13.us), modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun Group(rows: List<CountryRow>, favorites: Set<String>, onToggleFavorite: (String) -> Unit, onSelect: (VpnGateServer) -> Unit) {
    Column(Modifier.padding(top = 6.u).fillMaxWidth().clip(RoundedCornerShape(16.u)).background(Aura.Card)) {
        rows.forEachIndexed { i, row ->
            if (i > 0) HorizontalDivider(color = Aura.Divider, thickness = 1.u)
            val code = row.best.countryCode
            Row(
                Modifier.fillMaxWidth().clickable { onSelect(row.best) }.padding(horizontal = 12.u, vertical = 11.u),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FlagCircle(code, 26.u)
                Spacer(Modifier.width(10.u))
                Column(Modifier.weight(1f)) {
                    Text(countryNameAr(code, row.best.countryLong), color = Aura.Text, fontSize = 13.us, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(row.note, color = Aura.Muted, fontSize = 11.us)
                }
                Ping(row.best.pingMs)
                Spacer(Modifier.width(10.u))
                val fav = code in favorites
                Icon(
                    if (fav) AuraIcons.HeartFilled else AuraIcons.Heart, if (fav) "إزالة من المفضلة" else "إضافة للمفضلة",
                    tint = if (fav) Aura.Accent else Aura.Star,
                    modifier = Modifier.clip(RoundedCornerShape(8.u)).clickable { onToggleFavorite(code) }.padding(2.u).size(14.u),
                )
            }
        }
    }
}

@Composable
private fun Ping(ms: Int) {
    if (ms <= 0) { Text("—", color = Aura.Muted, fontSize = 11.us); return }
    val (color, bars) = when { ms < 100 -> Aura.Accent to 4; ms < 200 -> Aura.Yellow to 3; else -> Aura.Red to 2 }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("${ms}ms", color = color, fontSize = 11.us, style = TextStyle(textDirection = TextDirection.Ltr))
        Spacer(Modifier.width(6.u))
        // Signal bars rise left to right whatever the layout direction.
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.u), verticalAlignment = Alignment.Bottom) {
                listOf(5, 8, 11, 14).take(bars).forEach { h ->
                    Box(Modifier.width(3.u).height(h.u).clip(RoundedCornerShape(1.u)).background(color))
                }
            }
        }
    }
}

@Composable
private fun Message(title: String, hint: String?, onRetry: (() -> Unit)?) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(title, color = Aura.Text, fontSize = 15.us, fontWeight = FontWeight.SemiBold)
        hint?.let { Text(it, color = Aura.Muted, fontSize = 12.us, modifier = Modifier.padding(top = 4.u)) }
        onRetry?.let {
            Text("إعادة المحاولة", color = Aura.OnAccent, fontSize = 13.us, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 14.u).clip(RoundedCornerShape(14.u)).background(Aura.Accent).clickable(onClick = it)
                    .padding(horizontal = 18.u, vertical = 8.u))
        }
    }
}
