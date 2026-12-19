package com.auravpn.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Round flag: the emoji flag scaled up so it fills a circle, like the drawn flags in the design. */
@Composable
fun FlagCircle(
    code: String, size: Dp, modifier: Modifier = Modifier,
    border: Dp = 1.5.dp, borderColor: Color = Color.White.copy(alpha = 0.25f),
) {
    val fontSize = with(LocalDensity.current) { (size * 1.2f).toSp() }
    Box(modifier.size(size).clip(CircleShape).background(Color(0xFF2A303B)), contentAlignment = Alignment.Center) {
        Box(Modifier.requiredSize(size * 1.8f), contentAlignment = Alignment.Center) {
            Text(
                flagEmoji(code), fontSize = fontSize, maxLines = 1, softWrap = false,
                style = TextStyle(lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both)),
            )
        }
        Box(Modifier.size(size).border(border, borderColor, CircleShape))
    }
}
