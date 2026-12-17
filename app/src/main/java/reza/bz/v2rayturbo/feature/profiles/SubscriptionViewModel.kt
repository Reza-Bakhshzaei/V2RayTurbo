package reza.bz.v2rayturbo.feature.profiles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import reza.bz.v2rayturbo.data.mapper.ProfileFingerprint
import reza.bz.v2rayturbo.data.remote.SubscriptionClient
import reza.bz.v2rayturbo.domain.model.Subscription
import reza.bz.v2rayturbo.domain.repository.ProfileRepository
import reza.bz.v2rayturbo.domain.repository.SubscriptionRepository
import java.util.UUID

data class SubscriptionUiState(
    val isLoading: Boolean = false,
    val message: String? = null,
    val error: String? = null,
    val importedCount: Int = 0,
    val duplicateCount: Int = 0,
    val invalidCount: Int = 0
)

class SubscriptionViewModel(
    private val subscriptionRepository: SubscriptionRepository,
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SubscriptionUiState())
    val uiState = _uiState.asStateFlow()

    val subscriptions = subscriptionRepository.getSubscriptions()

    fun addSubscription(name: String, url: String) {
        if (_uiState.value.isLoading) return

        if (name.isBlank() || url.isBlank()) {
            _uiState.value = SubscriptionUiState(
                error = "Name and subscription URL are required"
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = SubscriptionUiState(isLoading = true)

            val subscription = Subscription(
                id = UUID.randomUUID().toString(),
                name = name.trim(),
                url = url.trim()
            )

            try {
                val added = subscriptionRepository.addSubscription(subscription)

                if (!added) {
                    throw IllegalStateException(
                        "This subscription already exists"
                    )
                }

                importProfiles(subscription)

            } catch (e: Exception) {
                _uiState.value = SubscriptionUiState(
                    error = e.message ?: "Failed to add subscription"
                )
            }
        }
    }

    fun refreshSubscription(subscription: Subscription) {
        if (_uiState.value.isLoading) return

        viewModelScope.launch {
            _uiState.value = SubscriptionUiState(isLoading = true)

            try {
                importProfiles(subscription)
            } catch (e: Exception) {
                _uiState.value = SubscriptionUiState(
                    error = e.message ?: "Failed to refresh subscription"
                )
            }
        }
    }

    private suspend fun importProfiles(subscription: Subscription) {
        val result = SubscriptionClient.download(subscription.url)

        val incomingProfiles = result.profiles
        val incomingHashes = incomingProfiles
            .map { ProfileFingerprint.create(it) }
            .toSet()

        val allSubscriptions = subscriptionRepository
            .getSubscriptions()
            .first()

        val otherSubscriptions = allSubscriptions.filter {
            it.id != subscription.id
        }

        val existingProfiles = profileRepository
            .getProfiles()
            .first()

        var importedCount = 0
        var duplicateCount = 0

        for (profile in incomingProfiles) {
            val hash = ProfileFingerprint.create(profile)

            val existing = existingProfiles.firstOrNull {
                ProfileFingerprint.create(it) == hash
            }

            if (existing == null) {
                val added = profileRepository.addProfile(
                    profile.copy(subscriptionId = subscription.id)
                )

                if (added) importedCount++ else duplicateCount++
            } else {
                duplicateCount++
                // Manual profiles always keep their ownership.
                if (existing.subscriptionId == null) {
                    continue
                }

                // Existing profiles are not recreated, preserving ping data.
            }
        }

        // Remove stale profiles owned by this subscription.
        val latestProfiles = profileRepository
            .getProfiles()
            .first()

        val ownedProfiles = latestProfiles.filter {
            it.subscriptionId == subscription.id
        }

        for (profile in ownedProfiles) {
            val hash = ProfileFingerprint.create(profile)

            if (hash !in incomingHashes) {
                val replacementOwner = otherSubscriptions.firstOrNull {
                    hash in it.profileHashes
                }

                if (replacementOwner != null) {
                    profileRepository.updateSubscriptionOwner(
                        profileId = profile.id,
                        subscriptionId = replacementOwner.id
                    )
                } else {
                    profileRepository.deleteProfile(profile.id)
                }
            }
        }

        // Store the latest fingerprints for future ownership transfers.
        subscriptionRepository.updateProfileHashes(
            id = subscription.id,
            hashes = incomingHashes
        )

        subscriptionRepository.updateLastUpdated(
            id = subscription.id,
            timestamp = System.currentTimeMillis()
        )

        _uiState.value = SubscriptionUiState(
            message = "Subscription updated successfully",
            importedCount = importedCount,
            duplicateCount = duplicateCount,
            invalidCount = result.invalidLinks
        )
    }

    fun deleteSubscription(subscription: Subscription) {
        if (_uiState.value.isLoading) return

        viewModelScope.launch {
            _uiState.value = SubscriptionUiState(isLoading = true)

            try {
                val remainingSubscriptions = subscriptionRepository
                    .getSubscriptions()
                    .first()
                    .filter { it.id != subscription.id }

                val ownedProfiles = profileRepository
                    .getProfiles()
                    .first()
                    .filter { it.subscriptionId == subscription.id }

                for (profile in ownedProfiles) {
                    val hash = ProfileFingerprint.create(profile)

                    val replacementOwner = remainingSubscriptions.firstOrNull {
                        hash in it.profileHashes
                    }

                    if (replacementOwner != null) {
                        profileRepository.updateSubscriptionOwner(
                            profileId = profile.id,
                            subscriptionId = replacementOwner.id
                        )
                    } else {
                        profileRepository.deleteProfile(profile.id)
                    }
                }

                subscriptionRepository.deleteSubscription(subscription.id)

                _uiState.value = SubscriptionUiState(
                    message = "Subscription deleted successfully"
                )
            } catch (e: Exception) {
                _uiState.value = SubscriptionUiState(
                    error = e.message ?: "Failed to delete subscription"
                )
            }
        }
    }

    fun clearMessage() {
        _uiState.value = SubscriptionUiState()
    }
}