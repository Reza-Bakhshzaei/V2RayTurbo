package reza.bz.v2rayturbo.feature.profiles

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import reza.bz.v2rayturbo.domain.repository.ProfileRepository

class PingTestViewModelFactory(
    private val application: Application,
    private val profileRepository: ProfileRepository
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(
        modelClass: Class<T>
    ): T {
        if (modelClass.isAssignableFrom(PingTestViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return PingTestViewModel(
                application,
                profileRepository
            ) as T
        }

        throw IllegalArgumentException(
            "Unknown ViewModel class: ${modelClass.name}"
        )
    }
}