package reza.bz.v2rayturbo.feature.profiles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import reza.bz.v2rayturbo.domain.model.ServerProfile
import reza.bz.v2rayturbo.domain.repository.ProfileRepository
import reza.bz.v2rayturbo.data.mapper.ConfigParser

data class ProfilesUiState(
    val profiles: List<ServerProfile> = emptyList(),
    val selectedProfileId: String? = null,
    val error: String? = null
)

class ProfilesViewModel(
    private val repository: ProfileRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfilesUiState())
    val uiState = _uiState.asStateFlow()

    init {
        observeProfiles()
    }

    private fun observeProfiles() {
        viewModelScope.launch {
            repository.getProfiles().collect { profiles ->
                _uiState.update {
                    it.copy(profiles = profiles)
                }
            }
        }

        viewModelScope.launch {
            repository.getSelectedProfileId().collect { selectedId ->
                _uiState.update {
                    it.copy(selectedProfileId = selectedId)
                }
            }
        }
    }


    fun addProfile(link: String) {
        val profile = ConfigParser.parse(link)

        if (profile == null) {
            _uiState.update {
                it.copy(error = "Invalid or unsupported configuration")
            }
            return
        }

        viewModelScope.launch {
            try {
                repository.addProfile(profile)
                _uiState.update {
                    it.copy(error = null)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(error = e.message ?: "Failed to save profile")
                }
            }
        }
    }

    fun selectProfile(id: String) {
        viewModelScope.launch {
            try {
                repository.selectProfile(id)

                _uiState.update {
                    it.copy(error = null)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(error = e.message ?: "Failed to select profile")
                }
            }
        }
    }

    fun deleteProfile(id: String) {
        viewModelScope.launch {
            try {
                repository.deleteProfile(id)

                _uiState.update {
                    it.copy(
                        selectedProfileId =
                            if (it.selectedProfileId == id) null
                            else it.selectedProfileId,
                        error = null
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(error = e.message ?: "Failed to delete profile")
                }
            }
        }
    }

    fun deleteAllProfiles() {
        viewModelScope.launch {
            try {
                repository.deleteAllProfiles()

                _uiState.update {
                    it.copy(
                        selectedProfileId = null,
                        error = null
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(error = e.message ?: "Failed to delete profiles")
                }
            }
        }
    }

    fun clearError() {
        _uiState.update {
            it.copy(error = null)
        }
    }
}