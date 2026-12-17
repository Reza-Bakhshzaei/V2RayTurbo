package reza.bz.v2rayturbo.feature.profiles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import reza.bz.v2rayturbo.domain.repository.ProfileRepository
import reza.bz.v2rayturbo.domain.repository.SubscriptionRepository

class SubscriptionViewModelFactory(
    private val subscriptionRepository: SubscriptionRepository,
    private val profileRepository: ProfileRepository
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(
        modelClass: Class<T>
    ): T {
        if (modelClass.isAssignableFrom(SubscriptionViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return SubscriptionViewModel(
                subscriptionRepository,
                profileRepository
            ) as T
        }

        throw IllegalArgumentException(
            "Unknown ViewModel class: ${modelClass.name}"
        )
    }
}