package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

data class JikanListResponse<T>(
    val data: List<T> = emptyList(),
)

data class JikanSingleResponse<T>(
    val data: T? = null,
)

data class JikanImageJpg(
    @Json(name = "image_url") val imageUrl: String? = null,
    @Json(name = "large_image_url") val largeImageUrl: String? = null,
)

data class JikanImages(
    val jpg: JikanImageJpg? = null,
)

data class JikanGenre(
    @Json(name = "mal_id") val malId: Int = 0,
    val name: String = "",
)

data class JikanStudio(
    @Json(name = "mal_id") val malId: Int = 0,
    val name: String = "",
)

data class JikanTrailer(
    @Json(name = "youtube_id") val youtubeId: String? = null,
    val url: String? = null,
)

data class JikanAnimeDto(
    @Json(name = "mal_id") val malId: Int,
    val title: String,
    @Json(name = "title_japanese") val titleJapanese: String? = null,
    val synopsis: String? = null,
    val score: Double? = null,
    val year: Int? = null,
    val status: String? = null,
    val type: String? = null,
    val episodes: Int? = null,
    val rating: String? = null,
    val airing: Boolean? = null,
    val images: JikanImages? = null,
    val genres: List<JikanGenre> = emptyList(),
    val studios: List<JikanStudio> = emptyList(),
    val trailer: JikanTrailer? = null,
)

data class JikanEpisodeDto(
    @Json(name = "mal_id") val malId: Int,
    val title: String? = null,
    val filler: Boolean? = null,
    val recap: Boolean? = null,
    val aired: String? = null,
)

interface JikanApiService {
    @GET("top/anime")
    suspend fun getTopAnime(
        @Query("filter") filter: String = "bypopularity",
        @Query("limit") limit: Int = 18,
        @Query("sfw") sfw: Boolean = true,
    ): JikanListResponse<JikanAnimeDto>

    @GET("seasons/now")
    suspend fun getSeasonalAnime(
        @Query("limit") limit: Int = 18,
        @Query("sfw") sfw: Boolean = true,
    ): JikanListResponse<JikanAnimeDto>

    @GET("top/anime")
    suspend fun getTopMovies(
        @Query("type") type: String = "movie",
        @Query("limit") limit: Int = 15,
        @Query("sfw") sfw: Boolean = true,
    ): JikanListResponse<JikanAnimeDto>

    @GET("anime")
    suspend fun searchAnime(
        @Query("q") query: String? = null,
        @Query("genres") genres: String? = null,
        @Query("limit") limit: Int = 24,
        @Query("sfw") sfw: Boolean = true,
        @Query("order_by") orderBy: String = "popularity",
    ): JikanListResponse<JikanAnimeDto>

    @GET("anime/{id}/full")
    suspend fun getAnimeDetail(
        @Path("id") id: Int,
    ): JikanSingleResponse<JikanAnimeDto>

    @GET("anime/{id}/episodes")
    suspend fun getAnimeEpisodes(
        @Path("id") id: Int,
        @Query("page") page: Int = 1,
    ): JikanListResponse<JikanEpisodeDto>

    companion object {
        private const val BASE_URL = "https://api.jikan.moe/v4/"

        fun create(): JikanApiService {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            val client = OkHttpClient.Builder()
                .connectTimeout(12, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .addInterceptor(logging)
                .build()

            val moshi = Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(JikanApiService::class.java)
        }
    }
}
