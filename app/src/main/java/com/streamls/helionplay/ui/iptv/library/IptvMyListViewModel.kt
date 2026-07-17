package com.streamls.helionplay.ui.iptv.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.streamls.helionplay.data.models.iptv.IptvProfileItem
import com.streamls.helionplay.data.repository.iptv.IptvProfileLibraryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class IptvMyListState(
    val favorites: List<IptvProfileItem> = emptyList(),
    val followed: List<IptvProfileItem> = emptyList(),
)

@HiltViewModel
class IptvMyListViewModel @Inject constructor(
    private val repository: IptvProfileLibraryRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(IptvMyListState())
    val state: StateFlow<IptvMyListState> = _state.asStateFlow()
    private var profileJob: Job? = null

    fun selectProfile(profileId: String) {
        profileJob?.cancel()
        profileJob = viewModelScope.launch {
            combine(
                repository.observeFavorites(profileId),
                repository.observeFollowed(profileId),
            ) { favorites, followed -> IptvMyListState(favorites, followed) }
                .collect(_state::emit)
        }
    }
}
