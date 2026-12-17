package reza.bz.v2rayturbo.domain.model

data class ServerProfile(
    val id: String,
    val name: String,
    val protocol: String,
    val serverAddress: String,
    val port: Int,
    val rawLink: String,

// Authentication
    val uuid: String? = null,
    val username: String? = null,
    val password: String? = null,

// Encryption
    val encryption: String? = null,
    val method: String? = null,

// Transport
    val network: String? = null,
    val host: String? = null,
    val path: String? = null,
    val serviceName: String? = null,
    val headerType: String? = null,
    val grpcMode: String? = null,

// Security
    val security: String? = null,
    val sni: String? = null,
    val fingerprint: String? = null,
    val alpn: String? = null,
    val allowInsecure: Boolean = false,
    val spiderX: String? = null,

// VLESS / Reality
    val flow: String? = null,
    val publicKey: String? = null,
    val shortId: String? = null,

    val pingMs : Long? = null,
    val lastPingAt : Long? = null,

    val subscriptionId : String? = null
)