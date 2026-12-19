package com.auravpn.app.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import com.auravpn.app.ui.theme.Aura
import com.auravpn.app.ui.theme.u
import com.auravpn.app.ui.theme.us

enum class Tab(val label: String, val icon: ImageVector) {
    Home("الرئيسية", AuraIcons.Home),
    Servers("السيرفرات", AuraIcons.Globe),
    Settings("الإعدادات", AuraIcons.Settings),
}

/** Bottom bar: a centered pill holding the tabs; the selected one is a purple capsule with its label. */
@Composable
fun CapsuleNav(selected: Tab, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(bottom = 14.u, top = 10.u), contentAlignment = Alignment.Center) {
        Row(
            Modifier.height(60.u).clip(RoundedCornerShape(30.u)).background(Aura.Card)
                .border(1.u, Aura.Border, RoundedCornerShape(30.u)).padding(horizontal = 8.u),
            horizontalArrangement = Arrangement.spacedBy(6.u),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Tab.entries.forEach { tab ->
                val on = tab == selected
                Row(
                    Modifier
                        .then(if (on) Modifier.shadow(10.u, RoundedCornerShape(22.u), ambientColor = Aura.Purple1, spotColor = Aura.Purple1) else Modifier)
                        .clip(RoundedCornerShape(22.u))
                        .then(if (on) Modifier.background(Aura.NavCapsule) else Modifier)
                        .clickable(remember { MutableInteractionSource() }, indication = null) { onSelect(tab) }
                        .height(44.u).defaultMinSize(minWidth = 56.u)
                        .padding(horizontal = if (on) 18.u else 14.u)
                        .animateContentSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(tab.icon, tab.label, tint = if (on) Aura.Text else Aura.Muted, modifier = Modifier.size(22.u))
                    if (on) {
                        Spacer(Modifier.width(8.u))
                        Text(tab.label, color = Aura.Text, fontSize = 13.us, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

/** Header row used by inner screens: back button at the start, centered title. */
@Composable
fun ScreenHeader(title: String, onBack: () -> Unit, end: @Composable () -> Unit = { Spacer(Modifier.size(38.u)) }) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconSquare(AuraIcons.Back, "رجوع", onBack)
        Text(title, color = Aura.Text, fontSize = 19.us, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        end()
    }
}

@Composable
fun IconSquare(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        Modifier.size(38.u).clip(RoundedCornerShape(12.u)).background(Aura.Ico).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, description, tint = Aura.Text, modifier = Modifier.size(18.u)) }
}
