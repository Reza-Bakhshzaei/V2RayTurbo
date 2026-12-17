package reza.bz.v2rayturbo.domain.repository

import kotlinx.coroutines.flow.Flow
import reza.bz.v2rayturbo.domain.model.ServerProfile

interface ProfileRepository {

    fun getProfiles(): Flow<List<ServerProfile>>

    fun getSelectedProfileId(): Flow<String?>

    suspend fun addProfile(profile: ServerProfile): Boolean

    suspend fun selectProfile(id: String)

    suspend fun deleteProfile(id: String)

    suspend fun deleteAllProfiles()

    suspend fun updatePing(id: String, pingMs: Long, timestamp: Long)
    suspend fun clearAllPings()
    suspend fun deleteProfiles(ids: List<String>)

    suspend fun syncSubscriptionProfiles(
        subscriptionId: String,
        profiles: List<ServerProfile>
    )

    suspend fun deleteSubscriptionProfiles(
        subscriptionId: String
    )

    suspend fun updateSubscriptionOwner(
        profileId: String,
        subscriptionId: String?
    )
}