package com.streamls.helionplay.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.streamls.helionplay.data.repository.AppDataRepository
import com.streamls.helionplay.data.websocket.JellyfinWebSocketManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val appDataRepository: AppDataRepository,
    private val webSocketManager: JellyfinWebSocketManager,
) : ViewModel() {

    val webSocketState = webSocketManager.connectionState

    val uiState: StateFlow<MainUiState> =
        combine(appDataRepository.userName, appDataRepository.userProfileImageUrl) { name, imageUrl
                ->
                MainUiState(userName = name, userProfileImageUrl = imageUrl)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = MainUiState(),
            )
}
