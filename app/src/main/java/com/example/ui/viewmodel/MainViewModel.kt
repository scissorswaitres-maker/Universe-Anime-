package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.FeaturedAnimeSeed
import com.example.data.local.UploadedVideoEntity
import com.example.data.local.WatchHistoryEntity
import com.example.data.local.WatchlistEntity
import com.example.data.model.AnimeItem
import com.example.data.model.ExploreSortOption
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

    val recentSearches: StateFlow<List<String>> = repository.recentSearchesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val uploadedVideos: StateFlow<List<UploadedVideoEntity>> = repository.uploadedVideosFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val hasAdminCredential: StateFlow<Boolean> = repository.hasAdminCredentialFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val _isAdminUnlocked = MutableStateFlow(false)
    val isAdminUnlocked: StateFlow<Boolean> = _isAdminUnlocked.asStateFlow()

    private val _adminAuthError = MutableStateFlow<String?>(null)
    val adminAuthError: StateFlow<String?> = _adminAuthError.asStateFlow()

    private var failedAttempts = 0
    private var lockoutUntilMs = 0L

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
            delay(360L)
            val result = repository.searchAnime(newQuery, _exploreState.value.sortOption.apiOrderBy)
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

    fun onSearchSubmitted(rawQuery: String = _exploreState.value.query) {
        val cleaned = rawQuery.trim()
        if (cleaned.length >= 2) {
            viewModelScope.launch { repository.addRecentSearch(cleaned) }
        }
        onSearchQueryChanged(cleaned)
    }

    fun removeRecentSearch(query: String) {
        viewModelScope.launch { repository.removeRecentSearch(query) }
    }

    fun clearRecentSearches() {
        viewModelScope.launch { repository.clearRecentSearches() }
    }

    fun onGenreSelected(genre: String) {
        _exploreState.update { it.copy(selectedGenre = genre) }
        applyExploreFilters()
    }

    fun browseByGenre(genreName: String, malGenreId: Int) {
        searchJob?.cancel()
        _exploreState.update {
            it.copy(
                query = "",
                selectedGenre = genreName,
                selectedType = "Semua",
                isLoading = true,
                errorMessage = null,
            )
        }
        searchJob = viewModelScope.launch {
            val result = repository.getAnimeByGenre(genreName, malGenreId)
            result.onSuccess { items ->
                allRawExploreItems = items
                applyExploreFilters()
            }.onFailure {
                _exploreState.update {
                    it.copy(isLoading = false, errorMessage = "Gagal memuat kategori $genreName.")
                }
            }
        }
    }

    fun onTypeSelected(type: String) {
        _exploreState.update { it.copy(selectedType = type) }
        applyExploreFilters()
    }

    fun onSortSelected(sortOption: ExploreSortOption) {
        _exploreState.update { it.copy(sortOption = sortOption) }
        if (_exploreState.value.query.isNotBlank()) {
            onSearchQueryChanged(_exploreState.value.query)
        } else {
            applyExploreFilters()
        }
    }

    fun toggleExploreViewMode() {
        _exploreState.update { it.copy(isListView = !it.isListView) }
    }

    fun resetExploreFilters() {
        _exploreState.update {
            it.copy(
                query = "",
                selectedGenre = "Semua",
                selectedType = "Semua",
                sortOption = ExploreSortOption.POPULAR,
            )
        }
        onSearchQueryChanged("")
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
        val sorted = when (current.sortOption) {
            ExploreSortOption.POPULAR -> filtered
            ExploreSortOption.HIGHEST_SCORE -> filtered.sortedByDescending { it.score }
            ExploreSortOption.NEWEST -> filtered.sortedByDescending { it.year }
            ExploreSortOption.TITLE_AZ -> filtered.sortedBy { it.title.lowercase() }
        }
        _exploreState.update { it.copy(results = sorted, isLoading = false, errorMessage = null) }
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

    fun clearAdminError() {
        _adminAuthError.value = null
    }

    fun setupAdminCredential(secret: String, confirmSecret: String, onSuccess: () -> Unit = {}) {
        val clean = secret.trim()
        if (clean.length < 6) {
            _adminAuthError.value = "PIN/Kata sandi Admin minimal 6 karakter."
            return
        }
        if (clean != confirmSecret.trim()) {
            _adminAuthError.value = "Konfirmasi PIN/kata sandi tidak cocok."
            return
        }
        viewModelScope.launch {
            repository.setupAdminCredential(clean)
            _adminAuthError.value = null
            failedAttempts = 0
            lockoutUntilMs = 0L
            _isAdminUnlocked.value = true
            onSuccess()
        }
    }

    fun unlockAdmin(secret: String, onSuccess: () -> Unit = {}) {
        val now = System.currentTimeMillis()
        if (now < lockoutUntilMs) {
            val secs = ((lockoutUntilMs - now) / 1000L).coerceAtLeast(1L)
            _adminAuthError.value = "Terlalu banyak percobaan gagal. Coba lagi dalam $secs detik."
            return
        }
        val clean = secret.trim()
        if (clean.isEmpty()) {
            _adminAuthError.value = "Masukkan PIN/kata sandi Admin terlebih dahulu."
            return
        }
        viewModelScope.launch {
            val ok = repository.verifyAdminCredential(clean)
            if (ok) {
                failedAttempts = 0
                lockoutUntilMs = 0L
                _adminAuthError.value = null
                _isAdminUnlocked.value = true
                onSuccess()
            } else {
                failedAttempts += 1
                if (failedAttempts >= 5) {
                    lockoutUntilMs = System.currentTimeMillis() + 30_000L
                    failedAttempts = 0
                    _adminAuthError.value = "5x salah. Akses dikunci sementara selama 30 detik."
                } else {
                    _adminAuthError.value = "PIN/kata sandi salah. Percobaan ${failedAttempts}/5."
                }
            }
        }
    }

    fun lockAdmin() {
        _isAdminUnlocked.value = false
        _adminAuthError.value = null
    }

    fun saveUploadedVideo(
        existingId: Int = 0,
        title: String,
        episodeNumber: Int,
        episodeTitle: String,
        synopsis: String,
        genre: String,
        year: Int,
        status: String,
        videoUri: String,
        posterUri: String?,
        onResult: (Result<Unit>) -> Unit,
    ) {
        if (!_isAdminUnlocked.value) {
            onResult(Result.failure(IllegalStateException("Sesi Admin terkunci. Masuk terlebih dahulu.")))
            return
        }
        val cleanTitle = title.trim().take(80)
        if (cleanTitle.isEmpty()) {
            onResult(Result.failure(IllegalArgumentException("Judul anime wajib diisi.")))
            return
        }
        if (episodeNumber !in 1..9999) {
            onResult(Result.failure(IllegalArgumentException("Nomor episode harus antara 1 sampai 9999.")))
            return
        }
        if (year !in 1970..2035) {
            onResult(Result.failure(IllegalArgumentException("Tahun rilis tidak valid.")))
            return
        }
        val scheme = videoUri.substringBefore(":", "").lowercase()
        if (videoUri.isBlank() || (scheme != "content" && scheme != "file")) {
            onResult(Result.failure(IllegalArgumentException("Pilih file video yang valid dari perangkat.")))
            return
        }
        val safePoster = posterUri?.takeIf {
            val ps = it.substringBefore(":", "").lowercase()
            ps == "content" || ps == "file"
        }

        viewModelScope.launch {
            repository.saveUploadedVideo(
                UploadedVideoEntity(
                    id = existingId,
                    title = cleanTitle,
                    episodeNumber = episodeNumber,
                    episodeTitle = episodeTitle.trim().ifBlank { "Episode $episodeNumber" }.take(80),
                    synopsis = synopsis.trim().ifBlank { "Diunggah oleh Admin KiroAnime." }.take(600),
                    genre = genre.ifBlank { "Aksi" },
                    year = year,
                    status = if (status == "Tamat") "Tamat" else "Sedang Tayang",
                    videoUri = videoUri,
                    posterUri = safePoster,
                    createdAt = System.currentTimeMillis(),
                )
            )
            onResult(Result.success(Unit))
        }
    }

    fun deleteUploadedVideo(id: Int) {
        if (!_isAdminUnlocked.value) return
        viewModelScope.launch {
            repository.deleteUploadedVideo(id)
        }
    }

    class Factory(private val repository: AnimeRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository) as T
        }
    }
}
