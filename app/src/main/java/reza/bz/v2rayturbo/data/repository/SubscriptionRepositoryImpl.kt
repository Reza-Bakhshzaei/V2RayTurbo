package reza.bz.v2rayturbo.data.repository

import android.database.sqlite.SQLiteConstraintException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import reza.bz.v2rayturbo.data.local.SubscriptionDao
import reza.bz.v2rayturbo.data.mapper.toDomain
import reza.bz.v2rayturbo.data.mapper.toEntity
import reza.bz.v2rayturbo.domain.model.Subscription
import reza.bz.v2rayturbo.domain.repository.SubscriptionRepository

class SubscriptionRepositoryImpl(
    private val dao: SubscriptionDao
) : SubscriptionRepository {

    override fun getSubscriptions(): Flow<List<Subscription>> {
        return dao.getAll().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun addSubscription(
        subscription: Subscription
    ): Boolean {
        return try {
            dao.insert(subscription.toEntity())
            true
        } catch (_: SQLiteConstraintException) {
            false
        }
    }

    override suspend fun getSubscription(
        id: String
    ): Subscription? {
        return dao.getById(id)?.toDomain()
    }

    override suspend fun updateLastUpdated(
        id: String,
        timestamp: Long
    ) {
        dao.updateLastUpdated(id, timestamp)
    }

    override suspend fun deleteSubscription(id: String) {
        dao.delete(id)
    }

    override suspend fun updateProfileHashes(
        id: String,
        hashes: Set<String>
    ) {
        dao.updateProfileHashes(
            id = id,
            profileHashes = hashes.sorted().joinToString("\n")
        )
    }

}