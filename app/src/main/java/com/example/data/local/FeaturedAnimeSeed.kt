package com.example.data.local

import com.example.R
import com.example.data.model.AnimeItem
import com.example.data.model.EpisodeItem
import com.example.data.model.SubtitleCue

object FeaturedAnimeSeed {
    // Publicly accessible open-licensed animation streams (Google Sample Video CDN / Blender Foundation)
    private val SAMPLE_STREAMS = listOf(
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
    )

    fun streamForEpisode(animeId: Int, episodeNumber: Int): String {
        val index = (animeId + episodeNumber) % SAMPLE_STREAMS.size
        return SAMPLE_STREAMS[index.coerceAtLeast(0)]
    }

    fun posterResForKey(key: String?): Int? = when (key) {
        "hero" -> R.drawable.img_hero_anime
        "chronos" -> R.drawable.img_poster_chronos
        "starlight" -> R.drawable.img_poster_starlight
        else -> null
    }

    fun posterKeyForId(id: Int): String? = when (id) {
        900001 -> "hero"
        900002 -> "chronos"
        900003 -> "starlight"
        else -> null
    }

    // Default Indonesian subtitle overlay cues so users can test Sub Indo CC immediately
    fun sampleIndonesianSubtitles(episodeTitle: String): List<SubtitleCue> = listOf(
        SubtitleCue(0, 6_000, "KiroAnime mempersembahkan • $episodeTitle"),
        SubtitleCue(6_500, 12_500, "Di bawah langit malam Tokyo, ribuan lentera perlahan naik."),
        SubtitleCue(13_000, 19_000, "“Apakah kau juga bisa mendengar gema suara itu?”"),
        SubtitleCue(19_500, 26_000, "Ketika batas antara dua dunia mulai memudar di tengah hujan..."),
        SubtitleCue(26_500, 33_500, "Perjalanan yang seharusnya berakhir kini justru baru dimulai."),
        SubtitleCue(34_000, 41_000, "“Jangan menoleh ke belakang. Cahaya itu memanggil nama kita.”"),
        SubtitleCue(42_000, 49_000, "Angin dingin berembus melewati gerbang torii merah yang sunyi."),
        SubtitleCue(50_000, 58_000, "“Kalau takdir menulisnya berbeda, kita akan mengubahnya malam ini.”"),
        SubtitleCue(60_000, 69_000, "♪ Lagu Pembuka — Gema Lentera Senja (Sub Indo) ♪"),
        SubtitleCue(85_000, 93_000, "Babak I: Pertemuan di Bawah Awan Bintang"),
        SubtitleCue(94_000, 102_000, "“Sinyal dari menara orbital terputus tiga menit yang lalu.”"),
        SubtitleCue(103_000, 112_000, "“Bersiaplah. Kita tidak punya banyak waktu lagi sebelum fajar.”"),
    )

    val featuredOriginals: List<AnimeItem> = listOf(
        AnimeItem(
            id = 900001,
            title = "Lentera Malam Tokyo",
            japaneseTitle = "東京の灯火",
            synopsis = "Saat hujan musim gugur turun di Shinjuku, ribuan lentera arwah muncul di atas menara kota. Seorang siswi dan kucing hitam misterius menemukan pintu menuju kenangan yang hilang.",
            score = 9.1,
            year = 2026,
            status = "Sedang Tayang",
            type = "ONA",
            totalEpisodes = 12,
            studio = "Kiro Studio",
            genres = listOf("Fantasi", "Misteri", "Drama"),
            localPosterRes = R.drawable.img_hero_anime,
            localBannerRes = R.drawable.img_hero_anime,
            ageRating = "PG-13",
            isFeatured = true,
            isOngoing = true,
            defaultStreamUrl = SAMPLE_STREAMS[0],
            episodes = (1..12).map { ep ->
                EpisodeItem(
                    number = ep,
                    title = listOf(
                        "Hujan Pertama di Shinjuku",
                        "Lentera yang Tidak Padam",
                        "Kucing di Persimpangan",
                        "Pesan di Balik Kabut",
                        "Stasiun Tanpa Nama",
                        "Gema Jam Tengah Malam",
                        "Bayangan Menara Merah",
                        "Janji Sebelum Musim Dingin",
                        "Retakan di Langit Biru",
                        "Cahaya Seribu Harapan",
                        "Gerbang Kenangan",
                        "Fajar Setelah Badai",
                    )[ep - 1],
                    durationLabel = "24 mnt",
                    streamUrl = streamForEpisode(900001, ep),
                    localThumbRes = R.drawable.img_hero_anime,
                    isNew = ep >= 11,
                )
            },
        ),
        AnimeItem(
            id = 900002,
            title = "Gerbang Torii Merah",
            japaneseTitle = "朱の鳥居",
            synopsis = "Di sebuah desa pegunungan yang selalu diselimuti hujan perak, seorang pendekar muda menjaga gerbang kuno yang menahan roh bayangan agar tidak memasuki dunia manusia.",
            score = 8.9,
            year = 2026,
            status = "Sedang Tayang",
            type = "TV",
            totalEpisodes = 10,
            studio = "Kaze Pictures",
            genres = listOf("Aksi", "Fantasi", "Petualangan"),
            localPosterRes = R.drawable.img_poster_chronos,
            localBannerRes = R.drawable.img_poster_chronos,
            ageRating = "R-17",
            isOngoing = true,
            defaultStreamUrl = SAMPLE_STREAMS[1],
            episodes = (1..10).map { ep ->
                EpisodeItem(
                    number = ep,
                    title = "Bilah Kabut • Bagian $ep",
                    durationLabel = "23 mnt",
                    streamUrl = streamForEpisode(900002, ep),
                    localThumbRes = R.drawable.img_poster_chronos,
                    isNew = ep == 10,
                )
            },
        ),
        AnimeItem(
            id = 900003,
            title = "Navigator Langit Orbital",
            japaneseTitle = "軌道の航海者",
            synopsis = "Di atas lautan awan emas, seorang navigator muda menemukan peta bintang kuno yang menghubungkan cincin kota terapung yang terpisah selama ratusan tahun.",
            score = 8.7,
            year = 2025,
            status = "Tamat",
            type = "Movie",
            totalEpisodes = 4,
            studio = "Aether Animation",
            genres = listOf("Sci-Fi", "Petualangan", "Drama"),
            localPosterRes = R.drawable.img_poster_starlight,
            localBannerRes = R.drawable.img_poster_starlight,
            ageRating = "PG-13",
            isOngoing = false,
            defaultStreamUrl = SAMPLE_STREAMS[2],
            episodes = (1..4).map { ep ->
                EpisodeItem(
                    number = ep,
                    title = "Babak $ep • Cincin Cakrawala",
                    durationLabel = "26 mnt",
                    streamUrl = streamForEpisode(900003, ep),
                    localThumbRes = R.drawable.img_poster_starlight,
                )
            },
        ),
    )

    fun translateGenreToId(genre: String): String = when (genre.lowercase()) {
        "action" -> "Aksi"
        "adventure" -> "Petualangan"
        "comedy" -> "Komedi"
        "drama" -> "Drama"
        "fantasy" -> "Fantasi"
        "mystery" -> "Misteri"
        "romance" -> "Romansa"
        "sci-fi" -> "Sci-Fi"
        "slice of life" -> "Keseharian"
        "sports" -> "Olahraga"
        "supernatural" -> "Supranatural"
        "suspense" -> "Tegang"
        "horror" -> "Horor"
        "mecha" -> "Mecha"
        "music" -> "Musik"
        else -> genre
    }

    fun translateStatusToId(status: String?): String = when {
        status == null -> "Rilis"
        status.contains("Currently Airing", ignoreCase = true) -> "Sedang Tayang"
        status.contains("Finished Airing", ignoreCase = true) -> "Tamat"
        status.contains("Not yet aired", ignoreCase = true) -> "Segera Hadir"
        else -> status
    }
}
