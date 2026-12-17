package reza.bz.v2rayturbo.domain.repository

import kotlinx.coroutines.flow.Flow
import reza.bz.v2rayturbo.domain.model.Subscription

interface SubscriptionRepository {

    fun getSubscriptions(): Flow<List<Subscription>>

    suspend fun addSubscription(
        subscription: Subscription
    ): Boolean

    suspend fun getSubscription(id: String): Subscription?

    suspend fun updateLastUpdated(
        id: String,
        timestamp: Long
    )

    suspend fun deleteSubscription(id: String)
    suspend fun updateProfileHashes(id: String, hashes: Set<String>)
}