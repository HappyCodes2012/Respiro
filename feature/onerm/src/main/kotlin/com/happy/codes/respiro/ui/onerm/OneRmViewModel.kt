package com.happy.codes.respiro.ui.onerm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.happy.codes.respiro.domain.WeightUnit
import com.happy.codes.respiro.domain.repository.SettingsRepository
import com.happy.codes.respiro.ui.stateInUi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** The 1RM calculator is pure input math; it only needs the unit to show results in. */
@HiltViewModel
class OneRmViewModel @Inject constructor(settings: SettingsRepository) : ViewModel() {
    val unit: StateFlow<WeightUnit> = settings.settings.map { it.unit }.stateInUi(viewModelScope, WeightUnit.KG)
}
