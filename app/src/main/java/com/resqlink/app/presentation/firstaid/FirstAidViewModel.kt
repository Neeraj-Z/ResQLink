package com.resqlink.app.presentation.firstaid

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.resqlink.app.domain.model.FirstAidGuide
import com.resqlink.app.domain.usecase.GetFirstAidGuidesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class FirstAidViewModel @Inject constructor(
    getGuides: GetFirstAidGuidesUseCase
) : ViewModel() {

    private val query = MutableStateFlow("")

    val guides: StateFlow<List<FirstAidGuide>> = query
        .flatMapLatest { getGuides(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun onQueryChanged(text: String) {
        query.value = text
    }
}
