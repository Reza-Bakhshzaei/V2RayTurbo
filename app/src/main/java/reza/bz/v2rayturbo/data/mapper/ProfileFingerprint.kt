package reza.bz.v2rayturbo.data.mapper

import reza.bz.v2rayturbo.domain.model.ServerProfile
import java.security.MessageDigest

object ProfileFingerprint {

    fun create(profile: ServerProfile): String {

        val values = listOf(
            profile.protocol.trim().lowercase(),
            profile.serverAddress.trim().lowercase(),
            profile.port.toString(),
            profile.uuid,
            profile.username,
            profile.password,
            profile.encryption,
            profile.method,
            profile.network?.trim()?.lowercase(),
            profile.host?.trim()?.lowercase(),
            profile.path,
            profile.serviceName,
            profile.security?.trim()?.lowercase(),
            profile.sni?.trim()?.lowercase(),
            profile.fingerprint?.trim()?.lowercase(),
            profile.alpn,
            profile.allowInsecure.toString(),
            profile.flow,
            profile.publicKey,
            profile.shortId
        )

        // طول هر مقدار هم ثبت می‌شود تا ترکیب مقادیر مبهم نشود.
        val canonical = values.joinToString("") { value ->
            val normalized = value?.trim().orEmpty()
            "${normalized.length}:$normalized"
        }

        val digest = MessageDigest.getInstance("SHA-256")
            .digest(canonical.toByteArray(Charsets.UTF_8))

        return digest.joinToString("") { byte ->
            "%02x".format(byte)
        }
    }
}