package com.auravpn.app.ui.components

import java.util.Locale

fun flagEmoji(code: String): String {
    val c = code.uppercase(Locale.ROOT).let { if (it == "UK") "GB" else it }
    if (c.length != 2 || !c.all { it in 'A'..'Z' }) return "🌐"
    return c.map { String(Character.toChars(0x1F1E6 + (it - 'A'))) }.joinToString("")
}

@Suppress("DEPRECATION")
fun countryNameAr(code: String, fallback: String): String {
    val name = Locale("", code.uppercase(Locale.ROOT)).getDisplayCountry(Locale("ar"))
    return if (name.isNullOrBlank() || name.equals(code, ignoreCase = true)) fallback else name
}

fun formatRate(bytesPerSec: Long): String = when {
    bytesPerSec >= 1_000_000 -> String.format(Locale.US, "%.1f MB/s", bytesPerSec / 1_000_000.0)
    else -> String.format(Locale.US, "%d KB/s", bytesPerSec / 1_000)
}

fun formatElapsed(seconds: Long): String =
    String.format(Locale.US, "%02d:%02d:%02d", seconds / 3600, (seconds % 3600) / 60, seconds % 60)

/** Data amount as in the design: "50 mb". */
fun formatMb(bytes: Long): String {
    val mb = bytes / 1_000_000.0
    return if (mb < 10 && mb > 0) String.format(Locale.US, "%.1f mb", mb) else String.format(Locale.US, "%d mb", mb.toLong())
}
