package com.example.data.repository

import com.example.data.local.AnimeDao
import com.example.data.local.CachedAnimeEntity
import com.example.data.local.FeaturedAnimeSeed
import com.example.data.local.SettingsDataStore
import com.example.data.local.UploadedVideoEntity
import com.example.data.local.WatchHistoryEntity
import com.example.data.local.WatchlistEntity
import com.example.data.model.AnimeItem
import com.example.data.model.EpisodeItem
import com.example.data.model.HomeFeedState
import com.example.data.model.PlayerQuality
import com.example.data.model.UserSettings
import com.example.data.model.WatchStatus
import com.example.data.remote.JikanAnimeDto
import com.example.data.remote.JikanApiService
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import java.util.concurrent.ConcurrentHashMap

class AnimeRepository(
    private val api: JikanApiService,
    private val dao: AnimeDao,
    private val settingsStore: SettingsDataStore,
) {
    private val memoryCatalog = ConcurrentHashMap<Int, AnimeItem>()

    init {
        FeaturedAnimeSeed.featuredOriginals.forEach { memoryCatalog[it.id] = it }
    }

    val watchlistFlow: Flow<List<WatchlistEntity>> = dao.observeWatchlist()
    val historyFlow: Flow<List<WatchHistoryEntity>> = dao.observeWatchHistory()
    val settingsFlow: Flow<UserSettings> = settingsStore.settingsFlow

    fun observeWatchlistStatus(animeId: Int): Flow<WatchlistEntity?> = dao.observeWatchlistItem(animeId)

    suspend fun loadHomeFeed(): HomeFeedState = coroutineScope {
        val hero = FeaturedAnimeSeed.featuredOriginals.first()

        val trendingDeferred = async { runCatching { api.getTopAnime().data } }
        val ongoingDeferred = async { runCatching { api.getSeasonalAnime().data } }
        val moviesDeferred = async { runCatching { api.getTopMovies().data } }

        val trendingRes = trendingDeferred.await()
        val ongoingRes = ongoingDeferred.await()
        val moviesRes = moviesDeferred.await()

        val allFailed = trendingRes.isFailure && ongoingRes.isFailure && moviesRes.isFailure

        val trending = trendingRes.getOrNull()?.map { it.toDomain() }?.takeIf { it.isNotEmpty() }
            ?: dao.getCachedByCategory("trending").map { it.toDomain() }
        val ongoing = ongoingRes.getOrNull()?.map { it.toDomain() }?.takeIf { it.isNotEmpty() }
            ?: dao.getCachedByCategory("ongoing").map { it.toDomain() }
        val movies = moviesRes.getOrNull()?.map { it.toDomain() }?.takeIf { it.isNotEmpty() }
            ?: dao.getCachedByCategory("movie").map { it.toDomain() }

        // Persist fresh remote responses to Room cache
        val toCache = buildList {
            trendingRes.getOrNull()?.map { it.toDomain() }?.forEach { add(it.toCacheEntity("trending")) }
            ongoingRes.getOrNull()?.map { it.toDomain() }?.forEach { add(it.toCacheEntity("ongoing")) }
            moviesRes.getOrNull()?.map { it.toDomain() }?.forEach { add(it.toCacheEntity("movie")) }
        }
        if (toCache.isNotEmpty()) {
            runCatching { dao.upsertCachedAnime(toCache) }
        }

        val finalTrending = (FeaturedAnimeSeed.featuredOriginals + trending).distinctBy { it.id }
        val finalOngoing = (FeaturedAnimeSeed.featuredOriginals.filter { it.isOngoing } + ongoing).distinctBy { it.id }
        val finalMovies = (FeaturedAnimeSeed.featuredOriginals.filter { it.type == "Movie" } + movies).distinctBy { it.id }

        (finalTrending + finalOngoing + finalMovies).forEach { memoryCatalog[it.id] = it }

        HomeFeedState(
            isLoading = false,
            isOfflineFallback = allFailed,
            errorMessage = if (allFailed) "Menampilkan koleksi pilihan (offline)" else null,
            featuredAnime = hero,
            trending = finalTrending,
            ongoing = finalOngoing,
            movies = finalMovies,
        )
    }

    suspend fun searchAnime(query: String, orderBy: String = "popularity"): Result<List<AnimeItem>> = runCatching {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            return@runCatching memoryCatalog.values.sortedByDescending { it.score }
        }
        val localMatches = FeaturedAnimeSeed.featuredOriginals.filter {
            it.title.contains(trimmed, ignoreCase = true) ||
                it.genres.any { g -> g.contains(trimmed, ignoreCase = true) }
        }
        val remote = runCatching {
            api.searchAnime(query = trimmed, orderBy = orderBy).data.map { it.toDomain() }
        }.getOrElse {
            memoryCatalog.values.filter {
                it.title.contains(trimmed, ignoreCase = true) ||
                    it.genres.any { g -> g.contains(trimmed, ignoreCase = true) }
            }
        }
        val combined = (localMatches + remote).distinctBy { it.id }
        combined.forEach { memoryCatalog[it.id] = it }
        combined
    }

    suspend fun getAnimeByGenre(genreName: String, malGenreId: Int): Result<List<AnimeItem>> = runCatching {
        val localMatches = FeaturedAnimeSeed.featuredOriginals.filter {
            it.genres.any { g -> g.equals(genreName, ignoreCase = true) }
        }
        val remote = runCatching {
            api.searchAnime(genres = malGenreId.toString(), orderBy = "popularity", limit = 24)
                .data.map { it.toDomain() }
        }.getOrElse {
            memoryCatalog.values.filter {
                it.genres.any { g -> g.equals(genreName, ignoreCase = true) }
            }
        }
        val combined = (localMatches + remote).distinctBy { it.id }
        combined.forEach { memoryCatalog[it.id] = it }
        combined
    }

    suspend fun getAnimeDetail(animeId: Int): AnimeItem? {
        val seed = FeaturedAnimeSeed.featuredOriginals.find { it.id == animeId }
        if (seed != null) {
            memoryCatalog[seed.id] = seed
            return seed
        }

        val cached = memoryCatalog[animeId]
        val detailDto = runCatching { api.getAnimeDetail(animeId).data }.getOrNull()
        val episodesDto = runCatching { api.getAnimeEpisodes(animeId).data }.getOrNull().orEmpty()

        val base = detailDto?.toDomain() ?: cached ?: return null
        val episodes = if (episodesDto.isNotEmpty()) {
            episodesDto.take(36).map { ep ->
                EpisodeItem(
                    number = ep.malId,
                    title = ep.title?.takeIf { it.isNotBlank() } ?: "Episode ${ep.malId}",
                    durationLabel = "24 mnt",
                    streamUrl = FeaturedAnimeSeed.streamForEpisode(base.id, ep.malId),
                    thumbnailUrl = base.posterUrl,
                    isFiller = ep.filler == true,
                    isNew = ep.malId == episodesDto.last().malId && base.isOngoing,
                )
            }
        } else {
            val count = base.totalEpisodes.coerceIn(1, 12)
            (1..count).map { ep ->
                EpisodeItem(
                    number = ep,
                    title = "Episode $ep",
                    durationLabel = "24 mnt",
                    streamUrl = FeaturedAnimeSeed.streamForEpisode(base.id, ep),
                    thumbnailUrl = base.posterUrl,
                    isNew = ep == count && base.isOngoing,
                )
            }
        }

        val fullItem = base.copy(episodes = episodes)
        memoryCatalog[fullItem.id] = fullItem
        return fullItem
    }

    fun getCachedAnimeSnapshot(animeId: Int): AnimeItem? = memoryCatalog[animeId]

    fun getRecommendations(excludeId: Int): List<AnimeItem> {
        return memoryCatalog.values
            .filter { it.id != excludeId }
            .sortedByDescending { it.score }
            .take(8)
    }

    suspend fun toggleWatchlist(anime: AnimeItem, status: WatchStatus?) {
        if (status == null) {
            dao.removeFromWatchlist(anime.id)
        } else {
            dao.upsertWatchlist(
                WatchlistEntity(
                    animeId = anime.id,
                    title = anime.title,
                    posterUrl = anime.posterUrl,
                    localPosterKey = FeaturedAnimeSeed.posterKeyForId(anime.id),
                    score = anime.score,
                    year = anime.year,
                    type = anime.type,
                    totalEpisodes = anime.totalEpisodes,
                    statusKey = status.key,
                    addedAt = System.currentTimeMillis(),
                )
            )
        }
    }

    suspend fun removeWatchlistById(animeId: Int) {
        dao.removeFromWatchlist(animeId)
    }

    suspend fun getHistoryForAnime(animeId: Int): WatchHistoryEntity? {
        return dao.getHistoryForAnime(animeId)
    }

    suspend fun saveWatchProgress(
        animeId: Int,
        title: String,
        posterUrl: String?,
        episodeNumber: Int,
        episodeTitle: String,
        streamUrl: String,
        positionMs: Long,
        durationMs: Long,
    ) {
        if (positionMs < 1_000L && durationMs <= 0L) return
        dao.upsertHistory(
            WatchHistoryEntity(
                animeId = animeId,
                title = title,
                posterUrl = posterUrl,
                localPosterKey = FeaturedAnimeSeed.posterKeyForId(animeId),
                episodeNumber = episodeNumber,
                episodeTitle = episodeTitle,
                streamUrl = streamUrl,
                positionMs = positionMs.coerceAtLeast(0L),
                durationMs = durationMs.coerceAtLeast(1L),
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun deleteHistoryItem(animeId: Int) = dao.deleteHistoryItem(animeId)
    suspend fun clearHistory() = dao.clearHistory()
    suspend fun clearCache() = dao.clearAnimeCache()

    suspend fun setAutoNext(enabled: Boolean) = settingsStore.setAutoNext(enabled)
    suspend fun setShowSubtitles(enabled: Boolean) = settingsStore.setShowSubtitles(enabled)
    suspend fun setDefaultQuality(quality: PlayerQuality) = settingsStore.setDefaultQuality(quality)
    suspend fun setSkipIntroSeconds(seconds: Int) = settingsStore.setSkipIntroSeconds(seconds)
    suspend fun setAmoledBlack(enabled: Boolean) = settingsStore.setAmoledBlack(enabled)
    suspend fun setDarkTheme(enabled: Boolean) = settingsStore.setDarkTheme(enabled)

    val recentSearchesFlow: Flow<List<String>> = settingsStore.recentSearchesFlow
    suspend fun addRecentSearch(query: String) = settingsStore.addRecentSearch(query)
    suspend fun removeRecentSearch(query: String) = settingsStore.removeRecentSearch(query)
    suspend fun clearRecentSearches() = settingsStore.clearRecentSearches()

    // Admin authentication & local video uploads
    val hasAdminCredentialFlow: Flow<Boolean> = settingsStore.hasAdminCredentialFlow
    val uploadedVideosFlow: Flow<List<UploadedVideoEntity>> = dao.observeUploadedVideos()

    suspend fun setupAdminCredential(secret: String) = settingsStore.saveAdminCredential(secret)
    suspend fun verifyAdminCredential(secret: String): Boolean = settingsStore.verifyAdminCredential(secret)

    suspend fun saveUploadedVideo(video: UploadedVideoEntity): Long = dao.upsertUploadedVideo(video)
    suspend fun deleteUploadedVideo(id: Int) = dao.deleteUploadedVideo(id)
    suspend fun getUploadedVideoById(id: Int): UploadedVideoEntity? = dao.getUploadedVideoById(id)

    private fun JikanAnimeDto.toDomain(): AnimeItem {
        val poster = images?.jpg?.largeImageUrl ?: images?.jpg?.imageUrl
        val totalEps = episodes ?: if (airing == true) 12 else 1
        val translatedGenres = genres.map { FeaturedAnimeSeed.translateGenreToId(it.name) }
            .ifEmpty { listOf("Anime") }
        val defaultStream = FeaturedAnimeSeed.streamForEpisode(malId, 1)
        return AnimeItem(
            id = malId,
            title = title,
            japaneseTitle = titleJapanese.orEmpty(),
            synopsis = synopsis?.replace("[Written by MAL Rewrite]", "")?.trim()
                ?.ifBlank { "Sinopsis belum tersedia untuk judul ini." }
                ?: "Sinopsis belum tersedia untuk judul ini.",
            score = score ?: 0.0,
            year = year ?: 2025,
            status = FeaturedAnimeSeed.translateStatusToId(status),
            type = type ?: "TV",
            totalEpisodes = totalEps,
            studio = studios.firstOrNull()?.name ?: "Studio Jepang",
            genres = translatedGenres,
            posterUrl = poster,
            bannerUrl = poster,
            ageRating = rating?.substringBefore(" ") ?: "PG-13",
            isOngoing = airing == true || status?.contains("Currently", ignoreCase = true) == true,
            defaultStreamUrl = defaultStream,
        )
    }

    private fun AnimeItem.toCacheEntity(category: String): CachedAnimeEntity = CachedAnimeEntity(
        id = id,
        category = category,
        title = title,
        japaneseTitle = japaneseTitle,
        synopsis = synopsis,
        score = score,
        year = year,
        status = status,
        type = type,
        totalEpisodes = totalEpisodes,
        studio = studio,
        genresCsv = genres.joinToString(","),
        posterUrl = posterUrl,
        bannerUrl = bannerUrl,
        isOngoing = isOngoing,
    )

    private fun CachedAnimeEntity.toDomain(): AnimeItem = AnimeItem(
        id = id,
        title = title,
        japaneseTitle = japaneseTitle,
        synopsis = synopsis,
        score = score,
        year = year,
        status = status,
        type = type,
        totalEpisodes = totalEpisodes,
        studio = studio,
        genres = genresCsv.split(",").filter { it.isNotBlank() }.ifEmpty { listOf("Anime") },
        posterUrl = posterUrl,
        bannerUrl = bannerUrl,
        isOngoing = isOngoing,
        defaultStreamUrl = FeaturedAnimeSeed.streamForEpisode(id, 1),
    )
}
