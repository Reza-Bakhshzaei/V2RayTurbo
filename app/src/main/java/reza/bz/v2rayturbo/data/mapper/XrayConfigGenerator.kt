package reza.bz.v2rayturbo.data.mapper

import org.json.JSONArray
import org.json.JSONObject
import reza.bz.v2rayturbo.domain.model.ServerProfile

object XrayConfigGenerator {

    /**
     * Generates a complete Xray configuration for one server profile.
     */
    fun generate(profile: ServerProfile): JSONObject {
        validateProfile(profile)

        val outbound = JSONObject()
            .put("tag", "proxy")
            .put("protocol", getXrayProtocol(profile.protocol))
            .put("settings", buildSettings(profile))

        if (profile.protocol.equals("Shadowsocks", true)) {
// Shadowsocks uses its own transport configuration.
        } else {
            outbound.put("streamSettings", buildStreamSettings(profile))
        }

        return JSONObject()
            .put("log", JSONObject().put("loglevel", "warning"))
            .put("dns", JSONObject().put(
                "servers",
                JSONArray().put("1.1.1.1").put("8.8.8.8")
            ))
            .put("inbounds", JSONArray())
            .put("outbounds", JSONArray()
                .put(outbound)
                .put(
                    JSONObject()
                        .put("tag", "direct")
                        .put("protocol", "freedom")
                        .put("settings", JSONObject())
                )
                .put(
                    JSONObject()
                        .put("tag", "block")
                        .put("protocol", "blackhole")
                        .put("settings", JSONObject())
                )
            )
            .put(
                "routing",
                JSONObject()
                    .put("domainStrategy", "AsIs")
                    .put(
                        "rules",
                        JSONArray().put(
                            JSONObject()
                                .put("type", "field")
                                .put("outboundTag", "proxy")
                                .put("network", "tcp,udp")
                        )
                    )
            )
    }

    /**
     * Returns formatted JSON text.
     */
    fun generateJson(
        profile: ServerProfile,
        indentSpaces: Int = 2
    ): String {
        require(indentSpaces >= 0) {
            "Indent spaces cannot be negative"
        }

        return generate(profile).toString(indentSpaces)
    }

// --------------------------------------------------
// PROTOCOL
// --------------------------------------------------

    private fun getXrayProtocol(protocol: String): String {
        return when (protocol.lowercase()) {
            "vmess" -> "vmess"
            "vless" -> "vless"
            "trojan" -> "trojan"
            "shadowsocks" -> "shadowsocks"
            "socks", "socks5" -> "socks"
            "http", "https" -> "http"
            else -> throw IllegalArgumentException(
                "Unsupported protocol: $`protocol"
            )
        }
    }

// --------------------------------------------------
// SETTINGS
// --------------------------------------------------

    private fun buildSettings(profile: ServerProfile): JSONObject {
        return when (profile.protocol.lowercase()) {

            "vmess" -> buildVmessSettings(profile)

            "vless" -> buildVlessSettings(profile)

            "trojan" -> buildTrojanSettings(profile)

            "shadowsocks" -> buildShadowsocksSettings(profile)

            "socks", "socks5" -> buildSocksSettings(profile)

            "http", "https" -> buildHttpSettings(profile)

            else -> throw IllegalArgumentException(
                "Unsupported protocol: `${profile.protocol}"
            )
        }
    }

    private fun buildVmessSettings(
        profile: ServerProfile
    ): JSONObject {
        val uuid = profile.uuid
            ?: error("VMess UUID is missing")

        return JSONObject()
            .put("address", profile.serverAddress)
            .put("port", profile.port)
            .put("id", uuid)
            .put("security", profile.encryption ?: "auto")
    }

    private fun buildVlessSettings(
        profile: ServerProfile
    ): JSONObject {
        val uuid = profile.uuid
            ?: error("VLESS UUID is missing")

        val settings = JSONObject()
            .put("address", profile.serverAddress)
            .put("port", profile.port)
            .put("id", uuid)
            .put("encryption", profile.encryption ?: "none")

        profile.flow
            ?.takeIf { it.isNotBlank() }
            ?.let { settings.put("flow", it) }

        return settings
    }

    private fun buildTrojanSettings(
        profile: ServerProfile
    ): JSONObject {
        val password = profile.password
            ?: error("Trojan password is missing")

        return JSONObject()
            .put("address", profile.serverAddress)
            .put("port", profile.port)
            .put("password", password)
    }

    private fun buildShadowsocksSettings(
        profile: ServerProfile
    ): JSONObject {
        val password = profile.password
            ?: error("Shadowsocks password is missing")

        val method = profile.method
            ?: error("Shadowsocks method is missing")

        return JSONObject()
            .put("address", profile.serverAddress)
            .put("port", profile.port)
            .put("method", method)
            .put("password", password)
    }

    private fun buildSocksSettings(
        profile: ServerProfile
    ): JSONObject {
        val settings = JSONObject()
            .put("address", profile.serverAddress)
            .put("port", profile.port)

        if (!profile.username.isNullOrBlank()) {
            settings.put("user", profile.username)
            settings.put("pass", profile.password ?: "")
        }

        return settings
    }

    private fun buildHttpSettings(
        profile: ServerProfile
    ): JSONObject {
        val settings = JSONObject()
            .put("address", profile.serverAddress)
            .put("port", profile.port)

        if (!profile.username.isNullOrBlank()) {
            settings.put("user", profile.username)
            settings.put("pass", profile.password ?: "")
        }

        return settings
    }

// --------------------------------------------------
// STREAM SETTINGS
// --------------------------------------------------

    private fun buildStreamSettings(
        profile: ServerProfile
    ): JSONObject {
        val network = normalizeNetwork(profile.network)
        val security = normalizeSecurity(profile.security)

        if (security == "reality" &&
            network !in setOf("raw", "grpc", "xhttp")
        ) {
            error("Reality supports only RAW, gRPC and XHTTP")
        }

        val stream = JSONObject()
            .put("network", network)
            .put("security", security)

        when (network) {
            "raw" -> addTcpSettings(stream, profile)
            "websocket" -> addWebSocketSettings(stream, profile)
            "grpc" -> addGrpcSettings(stream, profile)
            "httpupgrade" -> addHttpUpgradeSettings(stream, profile)
            "xhttp" -> addXhttpSettings(stream, profile)
            "http", "https" -> throw IllegalArgumentException(
                "Unsupported Transport Network: $network"
            )
        }

        when (security) {
            "tls" -> stream.put(
                "tlsSettings",
                buildTlsSettings(profile)
            )

            "reality" -> stream.put(
                "realitySettings",
                buildRealitySettings(profile)
            )
        }

        return stream
    }

    private fun addHttpUpgradeSettings(
        stream: JSONObject,
        profile: ServerProfile
    ) {
        val settings = JSONObject()

        profile.host
            ?.takeIf { it.isNotBlank() }
            ?.let { settings.put("host", it) }

        profile.path
            ?.takeIf { it.isNotBlank() }
            ?.let { settings.put("path", it) }

        stream.put("httpupgradeSettings", settings)
    }

    private fun normalizeNetwork(network: String?): String {
        return when (network?.lowercase()) {
            null, "", "tcp", "raw" -> "raw"
            "ws", "websocket" -> "websocket"
            "grpc" -> "grpc"
            "http" -> "http"
            "https" -> "https"
            "httpupgrade" -> "httpupgrade"
            "xhttp", "splithttp" -> "xhttp"
            else -> throw IllegalArgumentException(
                "Unsupported transport network: $network"
            )
        }
    }

    private fun normalizeSecurity(security: String?): String {
        return when (security?.lowercase()) {
            null, "", "none", "false" -> "none"
            "tls" -> "tls"
            "reality" -> "reality"
            else -> throw IllegalArgumentException(
                "Unsupported security type: `$security"
            )
        }
    }

    //------------------------------------------------------------
    // xhttp
    //------------------------------------------------------------

    private fun addXhttpSettings(
        stream: JSONObject,
        profile: ServerProfile
    ) {
        val settings = JSONObject().put("mode", "auto")

        profile.path
            ?.takeIf { it.isNotBlank() }
            ?.let { settings.put("path", it) }

        profile.host
            ?.takeIf { it.isNotBlank() }
            ?.let { settings.put("host", it) }

        stream.put("xhttpSettings", settings)
    }
// --------------------------------------------------
// TCP
// --------------------------------------------------

    private fun addTcpSettings(
        stream: JSONObject,
        profile: ServerProfile
    ) {
        val headerType = profile.headerType
            ?.takeIf { it.isNotBlank() }
            ?: "none"

        stream.put(
            "rawSettings",
            JSONObject().put(
                "header",
                JSONObject().put("type", headerType)
            )
        )
    }

// --------------------------------------------------
// WEBSOCKET
// --------------------------------------------------

    private fun addWebSocketSettings(
        stream: JSONObject,
        profile: ServerProfile
    ) {
        val wsSettings = JSONObject()
            .put("path", profile.path ?: "/")

        profile.host
            ?.takeIf { it.isNotBlank() }
            ?.let { wsSettings.put("host", it) }

        stream.put("wsSettings", wsSettings)
    }

// --------------------------------------------------
// GRPC
// --------------------------------------------------

    private fun addGrpcSettings(
        stream: JSONObject,
        profile: ServerProfile
    ) {
        val mode = profile.grpcMode
            ?.equals("multi", ignoreCase = true)
            ?: false

        val grpcSettings = JSONObject()
            .put("serviceName", profile.serviceName ?: "")
            .put("multiMode", mode)

        stream.put("grpcSettings", grpcSettings)
    }

// --------------------------------------------------
// TLS
// --------------------------------------------------

    private fun buildTlsSettings(
        profile: ServerProfile
    ): JSONObject {
        val tls = JSONObject()
            .put("allowInsecure", profile.allowInsecure)

        profile.sni
            ?.takeIf { it.isNotBlank() }
            ?.let { tls.put("serverName", it) }

        profile.fingerprint
            ?.takeIf { it.isNotBlank() }
            ?.let { tls.put("fingerprint", it) }

        profile.alpn
            ?.takeIf { it.isNotBlank() }
            ?.let { value ->
                tls.put(
                    "alpn",
                    JSONArray().apply {
                        value.split(",")
                            .map(String::trim)
                            .filter(String::isNotBlank)
                            .forEach { put(it) }
                    }
                )
            }

        return tls
    }

// --------------------------------------------------
// REALITY
// --------------------------------------------------

    private fun buildRealitySettings(
        profile: ServerProfile
    ): JSONObject {
        val publicKey = profile.publicKey
            ?.takeIf { it.isNotBlank() }
            ?: error("Reality public key is missing")

        val reality = JSONObject()
            .put("password", publicKey)
            .put("fingerprint", profile.fingerprint ?: "chrome")

        profile.sni
            ?.takeIf { it.isNotBlank() }
            ?.let { reality.put("serverName", it) }

        profile.shortId
            ?.takeIf { it.isNotBlank() }
            ?.let { reality.put("shortId", it) }

        profile.spiderX
            ?.takeIf { it.isNotBlank() }
            ?.let { reality.put("spiderX", it) }

        return reality
    }

// --------------------------------------------------
// VALIDATION
// --------------------------------------------------

    private fun validateProfile(profile: ServerProfile) {
        require(profile.serverAddress.isNotBlank()) {
            "Server address is missing"
        }

        require(profile.port in 1..65535) {
            "Invalid server port: ${profile.port}"
        }

        getXrayProtocol(profile.protocol)

        if (profile.security.equals("reality", true)) {
            require(profile.protocol.equals("vless", true)) {
                "Reality is currently supported only for VLESS"
            }
        }


        val network = normalizeNetwork(profile.network)
        val security = normalizeSecurity(profile.security)

        if (security == "reality" &&
            network !in setOf("raw", "grpc", "xhttp")
        ) {
            error("Reality is not supported with $network")
        }

        if (security == "reality" &&
            !profile.protocol.equals("vless", true)
        ) {
            error("Reality requires VLESS")
        }

        if (profile.protocol.equals("vless", true) &&
            profile.flow == "xtls-rprx-vision" &&
            network != "raw"
        ) {
            error("Vision flow requires RAW transport")
        }
    }
}