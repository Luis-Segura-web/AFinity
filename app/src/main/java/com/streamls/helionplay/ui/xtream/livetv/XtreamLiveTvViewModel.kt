package com.streamls.helionplay.ui.xtream.livetv

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.streamls.helionplay.data.models.livetv.AfinityChannel
import com.streamls.helionplay.data.models.livetv.AfinityProgram
import com.streamls.helionplay.data.models.livetv.LiveTvPlaybackInfo
import com.streamls.helionplay.data.repository.livetv.XtreamLiveTvRepository
import com.streamls.helionplay.ui.livetv.LiveTvTab
import com.streamls.helionplay.ui.livetv.LiveTvUiState
import com.streamls.helionplay.ui.livetv.models.LiveTvCategory
import com.streamls.helionplay.ui.livetv.models.ProgramWithChannel
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import timber.log.Timber

@HiltViewModel
class XtreamLiveTvViewModel @Inject constructor(
    private val repository: XtreamLiveTvRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(LiveTvUiState())
    val uiState: StateFlow<LiveTvUiState> = _uiState.asStateFlow()
    private val _selectedLetter = MutableStateFlow<String?>(null)
    val selectedLetter: StateFlow<String?> = _selectedLetter.asStateFlow()
    private var allChannels: List<AfinityChannel> = emptyList()
    private var refreshJob: Job? = null
    private var visible = false

    init { loadChannels() }

    private fun loadChannels() = viewModelScope.launch {
        _uiState.update { it.copy(isLoading = true, error = null) }
        if (!repository.hasActiveServer()) {
            _uiState.update { it.copy(isLoading = false, hasLiveTvAccess = false) }
            return@launch
        }
        runCatching { repository.getChannels() }
            .onSuccess { channels ->
                allChannels = channels
                applyLetterFilter()
                _uiState.update { it.copy(isLoading = false, hasLiveTvAccess = true, epgChannels = channels) }
                loadCategorizedPrograms()
            }
            .onFailure { error ->
                Timber.e(error, "Failed to load Xtream channels")
                _uiState.update { it.copy(isLoading = false, hasLiveTvAccess = true, error = error.message) }
            }
    }

    fun selectTab(tab: LiveTvTab) {
        _uiState.update { it.copy(selectedTab = tab) }
        when (tab) {
            LiveTvTab.HOME -> loadCategorizedPrograms()
            LiveTvTab.GUIDE -> loadEpgData()
            LiveTvTab.CHANNELS -> Unit
        }
    }

    fun onLetterSelected(letter: String) {
        _selectedLetter.value = letter.takeUnless { it == _selectedLetter.value }
        applyLetterFilter()
    }

    fun clearLetterFilter() { _selectedLetter.value = null; applyLetterFilter() }

    private fun applyLetterFilter() {
        val letter = _selectedLetter.value
        val filtered = if (letter == null) allChannels else allChannels.filter { channel ->
            val first = channel.name.firstOrNull()?.uppercaseChar()
            if (letter == "#") first != null && !first.isLetter() else first?.toString() == letter
        }
        _uiState.update { it.copy(channels = filtered) }
    }

    fun loadCategorizedPrograms() = viewModelScope.launch {
        if (allChannels.isEmpty()) return@launch
        _uiState.update { it.copy(isCategoriesLoading = true) }
        val programs = loadPrograms(allChannels.take(80), 10).filter(AfinityProgram::isCurrentlyAiring)
        val channels = allChannels.associateBy(AfinityChannel::id)
        val pairs = programs.mapNotNull { program -> channels[program.channelId]?.let { ProgramWithChannel(program, it) } }
        val result = linkedMapOf<LiveTvCategory, List<ProgramWithChannel>>()
        result[LiveTvCategory.ON_NOW] = pairs.sortedBy { it.channel.channelNumber?.toIntOrNull() ?: Int.MAX_VALUE }
        fun ProgramWithChannel.matches(vararg terms: String): Boolean {
            val text = (program.genres + program.name + program.overview).joinToString(" ").lowercase()
            return terms.any(text::contains)
        }
        result[LiveTvCategory.MOVIES] = pairs.filter { it.matches("movie", "película", "cine") }.sortedBy { it.program.name.lowercase() }
        result[LiveTvCategory.SHOWS] = pairs.filter { it.matches("series", "show", "serie") }.sortedBy { it.program.name.lowercase() }
        result[LiveTvCategory.SPORTS] = pairs.filter { it.matches("sport", "deporte", "fútbol", "soccer") }.sortedBy { it.program.name.lowercase() }
        result[LiveTvCategory.KIDS] = pairs.filter { it.matches("kids", "children", "infantil", "niños") }.sortedBy { it.program.name.lowercase() }
        result[LiveTvCategory.NEWS] = pairs.filter { it.matches("news", "noticias") }.sortedBy { it.program.name.lowercase() }
        _uiState.update { it.copy(categorizedPrograms = result.filterValues(List<*>::isNotEmpty), isCategoriesLoading = false) }
    }

    fun loadEpgData() = viewModelScope.launch {
        if (allChannels.isEmpty()) return@launch
        _uiState.update { it.copy(isEpgLoading = true) }
        val start = _uiState.value.epgStartTime
        val end = start.plusHours(_uiState.value.epgVisibleHours.toLong() + 1)
        val programs = loadPrograms(allChannels, 50).filter { program ->
            val programStart = program.startDate
            val programEnd = program.endDate
            programStart != null && programEnd != null && programEnd.isAfter(start) && programStart.isBefore(end)
        }
        _uiState.update { it.copy(epgChannels = allChannels, epgPrograms = programs.groupBy(AfinityProgram::channelId), isEpgLoading = false) }
    }

    private suspend fun loadPrograms(channels: List<AfinityChannel>, limit: Int): List<AfinityProgram> =
        channels.chunked(12).flatMap { batch ->
            batch.map { channel -> viewModelScope.async(Dispatchers.IO) {
                runCatching { repository.getPrograms(channel.id, limit) }.getOrDefault(emptyList())
            } }.awaitAll().flatten()
        }

    fun jumpToNow() {
        _uiState.update { it.copy(epgStartTime = LocalDateTime.now().truncatedTo(ChronoUnit.HOURS)) }
        loadEpgData()
    }

    fun navigateEpgTime(hours: Int) {
        _uiState.update { it.copy(epgStartTime = it.epgStartTime.plusHours(hours.toLong())) }
        loadEpgData()
    }

    fun setScreenVisibility(value: Boolean) {
        visible = value
        refreshJob?.cancel()
        if (value) {
            when (_uiState.value.selectedTab) {
                LiveTvTab.HOME -> loadCategorizedPrograms()
                LiveTvTab.GUIDE -> loadEpgData()
                LiveTvTab.CHANNELS -> Unit
            }
            refreshJob = viewModelScope.launch {
            while (isActive && visible) {
                delay(60_000)
                when (_uiState.value.selectedTab) {
                    LiveTvTab.HOME -> loadCategorizedPrograms()
                    LiveTvTab.GUIDE -> loadEpgData()
                    LiveTvTab.CHANNELS -> Unit
                }
            }
            }
        }
    }

    fun loadCatchup(channel: AfinityChannel, program: AfinityProgram, onReady: (LiveTvPlaybackInfo) -> Unit) = viewModelScope.launch {
        repository.getCatchupPlaybackInfo(channel.id, program)?.let(onReady)
    }

    fun refresh() = loadChannels()
}
