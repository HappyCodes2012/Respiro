package com.happy.codes.respiro.feature.plates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.happy.codes.respiro.core.domain.UserSettings
import com.happy.codes.respiro.core.domain.WarmupScheme
import com.happy.codes.respiro.core.domain.repository.SettingsRepository
import com.happy.codes.respiro.core.ui.stateInUi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WarmupSchemeViewModel @Inject constructor(private val settingsRepo: SettingsRepository) : ViewModel() {

    /** Null until loaded: the editor starts from the saved scheme, not the defaults. */
    val settings: StateFlow<UserSettings?> = settingsRepo.settings.stateInUi(viewModelScope, null)

    /** Saves [scheme], then [onSaved] (navigation) once it is stored. */
    fun save(scheme: WarmupScheme, onSaved: () -> Unit) {
        viewModelScope.launch {
            settingsRepo.setCustomWarmup(scheme)
            onSaved()
        }
    }
}
