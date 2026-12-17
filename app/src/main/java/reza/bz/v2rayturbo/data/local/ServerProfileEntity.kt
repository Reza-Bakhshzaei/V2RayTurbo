package reza.bz.v2rayturbo.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Index

@Entity(tableName = "server_profiles")
data class ServerProfileEntity(
    @PrimaryKey
    val id: String,

    val name: String,
    val protocol: String,
    val serverAddress: String,
    val port: Int,
    val rawLink: String,
    val fingerprint: String? = null,

    val isSelected: Boolean = false,

    val uuid: String? = null,
    val username: String? = null,
    val password: String? = null,

    val encryption: String? = null,
    val method: String? = null,

    val network: String? = null,
    val host: String? = null,
    val path: String? = null,
    val serviceName: String? = null,
    val headerType: String? = null,
    val grpcMode: String? = null,

    val security: String? = null,
    val sni: String? = null,
    val profileHash: String = "",
    val alpn: String? = null,
    val allowInsecure: Boolean = false,
    val spiderX: String? = null,

    val flow: String? = null,
    val publicKey: String? = null,
    val shortId: String? = null,

    val pingMs : Long? = null,
    val lastPingAt : Long? = null,

    val subscriptionId : String? = null

)
