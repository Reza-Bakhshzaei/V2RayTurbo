package reza.bz.v2rayturbo.data.mapper

import androidx.compose.ui.util.packInts
import reza.bz.v2rayturbo.data.local.ServerProfileEntity
import reza.bz.v2rayturbo.domain.model.ServerProfile

fun ServerProfileEntity.toDomain(): ServerProfile {
    return ServerProfile(
        id = id,
        name = name,
        protocol = protocol,
        serverAddress = serverAddress,
        port = port,
        rawLink = rawLink,

        uuid = uuid,
        username = username,
        password = password,

        encryption = encryption,
        method = method,

        network = network,
        host = host,
        path = path,
        serviceName = serviceName,
        headerType = headerType,
        grpcMode = grpcMode,

        security = security,
        sni = sni,
        fingerprint = fingerprint,
        alpn = alpn,
        allowInsecure = allowInsecure,
        spiderX =spiderX,

        flow = flow,
        publicKey = publicKey,
        shortId = shortId,

        pingMs = pingMs,
        lastPingAt = lastPingAt,

        subscriptionId = subscriptionId

    )
}

fun ServerProfile.toEntity(): ServerProfileEntity {
    return ServerProfileEntity(
        id = id,
        name = name,
        protocol = protocol,
        serverAddress = serverAddress,
        port = port,
        rawLink = rawLink,
        profileHash = ProfileFingerprint.create(this),

        uuid = uuid,
        username = username,
        password = password,

        encryption = encryption,
        method = method,

        network = network,
        host = host,
        path = path,
        serviceName = serviceName,
        headerType = headerType,
        grpcMode = grpcMode,

        security = security,
        sni = sni,
        fingerprint = fingerprint,
        alpn = alpn,
        allowInsecure = allowInsecure,
        spiderX = spiderX,

        flow = flow,
        publicKey = publicKey,
        shortId = shortId,

        pingMs = pingMs,
        lastPingAt = lastPingAt,

        subscriptionId = subscriptionId

    )
}
