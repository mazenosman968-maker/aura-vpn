package com.auravpn.app.servers

import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

/** Why the server list could not be downloaded, in words the user can act on. */
enum class LoadProblem(val ar: String) {
    Blocked("موقع السيرفرات محجوب على شبكتك"),
    Timeout("الشبكة بطيئة أو بتقطع الاتصال بالموقع"),
    NotTheList("الشبكة رجّعت صفحة تانية بدل القائمة (غالباً صفحة حجب)"),
    Secure("الشبكة بتعترض الاتصال الآمن"),
    Other("خطأ غير معروف");

    companion object {
        fun of(e: Throwable): LoadProblem = when (e) {
            is NotTheListException -> NotTheList
            is UnknownHostException, is ConnectException, is NoRouteToHostException -> Blocked
            is InterruptedIOException -> Timeout          // SocketTimeoutException and OkHttp's call timeout
            is SSLException -> Secure
            else -> Other
        }
    }
}

/** The address answered, but not with the VPN Gate CSV (a block page, a captive portal, an error page). */
class NotTheListException(val url: String, val code: Int) : IOException("Not the server list from $url (HTTP $code)")

class ServerLoadException(val problem: LoadProblem, cause: Throwable? = null) : IOException("No servers available: $problem", cause)
