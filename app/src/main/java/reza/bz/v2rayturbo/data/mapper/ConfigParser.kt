



package reza.bz.v2rayturbo.data.mapper

import android.util.Base64
import org.json.JSONObject
import reza.bz.v2rayturbo.domain.model.ServerProfile
import java.net.URI
import java.net.URLDecoder
import java.util.UUID

object ConfigParser {

    fun parse(rawLink: String): ServerProfile? {
        val link = rawLink.trim()

        if (link.isBlank() || "://" !in link) return null

        return try {
            when (link.substringBefore("://").lowercase()) {
                "vmess" -> parseVmess(link)
                "vless" -> parseVless(link)
                "trojan" -> parseTrojan(link)
                "ss" -> parseShadowsocks(link)
                "socks5" -> parseSocks(link, "socks5")
                "socks" -> parseSocks(link, "socks")
                "http" -> parseHttp(link, "http")
                "https" -> parseHttp(link, "https")
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

// ---------------- VMESS ----------------

    private fun parseVmess(link: String): ServerProfile? {
        val encoded = link.substringAfter("://")
            .substringBefore("#")

        val decoded = decodeBase64(encoded) ?: return null
        val json = JSONObject(decoded)

        val host = json.optString("add")
        val port = json.optString("port").toIntOrNull()
            ?: return null

        val uuid = json.optString("id")
            .takeIf { it.isNotBlank() }

        if (!validServer(host, port) || uuid == null) return null

        val network = json.optString("net")
            .ifBlank { "tcp" }

        val tls = json.optString("tls")
            .ifBlank { "none" }

        return ServerProfile(
            id = UUID.randomUUID().toString(),
            name = json.optString("ps").ifBlank { "VMess Server" },
            protocol = "VMess",
            serverAddress = host,
            port = port,
            rawLink = link,

            uuid = uuid,
            encryption = json.optString("scy")
                .ifBlank { "auto" },

            network = network,
            host = json.optString("host").ifBlank { null },
            path = json.optString("path").ifBlank { null },
            serviceName = json.optString("serviceName")
                .ifBlank { null },
            headerType = json.optString("type").ifBlank { null },
            grpcMode = json.optString("mode").ifBlank { null },

            security = tls,
            sni = json.optString("sni").ifBlank { null },
            fingerprint = json.optString("fp").ifBlank { null },
            alpn = json.optString("alpn").ifBlank { null },
            allowInsecure = json.optString("allowInsecure") == "1",
            spiderX = json.optString("spiderX").ifBlank { json.optString("spx").ifBlank { null } }
        )
    }

// ---------------- VLESS ----------------

    private fun parseVless(link: String): ServerProfile? {
        val uri = URI(link)

        val host = uri.host ?: return null
        val port = uri.port

        if (!validServer(host, port)) return null

        val query = parseQuery(uri.rawQuery)

        val uuid = uri.rawUserInfo
            ?.let { decodeComponent(it) }
            ?.takeIf { it.isNotBlank() }
            ?: return null

        return ServerProfile(
            id = UUID.randomUUID().toString(),
            name = getName(uri, "VLESS Server"),
            protocol = "VLESS",
            serverAddress = host,
            port = port,
            rawLink = link,

            uuid = uuid,
            encryption = query["encryption"],
            network = query["type"] ?: "tcp",
            host = query["host"],
            path = query["path"],
            serviceName = query["serviceName"],
            headerType = query["headerType"],
            grpcMode = query["mode"] ?: query["grpcMode"],

            security = query["security"] ?: "none",
            sni = query["sni"],
            fingerprint = query["fp"],
            alpn = query["alpn"],
            allowInsecure = query["allowInsecure"].toBoolean(),
            spiderX = query["spiderX"] ?: query["spx"],

            flow = query["flow"],
            publicKey = query["pbk"],
            shortId = query["sid"]
        )
    }

// ---------------- TROJAN ----------------

    private fun parseTrojan(link: String): ServerProfile? {
        val uri = URI(link)

        val host = uri.host ?: return null
        val port = uri.port

        if (!validServer(host, port)) return null

        val query = parseQuery(uri.rawQuery)

        val password = uri.rawUserInfo
            ?.let { decodeComponent(it) }
            ?.takeIf { it.isNotBlank() }
            ?: return null

        return ServerProfile(
            id = UUID.randomUUID().toString(),
            name = getName(uri, "Trojan Server"),
            protocol = "Trojan",
            serverAddress = host,
            port = port,
            rawLink = link,

            password = password,
            network = query["type"] ?: "tcp",
            host = query["host"],
            path = query["path"],
            serviceName = query["serviceName"],
            headerType = query["headerType"],
            grpcMode = query["mode"] ?: query["grpcMode"],

            security = query["security"] ?: "tls",
            sni = query["sni"],
            fingerprint = query["fp"],
            alpn = query["alpn"],
            allowInsecure = query["allowInsecure"].toBoolean(),
            spiderX = query["spiderX"] ?: query["spx"]
        )
    }

// ---------------- SHADOWSOCKS ----------------

    private fun parseShadowsocks(link: String): ServerProfile? {
        val uri = URI(link)

        val fragmentName = getName(uri, "Shadowsocks Server")

        val rawUserInfo = uri.rawUserInfo
        val host = uri.host
        val port = uri.port

// SIP002 format:
// ss://BASE64(method:password)@host:port

        if (host != null && port in 1..65535) {
            val userInfo = rawUserInfo ?: return null

            val credentials = decodeBase64(userInfo)
                ?: decodeComponent(userInfo)

            val separator = credentials.indexOf(':')
            if (separator <= 0) return null

            val method = credentials.substring(0, separator)
            val password = credentials.substring(separator + 1)

            if (method.isBlank() || password.isBlank()) return null

            val query = parseQuery(uri.rawQuery)

            return ServerProfile(
                id = UUID.randomUUID().toString(),
                name = fragmentName,
                protocol = "Shadowsocks",
                serverAddress = host,
                port = port,
                rawLink = link,

                password = password,
                method = method,
                network = "tcp,udp",
                security = "none",
                host = query["host"]
            )
        }

// Legacy format:
// ss://BASE64(method:password@host:port)#name

        val payload = link.substringAfter("://")
            .substringBefore("#")
            .substringBefore("?")

        val decoded = decodeBase64(payload) ?: return null

        val atIndex = decoded.lastIndexOf('@')
        if (atIndex <= 0) return null

        val credentials = decoded.substring(0, atIndex)
        val server = decoded.substring(atIndex + 1)

        val separator = credentials.indexOf(':')
        if (separator <= 0) return null

        val method = credentials.substring(0, separator)
        val password = credentials.substring(separator + 1)

        val serverUri = URI("ss://$server")
        val serverHost = serverUri.host ?: return null
        val serverPort = serverUri.port

        if (!validServer(serverHost, serverPort)) return null

        return ServerProfile(
            id = UUID.randomUUID().toString(),
            name = fragmentName,
            protocol = "Shadowsocks",
            serverAddress = serverHost,
            port = serverPort,
            rawLink = link,

            password = password,
            method = method,
            network = "tcp,udp",
            security = "none"
        )
    }

// ---------------- SOCKS ----------------

    private fun parseSocks(link: String, protocol: String): ServerProfile? {
        val uri = URI(link)

        val host = uri.host ?: return null
        val port = uri.port

        if (!validServer(host, port)) return null

        val credentials = uri.rawUserInfo
            ?.let { decodeComponent(it) }

        val username = credentials
            ?.substringBefore(":", "")
            ?.takeIf { it.isNotBlank() }

        val password = credentials
            ?.substringAfter(":", "")
            ?.takeIf { it.isNotBlank() }

        return ServerProfile(
            id = UUID.randomUUID().toString(),
            name = getName(uri, "$protocol Server"),
            protocol = protocol,
            serverAddress = host,
            port = port,
            rawLink = link,

            username = username,
            password = password,
            network = "tcp",
            security = "none"
        )
    }

// ---------------- HTTP ----------------

    private fun parseHttp(link: String, protocol: String): ServerProfile? {
        val uri = URI(link)

        val host = uri.host ?: return null
        val port = if (uri.port == -1) {
            if (uri.scheme.equals("https", true)) 443 else 80
        } else {
            uri.port
        }

        if (!validServer(host, port)) return null

        val credentials = uri.rawUserInfo
            ?.let { decodeComponent(it) }

        val username = credentials
            ?.substringBefore(":", "")
            ?.takeIf { it.isNotBlank() }

        val password = credentials
            ?.substringAfter(":", "")
            ?.takeIf { it.isNotBlank() }

        val secure = uri.scheme.equals("https", true)

        return ServerProfile(
            id = UUID.randomUUID().toString(),
            name = getName(uri, "$protocol Server"),
            protocol = protocol,
            serverAddress = host,
            port = port,
            rawLink = link,

            username = username,
            password = password,
            network = "tcp",
            security = if (secure) "tls" else "none",
            sni = uri.host.takeIf { secure }
        )
    }

// ---------------- HELPERS ----------------

    private fun validServer(host: String, port: Int): Boolean {
        return host.isNotBlank() && port in 1..65535
    }

    private fun getName(uri: URI, fallback: String): String {
        return uri.rawFragment
            ?.let { decodeComponent(it) }
            ?.takeIf { it.isNotBlank() }
            ?: fallback
    }

    private fun parseQuery(rawQuery: String?): Map<String, String> {
        if (rawQuery.isNullOrBlank()) return emptyMap()

        return rawQuery.split("&").mapNotNull { item ->
            val key = item.substringBefore("=")
            val value = item.substringAfter("=", "")

            if (key.isBlank()) null
            else decodeComponent(key) to decodeComponent(value)
        }.toMap()
    }

    private fun decodeComponent(value: String): String {
        return URLDecoder.decode(
            value.replace("+", "%2B"),
            "UTF-8"
        )
    }

    private fun decodeBase64(value: String): String? {
        return try {
            val clean = value
                .substringBefore("#")
                .replace('-', '+')
                .replace('_', '/')

            val padded = clean + "=".repeat(
                (4 - clean.length % 4) % 4
            )

            val decoded = Base64.decode(
                padded,
                Base64.DEFAULT
            )

            String(decoded, Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }
}
