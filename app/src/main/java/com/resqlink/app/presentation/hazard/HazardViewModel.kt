package com.resqlink.app.presentation.hazard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resqlink.app.domain.model.HazardZone
import com.resqlink.app.domain.usecase.ObserveHazardsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class HazardViewModel @Inject constructor(
    observeHazards: ObserveHazardsUseCase
) : ViewModel() {

    val hazards: StateFlow<List<HazardZone>> = observeHazards()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}
