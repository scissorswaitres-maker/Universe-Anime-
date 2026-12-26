package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.FeaturedAnimeSeed
import com.example.data.local.WatchHistoryEntity
import com.example.data.local.WatchlistEntity
import com.example.data.model.AnimeItem
import com.example.data.model.ExploreState
import com.example.data.model.HomeFeedState
import com.example.data.model.PlayerQuality
import com.example.data.model.UserSettings
import com.example.data.model.WatchStatus
import com.example.data.repository.AnimeRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface DetailUiState {
    data object Loading : DetailUiState
    data class Success(
        val anime: AnimeItem,
        val recommendations: List<AnimeItem>,
        val lastHistory: WatchHistoryEntity?,
    ) : DetailUiState
    data class Error(val message: String) : DetailUiState
}

class MainViewModel(
    private val repository: AnimeRepository,
) : ViewModel() {

    private val _homeState = MutableStateFlow(HomeFeedState(isLoading = true))
    val homeState: StateFlow<HomeFeedState> = _homeState.asStateFlow()

    private val _exploreState = MutableStateFlow(ExploreState())
    val exploreState: StateFlow<ExploreState> = _exploreState.asStateFlow()

    private val _detailState = MutableStateFlow<DetailUiState>(DetailUiState.Loading)
    val detailState: StateFlow<DetailUiState> = _detailState.asStateFlow()

    val watchlist: StateFlow<List<WatchlistEntity>> = repository.watchlistFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val watchHistory: StateFlow<List<WatchHistoryEntity>> = repository.historyFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val settings: StateFlow<UserSettings> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserSettings())

    private var searchJob: Job? = null
    private var allRawExploreItems: List<AnimeItem> = FeaturedAnimeSeed.featuredOriginals

    init {
        refreshHome()
    }

    fun refreshHome() {
        viewModelScope.launch {
            _homeState.update { it.copy(isLoading = true, errorMessage = null) }
            val feed = repository.loadHomeFeed()
            _homeState.value = feed
            if (_exploreState.value.query.isBlank()) {
                allRawExploreItems = (feed.trending + feed.ongoing + feed.movies).distinctBy { it.id }
                applyExploreFilters()
            }
        }
    }

    fun onSearchQueryChanged(newQuery: String) {
        _exploreState.update { it.copy(query = newQuery, isLoading = true, errorMessage = null) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(380L)
            val result = repository.searchAnime(newQuery)
            result.onSuccess { items ->
                allRawExploreItems = items
                applyExploreFilters()
            }.onFailure {
                _exploreState.update {
                    it.copy(isLoading = false, errorMessage = "Gagal memuat hasil pencarian. Coba lagi.")
                }
            }
        }
    }

    fun onGenreSelected(genre: String) {
        _exploreState.update { it.copy(selectedGenre = genre) }
        applyExploreFilters()
    }

    fun onTypeSelected(type: String) {
        _exploreState.update { it.copy(selectedType = type) }
        applyExploreFilters()
    }

    private fun applyExploreFilters() {
        val current = _exploreState.value
        val filtered = allRawExploreItems.filter { anime ->
            val genreOk = current.selectedGenre == "Semua" ||
                anime.genres.any { it.equals(current.selectedGenre, ignoreCase = true) }
            val typeOk = when (current.selectedType) {
                "Semua" -> true
                "Film" -> anime.type.equals("Movie", ignoreCase = true)
                "Sedang Tayang" -> anime.isOngoing
                else -> anime.type.equals(current.selectedType, ignoreCase = true)
            }
            genreOk && typeOk
        }
        _exploreState.update { it.copy(results = filtered, isLoading = false, errorMessage = null) }
    }

    fun loadDetail(animeId: Int) {
        viewModelScope.launch {
            val snap = repository.getCachedAnimeSnapshot(animeId)
            if (snap != null) {
                val history = repository.getHistoryForAnime(animeId)
                _detailState.value = DetailUiState.Success(
                    anime = snap,
                    recommendations = repository.getRecommendations(animeId),
                    lastHistory = history,
                )
            } else {
                _detailState.value = DetailUiState.Loading
            }

            val full = repository.getAnimeDetail(animeId)
            if (full != null) {
                val history = repository.getHistoryForAnime(animeId)
                _detailState.value = DetailUiState.Success(
                    anime = full,
                    recommendations = repository.getRecommendations(animeId),
                    lastHistory = history,
                )
            } else if (snap == null) {
                _detailState.value = DetailUiState.Error("Detail anime tidak ditemukan atau jaringan terputus.")
            }
        }
    }

    fun observeWatchlistItem(animeId: Int): Flow<WatchlistEntity?> = repository.observeWatchlistStatus(animeId)

    fun setWatchStatus(anime: AnimeItem, status: WatchStatus?) {
        viewModelScope.launch {
            repository.toggleWatchlist(anime, status)
        }
    }

    fun removeFromWatchlist(animeId: Int) {
        viewModelScope.launch { repository.removeWatchlistById(animeId) }
    }

    fun restoreWatchlistItem(item: WatchlistEntity) {
        viewModelScope.launch {
            val status = WatchStatus.fromKey(item.statusKey) ?: WatchStatus.PLAN_TO_WATCH
            val anime = repository.getCachedAnimeSnapshot(item.animeId) ?: AnimeItem(
                id = item.animeId,
                title = item.title,
                synopsis = "",
                score = item.score,
                year = item.year,
                status = "Rilis",
                type = item.type,
                totalEpisodes = item.totalEpisodes,
                studio = "",
                genres = emptyList(),
                posterUrl = item.posterUrl,
                defaultStreamUrl = FeaturedAnimeSeed.streamForEpisode(item.animeId, 1),
            )
            repository.toggleWatchlist(anime, status)
        }
    }

    suspend fun getAnimeForPlayer(animeId: Int): AnimeItem? {
        return repository.getAnimeDetail(animeId) ?: repository.getCachedAnimeSnapshot(animeId)
    }

    suspend fun getSavedPositionMs(animeId: Int, episodeNumber: Int): Long {
        val history = repository.getHistoryForAnime(animeId) ?: return 0L
        return if (history.episodeNumber == episodeNumber) history.positionMs else 0L
    }

    fun saveProgress(
        animeId: Int,
        title: String,
        posterUrl: String?,
        episodeNumber: Int,
        episodeTitle: String,
        streamUrl: String,
        positionMs: Long,
        durationMs: Long,
    ) {
        if (animeId < 0) return // Don't persist temporary local file URIs inside catalog history
        viewModelScope.launch {
            repository.saveWatchProgress(
                animeId = animeId,
                title = title,
                posterUrl = posterUrl,
                episodeNumber = episodeNumber,
                episodeTitle = episodeTitle,
                streamUrl = streamUrl,
                positionMs = positionMs,
                durationMs = durationMs,
            )
        }
    }

    fun deleteHistoryItem(animeId: Int) {
        viewModelScope.launch { repository.deleteHistoryItem(animeId) }
    }

    fun clearHistory() {
        viewModelScope.launch { repository.clearHistory() }
    }

    fun clearCache() {
        viewModelScope.launch { repository.clearCache() }
    }

    fun setAutoNext(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoNext(enabled) }
    }

    fun setShowSubtitles(enabled: Boolean) {
        viewModelScope.launch { repository.setShowSubtitles(enabled) }
    }

    fun setDefaultQuality(quality: PlayerQuality) {
        viewModelScope.launch { repository.setDefaultQuality(quality) }
    }

    fun setSkipIntroSeconds(seconds: Int) {
        viewModelScope.launch { repository.setSkipIntroSeconds(seconds) }
    }

    fun setAmoledBlack(enabled: Boolean) {
        viewModelScope.launch { repository.setAmoledBlack(enabled) }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { repository.setDarkTheme(enabled) }
    }

    class Factory(private val repository: AnimeRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository) as T
        }
    }
}
