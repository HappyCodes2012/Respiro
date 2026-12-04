package com.happy.codes.respiro.feature.plates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.happy.codes.respiro.core.domain.SavedBar
import com.happy.codes.respiro.core.domain.UserSettings
import com.happy.codes.respiro.core.domain.repository.SettingsRepository
import com.happy.codes.respiro.core.ui.stateInUi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BarsViewModel @Inject constructor(private val settingsRepo: SettingsRepository) : ViewModel() {

    /** Null until loaded, so the list never flashes the defaults. */
    val settings: StateFlow<UserSettings?> = settingsRepo.settings.stateInUi(viewModelScope, null)

    fun use(bar: SavedBar) {
        viewModelScope.launch { settingsRepo.setBarWeight(bar.weight) }
    }

    fun setBars(bars: List<SavedBar>) {
        viewModelScope.launch { settingsRepo.setSavedBars(bars) }
    }
}
