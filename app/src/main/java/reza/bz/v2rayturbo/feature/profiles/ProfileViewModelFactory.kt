package reza.bz.v2rayturbo.feature.profiles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import reza.bz.v2rayturbo.domain.repository.ProfileRepository

class ProfileViewModelFactory (
    private val repository : ProfileRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ProfilesViewModel::class.java)){
            return ProfilesViewModel(repository) as T
        }
        throw IllegalArgumentException(
            "Unknown ViewModel class : ${modelClass.name}"
        )
    }
}