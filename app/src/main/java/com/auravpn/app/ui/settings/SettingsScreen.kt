package com.auravpn.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import com.auravpn.app.ui.components.AuraIcons
import com.auravpn.app.ui.components.ScreenHeader
import com.auravpn.app.ui.theme.Aura
import com.auravpn.app.ui.theme.u
import com.auravpn.app.ui.theme.us

data class SettingsActions(
    val privacyPolicy: () -> Unit,
    val adPrivacy: (() -> Unit)?,
    val rate: () -> Unit,
    val share: () -> Unit,
    val licenses: () -> Unit,
)

/** Same parts as the Servers screen in the design: header, section labels, grouped rows. */
@Composable
fun SettingsScreen(version: String, actions: SettingsActions, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(start = 18.u, end = 18.u, top = 18.u)) {
        ScreenHeader("الإعدادات", onBack)
        Section("الخصوصية")
        Group(buildList {
            add(Triple("🔒", "سياسة الخصوصية", actions.privacyPolicy))
            actions.adPrivacy?.let { add(Triple("🛡️", "خيارات خصوصية الإعلانات", it)) }
        })
        Section("التطبيق")
        Group(listOf(
            Triple("⭐", "قيّم التطبيق", actions.rate),
            Triple("📤", "شارك التطبيق", actions.share),
            Triple("📄", "المصدر المفتوح والتراخيص", actions.licenses),
        ))
        Spacer(Modifier.weight(1f))
        Text("Aura VPN · الإصدار $version", color = Aura.Muted, fontSize = 11.us,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 6.u))
    }
}

@Composable
private fun Section(title: String) {
    Text(title, color = Aura.Muted, fontSize = 11.us, modifier = Modifier.padding(top = 16.u))
}

@Composable
private fun Group(items: List<Triple<String, String, () -> Unit>>) {
    Column(Modifier.padding(top = 6.u).fillMaxWidth().clip(RoundedCornerShape(16.u)).background(Aura.Card)) {
        items.forEachIndexed { i, (emoji, title, onClick) ->
            if (i > 0) HorizontalDivider(color = Aura.Divider, thickness = 1.u)
            Row(
                Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 12.u, vertical = 13.u),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(emoji, fontSize = 15.us)
                Spacer(Modifier.width(10.u))
                Text(title, color = Aura.Text, fontSize = 13.us, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Icon(AuraIcons.Forward, null, tint = Aura.Muted, modifier = Modifier.size(14.u))
            }
        }
    }
}
