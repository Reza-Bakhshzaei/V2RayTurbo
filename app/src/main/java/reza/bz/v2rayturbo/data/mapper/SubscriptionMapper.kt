package reza.bz.v2rayturbo.data.mapper

import reza.bz.v2rayturbo.data.local.SubscriptionEntity
import reza.bz.v2rayturbo.domain.model.Subscription

fun SubscriptionEntity.toDomain(): Subscription {
    return Subscription(
        id = id,
        name = name,
        url = url,
        lastUpdatedAt = lastUpdatedAt,
        profileHashes = profileHashes.split("\n").filter { it.isNotBlank() }.toSet()
    )
}

fun Subscription.toEntity(): SubscriptionEntity {
    return SubscriptionEntity(
        id = id,
        name = name,
        url = url,
        lastUpdatedAt = lastUpdatedAt,
        profileHashes = profileHashes.joinToString("\n")
    )
}