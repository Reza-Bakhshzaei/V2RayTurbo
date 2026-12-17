package reza.bz.v2rayturbo.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import reza.bz.v2rayturbo.data.local.ProfileDao
import reza.bz.v2rayturbo.data.mapper.ProfileFingerprint
import reza.bz.v2rayturbo.data.mapper.toDomain
import reza.bz.v2rayturbo.data.mapper.toEntity
import reza.bz.v2rayturbo.domain.model.ServerProfile
import reza.bz.v2rayturbo.domain.repository.ProfileRepository

class ProfileRepositoryImpl(
    private val profileDao: ProfileDao
) : ProfileRepository {

    override fun getProfiles(): Flow<List<ServerProfile>> {
        return profileDao.getAllProfiles().map { profiles ->
            profiles.map { it.toDomain() }
        }
    }

    override fun getSelectedProfileId(): Flow<String?> {
        return profileDao.getSelectedProfileId()
    }

    override suspend fun addProfile(profile: ServerProfile): Boolean {
        val profileHash = ProfileFingerprint.create(profile)

        val existingProfiles = profileDao.getAllProfilesOne()

        val alreadyExists = existingProfiles.any {
            it.profileHash == profileHash
        }

        if (alreadyExists) {
            return false
        }

        val entity = profile.toEntity().copy(
            profileHash = profileHash
        )

        val result = profileDao.insertProfileIfNotExists(entity)

        return result != -1L
    }

    override suspend fun selectProfile(id: String) {
        profileDao.setSelectedProfile(id)
    }

    override suspend fun deleteProfile(id: String) {
        profileDao.deleteProfile(id)
    }

    override suspend fun deleteAllProfiles() {
        profileDao.deleteAllProfiles()
    }

    override suspend fun updatePing(id: String, pingMs: Long, timestamp: Long) {
        profileDao.updatePing(id, pingMs, timestamp)
    }

    override suspend fun clearAllPings() {
        profileDao.clearAllPings()
    }

    override suspend fun deleteProfiles(ids: List<String>) {
        if(ids.isNotEmpty()){
            profileDao.deleteProfiles(ids)
        }
    }

    override suspend fun syncSubscriptionProfiles(
        subscriptionId: String,
        profiles: List<ServerProfile>
    ) {
        val allExisting = profileDao.getAllProfilesOne()

        val existingOwnedProfiles = allExisting
            .map { it.toDomain() }
            .filter { it.subscriptionId == subscriptionId }

        val incomingHashes = profiles
            .map { ProfileFingerprint.create(it) }
            .toSet()

        // Remove only profiles belonging to this subscription
        val staleProfileIds = existingOwnedProfiles
            .filter {
                ProfileFingerprint.create(it) !in incomingHashes
            }
            .map { it.id }

        if (staleProfileIds.isNotEmpty()) {
            profileDao.deleteProfiles(staleProfileIds)
        }

        // Keep existing profiles unchanged to preserve their ping data
        val existingHashes = allExisting
            .map { it.toDomain() }
            .filter {
                it.subscriptionId != subscriptionId
            }
            .map { ProfileFingerprint.create(it) }
            .toMutableSet()

        existingOwnedProfiles
            .filter {
                ProfileFingerprint.create(it) in incomingHashes
            }
            .forEach {
                existingHashes.add(ProfileFingerprint.create(it))
            }

        // Insert only genuinely new profiles
        profiles.forEach { profile ->
            val hash = ProfileFingerprint.create(profile)

            if (hash !in existingHashes) {
                addProfile(
                    profile.copy(subscriptionId = subscriptionId)
                )
                existingHashes.add(hash)
            }
        }
    }

    override suspend fun updateSubscriptionOwner(
        profileId: String,
        subscriptionId: String?
    ) {
        profileDao.updateSubscriptionOwner(
            profileId = profileId,
            subscriptionId = subscriptionId
        )
    }

    override suspend fun deleteSubscriptionProfiles(
        subscriptionId: String
    ) {
        val profiles = profileDao.getProfilesBySubscription(subscriptionId)

        if (profiles.isEmpty()) return

        profileDao.deleteProfiles(
            profiles.map { it.id }
        )
    }
}