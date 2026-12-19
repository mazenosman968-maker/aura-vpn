package com.auravpn.app.servers

object Fixtures {
    const val CSV = "*vpn_servers\r\n" +
        "#HostName,IP,Score,Ping,Speed,CountryLong,CountryShort,NumVpnSessions,Uptime,TotalUsers,TotalTraffic,LogType,Operator,Message,OpenVPN_ConfigData_Base64\r\n" +
        "public-vpn-1,219.100.37.13,900000,12,90000000,Japan,JP,40,100,5000,1000,2weeks,Op,,Y2xpZW50CmRldiB0dW4KcHJvdG8gdGNwCnJlbW90ZSAyMTkuMTAwLjM3LjEzIDQ0Mwo=\r\n" +
        "vpn-kr,121.1.1.1,500000,30,50000000,Korea Republic of,KR,10,100,500,1000,2weeks,Op,,Y2xpZW50CmRldiB0dW4KcHJvdG8gdWRwCnJlbW90ZSAxMjEuMS4xLjEgMTE5NAo=\r\n" +
        "broken,1.1.1.1,notanumber,5,1,Nowhere,XX,1,1,1,1,2weeks,Op,,Y2xpZW50CmRldiB0dW4KcHJvdG8gdGNwCnJlbW90ZSA2MS4xLjEuMSA5OTUK\r\n" +
        "vpn-jp2,61.1.1.1,900000,8,80000000,Japan,JP,20,100,800,1000,2weeks,Op,,Y2xpZW50CmRldiB0dW4KcHJvdG8gdGNwCnJlbW90ZSA2MS4xLjEuMSA5OTUK\r\n" +
        "*\r\n"

    fun server(host: String, country: String, score: Long, ping: Int, code: String = country.take(2).uppercase()) = VpnGateServer(
        hostName = host, ip = "1.2.3.4", score = score, pingMs = ping, speedBps = 1_000_000,
        countryLong = country, countryCode = code, sessions = 1,
        ovpnConfig = "client",
    )
}
