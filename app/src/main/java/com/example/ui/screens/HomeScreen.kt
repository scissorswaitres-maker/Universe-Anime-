package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.FeaturedAnimeSeed
import com.example.data.model.WatchStatus
import com.example.ui.components.AnimePosterCard
import com.example.ui.components.ContinueWatchingCard
import com.example.ui.components.HeroBannerCard
import com.example.ui.components.RankedAnimeCard
import com.example.ui.components.ReleaseScheduleSection
import com.example.ui.components.SectionHeader
import com.example.ui.components.ShimmerBox
import com.example.ui.theme.CyanGlow
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import java.util.Calendar

private val SCHEDULE_DAYS = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")

private data class QuickCategory(
    val label: String,
    val genre: String = "Semua",
    val type: String = "Semua",
)

private val QUICK_CATEGORIES = listOf(
    QuickCategory("Ongoing", type = "Sedang Tayang"),
    QuickCategory("Film", type = "Film"),
    QuickCategory("Aksi", genre = "Aksi"),
    QuickCategory("Fantasi", genre = "Fantasi"),
    QuickCategory("Sci-Fi", genre = "Sci-Fi"),
    QuickCategory("Petualangan", genre = "Petualangan"),
    QuickCategory("Drama", genre = "Drama"),
    QuickCategory("Misteri", genre = "Misteri"),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onAnimeClick: (Int) -> Unit,
    onPlayClick: (Int, Int) -> Unit,
    onNavigateExplore: () -> Unit,
    onQuickCategoryClick: (genre: String, type: String) -> Unit,
    onOpenLocalVideo: () -> Unit,
    onPlayUploadedVideo: (uri: String, title: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val history by viewModel.watchHistory.collectAsStateWithLifecycle()
    val watchlist by viewModel.watchlist.collectAsStateWithLifecycle()
    val uploadedVideos by viewModel.uploadedVideos.collectAsStateWithLifecycle()

    val heroSlides = remember(homeState.featuredAnime, homeState.trending) {
        FeaturedAnimeSeed.featuredOriginals.ifEmpty {
            listOfNotNull(homeState.featuredAnime)
        }
    }
    val pagerState = rememberPagerState(pageCount = { heroSlides.size.coerceAtLeast(1) })

    // Auto-scroll featured carousel gently every 6 seconds
    LaunchedEffect(heroSlides.size) {
        if (heroSlides.size > 1) {
            while (true) {
                delay(6000L)
                val next = (pagerState.currentPage + 1) % heroSlides.size
                pagerState.animateScrollToPage(next)
            }
        }
    }

    // Default selected schedule day = today (Mon=0 .. Sun=6)
    val todayIndex = remember {
        when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            else -> 6
        }
    }
    var selectedDayIndex by remember { mutableIntStateOf(todayIndex) }

    PullToRefreshBox(
        isRefreshing = homeState.isLoading,
        onRefresh = { viewModel.refreshHome() },
        modifier = modifier.fillMaxSize(),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                // Swipeable Hero Banner Carousel
                item {
                    if (heroSlides.isNotEmpty()) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier.fillMaxWidth(),
                            ) { page ->
                                val slide = heroSlides[page]
                                val isBookmarked = watchlist.any { it.animeId == slide.id }
                                HeroBannerCard(
                                    anime = slide,
                                    isBookmarked = isBookmarked,
                                    onWatchClick = { onPlayClick(slide.id, 1) },
                                    onBookmarkClick = {
                                        viewModel.setWatchStatus(
                                            slide,
                                            if (isBookmarked) null else WatchStatus.PLAN_TO_WATCH,
                                        )
                                    },
                                    onDetailClick = { onAnimeClick(slide.id) },
                                )
                            }

                            // Carousel page indicator dots
                            if (heroSlides.size > 1) {
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(end = 20.dp, bottom = 26.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    repeat(heroSlides.size) { index ->
                                        val active = pagerState.currentPage == index
                                        Box(
                                            modifier = Modifier
                                                .animateContentSize()
                                                .height(6.dp)
                                                .width(if (active) 20.dp else 6.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (active) MaterialTheme.colorScheme.primary
                                                    else Color.White.copy(alpha = 0.45f)
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        ShimmerBox(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(300.dp)
                                .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)),
                        )
                    }
                }

                // Quick Category Shortcut Pills
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(QUICK_CATEGORIES) { cat ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier
                                    .clickable { onQuickCategoryClick(cat.genre, cat.type) }
                                    .testTag("home_cat_${cat.label.lowercase()}"),
                            ) {
                                Text(
                                    text = cat.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }
                }

                // Offline banner
                if (homeState.errorMessage != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = homeState.errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(onClick = { viewModel.refreshHome() }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Muat ulang",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }

                // Continue Watching rail (Room)
                if (history.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionHeader(title = "Lanjutkan Menonton")
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(history, key = { it.animeId }) { entry ->
                                    ContinueWatchingCard(
                                        item = entry,
                                        onClick = { onPlayClick(entry.animeId, entry.episodeNumber) },
                                    )
                                }
                            }
                        }
                    }
                }

                // Admin uploaded anime videos rail
                if (uploadedVideos.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionHeader(title = "Upload Admin • Baru")
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(uploadedVideos, key = { "admin_${it.id}" }) { vid ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = androidx.compose.foundation.BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                        ),
                                        modifier = Modifier
                                            .width(142.dp)
                                            .clickable {
                                                onPlayUploadedVideo(vid.videoUri, "${vid.title} - Ep ${vid.episodeNumber}")
                                            },
                                    ) {
                                        Column {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(176.dp)
                                                    .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                com.example.ui.components.AnimeArtwork(
                                                    imageUrl = vid.posterUri,
                                                    localRes = null,
                                                    contentDescription = vid.title,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier
                                                        .align(Alignment.TopStart)
                                                        .padding(6.dp),
                                                ) {
                                                    Text(
                                                        text = "ADMIN",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color.White,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text(
                                                    text = vid.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                )
                                                Text(
                                                    text = "Ep ${vid.episodeNumber} • ${vid.genre}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = CyanGlow,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick local video player shortcut card
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .clickable(onClick = onOpenLocalVideo)
                            .testTag("home_local_video_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FolderOpen,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Putar Video Anime Lokal",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Pilih file MP4/MKV dari galeri atau unduhan HP",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.PlayCircle,
                                contentDescription = "Buka pemutar lokal",
                                tint = CyanGlow,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                }

                // Top 10 Populer Hari Ini (Ranked stylized numbers)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Top 10 Populer",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "Semua",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onNavigateExplore)
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                            )
                        }
                        if (homeState.isLoading && homeState.trending.isEmpty()) {
                            PosterShimmerRow()
                        } else {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                itemsIndexed(
                                    homeState.trending.take(10),
                                    key = { _, item -> "top_${item.id}" },
                                ) { index, anime ->
                                    RankedAnimeCard(
                                        rank = index + 1,
                                        anime = anime,
                                        onClick = { onAnimeClick(anime.id) },
                                    )
                                }
                            }
                        }
                    }
                }

                // Interactive Release Schedule Section (Sen-Min)
                item {
                    ReleaseScheduleSection(
                        days = SCHEDULE_DAYS,
                        selectedDayIndex = selectedDayIndex,
                        onSelectDay = { selectedDayIndex = it },
                        animeList = homeState.ongoing.ifEmpty { homeState.trending },
                        onAnimeClick = onAnimeClick,
                    )
                }

                // Ongoing rail
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeader(
                            title = "Sedang Tayang",
                            actionLabel = "Lihat Semua",
                            onActionClick = { onQuickCategoryClick("Semua", "Sedang Tayang") },
                        )
                        if (homeState.isLoading && homeState.ongoing.isEmpty()) {
                            PosterShimmerRow()
                        } else {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(homeState.ongoing, key = { "ongoing_${it.id}" }) { anime ->
                                    AnimePosterCard(
                                        anime = anime,
                                        onClick = { onAnimeClick(anime.id) },
                                    )
                                }
                            }
                        }
                    }
                }

                // Movies rail
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Movie,
                                contentDescription = null,
                                tint = CyanGlow,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = "Film Anime Pilihan",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "Lihat",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onQuickCategoryClick("Semua", "Film") }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                            )
                        }
                        if (homeState.isLoading && homeState.movies.isEmpty()) {
                            PosterShimmerRow()
                        } else {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(homeState.movies, key = { "movie_${it.id}" }) { anime ->
                                    AnimePosterCard(
                                        anime = anime,
                                        onClick = { onAnimeClick(anime.id) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Translucent floating brand bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black.copy(alpha = 0.48f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "KiroAnime",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "HD",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanGlow,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.52f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                ) {
                    IconButton(
                        onClick = onNavigateExplore,
                        modifier = Modifier.testTag("home_search_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Cari anime",
                            tint = Color.White,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PosterShimmerRow() {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(4) {
            Column(modifier = Modifier.width(136.dp)) {
                ShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(14.dp)),
                )
                Spacer(Modifier.height(8.dp))
                ShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(4.dp)),
                )
            }
        }
    }
}
