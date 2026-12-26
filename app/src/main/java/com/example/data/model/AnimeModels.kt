package com.example.data.model

import androidx.annotation.DrawableRes

enum class WatchStatus(val key: String, val labelId: String) {
    WATCHING("watching", "Sedang Ditonton"),
    PLAN_TO_WATCH("plan", "Ingin Ditonton"),
    COMPLETED("completed", "Selesai");

    companion object {
        fun fromKey(key: String?): WatchStatus? = entries.find { it.key == key }
    }
}

enum class PlayerQuality(val label: String, val badge: String) {
    AUTO("Otomatis", "AUTO"),
    FHD_1080("1080p Full HD", "1080p"),
    HD_720("720p HD", "720p"),
    SD_480("480p Hemat Kuota", "480p"),
}

data class SubtitleCue(
    val startMs: Long,
    val endMs: Long,
    val text: String,
)

data class EpisodeItem(
    val number: Int,
    val title: String,
    val durationLabel: String,
    val streamUrl: String,
    val thumbnailUrl: String? = null,
    @DrawableRes val localThumbRes: Int? = null,
    val isFiller: Boolean = false,
    val isNew: Boolean = false,
    val description: String = "",
)

data class AnimeItem(
    val id: Int,
    val title: String,
    val japaneseTitle: String = "",
    val synopsis: String,
    val score: Double,
    val year: Int,
    val status: String,
    val type: String, // "TV", "Movie", "ONA"
    val totalEpisodes: Int,
    val studio: String,
    val genres: List<String>,
    val posterUrl: String? = null,
    val bannerUrl: String? = null,
    @DrawableRes val localPosterRes: Int? = null,
    @DrawableRes val localBannerRes: Int? = null,
    val ageRating: String = "PG-13",
    val isFeatured: Boolean = false,
    val isOngoing: Boolean = false,
    val defaultStreamUrl: String,
    val episodes: List<EpisodeItem> = emptyList(),
)

data class UserSettings(
    val autoNextEpisode: Boolean = true,
    val showSubtitles: Boolean = true,
    val defaultQuality: PlayerQuality = PlayerQuality.HD_720,
    val skipIntroSeconds: Int = 85,
    val amoledBlack: Boolean = false,
    val darkTheme: Boolean = true,
)

data class HomeFeedState(
    val isLoading: Boolean = true,
    val isOfflineFallback: Boolean = false,
    val errorMessage: String? = null,
    val featuredAnime: AnimeItem? = null,
    val trending: List<AnimeItem> = emptyList(),
    val ongoing: List<AnimeItem> = emptyList(),
    val movies: List<AnimeItem> = emptyList(),
)

enum class ExploreSortOption(val labelId: String, val apiOrderBy: String) {
    POPULAR("Terpopuler", "popularity"),
    HIGHEST_SCORE("Rating Tertinggi", "score"),
    NEWEST("Terbaru", "start_date"),
    TITLE_AZ("Judul A–Z", "title"),
}

data class ExploreState(
    val query: String = "",
    val selectedGenre: String = "Semua",
    val selectedType: String = "Semua",
    val sortOption: ExploreSortOption = ExploreSortOption.POPULAR,
    val isListView: Boolean = false,
    val isLoading: Boolean = false,
    val results: List<AnimeItem> = emptyList(),
    val errorMessage: String? = null,
)
