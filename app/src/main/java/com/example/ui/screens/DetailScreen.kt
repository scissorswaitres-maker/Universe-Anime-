package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.WatchStatus
import com.example.ui.components.AnimeArtwork
import com.example.ui.components.AnimePosterCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.formatTimeMs
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CyanGlow
import com.example.ui.viewmodel.DetailUiState
import com.example.ui.viewmodel.MainViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(
    animeId: Int,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onPlayEpisode: (Int, Int) -> Unit,
    onAnimeClick: (Int) -> Unit,
    onGenreClick: (String) -> Unit,
) {
    BackHandler(onBack = onBack)

    LaunchedEffect(animeId) {
        viewModel.loadDetail(animeId)
    }

    val context = LocalContext.current
    val state by viewModel.detailState.collectAsStateWithLifecycle()
    val watchlistEntry by remember(animeId) { viewModel.observeWatchlistItem(animeId) }
        .collectAsStateWithLifecycle(initialValue = null)

    var showStatusSheet by remember { mutableStateOf(false) }
    var expandSynopsis by remember { mutableStateOf(false) }
    var sortNewestFirst by remember { mutableStateOf(false) }
    var hideFiller by remember { mutableStateOf(false) }
    var selectedRangeIndex by remember { mutableIntStateOf(0) }

    when (val current = state) {
        DetailUiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }
        is DetailUiState.Error -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .statusBarsPadding(),
            ) {
                IconButton(onClick = onBack, modifier = Modifier.padding(8.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                }
                EmptyStateView(
                    title = "Gagal Memuat Detail",
                    subtitle = current.message,
                    actionLabel = "Coba Lagi",
                    onActionClick = { viewModel.loadDetail(animeId) },
                )
            }
        }
        is DetailUiState.Success -> {
            val anime = current.anime
            val currentStatus = WatchStatus.fromKey(watchlistEntry?.statusKey)
            val lastHistory = current.lastHistory
            val resumeEpisode = lastHistory?.episodeNumber ?: 1

            val filteredEpisodes = remember(anime.episodes, hideFiller, sortNewestFirst) {
                val base = if (hideFiller) anime.episodes.filterNot { it.isFiller } else anime.episodes
                if (sortNewestFirst) base.sortedByDescending { it.number } else base.sortedBy { it.number }
            }
            val episodeRanges = remember(filteredEpisodes) {
                if (filteredEpisodes.size <= 12) emptyList()
                else filteredEpisodes.chunked(12).map { chunk ->
                    val first = chunk.first().number
                    val last = chunk.last().number
                    "${minOf(first, last)}–${maxOf(first, last)}"
                }
            }
            val visibleEpisodes = remember(filteredEpisodes, episodeRanges, selectedRangeIndex) {
                if (episodeRanges.isEmpty()) filteredEpisodes
                else {
                    val safeIdx = selectedRangeIndex.coerceIn(0, episodeRanges.lastIndex)
                    filteredEpisodes.drop(safeIdx * 12).take(12)
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(bottom = 32.dp),
            ) {
                // Full-bleed backdrop header with Back + Share buttons
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 11f),
                    ) {
                        AnimeArtwork(
                            imageUrl = anime.bannerUrl ?: anime.posterUrl,
                            localRes = anime.localBannerRes ?: anime.localPosterRes,
                            contentDescription = anime.title,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to Color.Black.copy(alpha = 0.62f),
                                        0.38f to Color.Transparent,
                                        1.0f to MaterialTheme.colorScheme.background,
                                    )
                                )
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .align(Alignment.TopCenter),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.52f),
                            ) {
                                IconButton(
                                    onClick = onBack,
                                    modifier = Modifier.testTag("detail_back_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Kembali",
                                        tint = Color.White,
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.52f),
                            ) {
                                IconButton(
                                    onClick = {
                                        val shareText = buildString {
                                            append("Tonton ${anime.title} di KiroAnime!")
                                            if (anime.score > 0.0) {
                                                append(" ★ ${String.format(Locale.US, "%.1f", anime.score)}/10")
                                            }
                                            append("\n${anime.type} • ${anime.totalEpisodes} Ep • ${anime.year}")
                                            append("\n\n${anime.synopsis.take(180)}")
                                            if (anime.synopsis.length > 180) append("...")
                                        }
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Bagikan Anime"))
                                    },
                                    modifier = Modifier.testTag("detail_share_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = "Bagikan anime",
                                        tint = Color.White,
                                    )
                                }
                            }
                        }

                        // Compact poster overlay + title
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            AnimeArtwork(
                                imageUrl = anime.posterUrl,
                                localRes = anime.localPosterRes,
                                contentDescription = null,
                                modifier = Modifier
                                    .width(96.dp)
                                    .aspectRatio(3f / 4.2f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp)),
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                if (anime.score > 0.0) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = AmberGold,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "${String.format(Locale.US, "%.1f", anime.score)} / 10",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = AmberGold,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = anime.title,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (anime.japaneseTitle.isNotBlank()) {
                                    Text(
                                        text = anime.japaneseTitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                // CTAs, Continue progress bar, quick status pills, genres, synopsis, info card
                item {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onPlayEpisode(anime.id, resumeEpisode) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("detail_play_button"),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (lastHistory != null) "Lanjutkan Ep $resumeEpisode" else "Tonton Ep 1",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }

                            OutlinedButton(
                                onClick = { showStatusSheet = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("detail_watchlist_button"),
                            ) {
                                Icon(
                                    imageVector = if (currentStatus != null) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = "Simpan ke daftar tonton",
                                    tint = if (currentStatus != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(currentStatus?.labelId?.substringBefore(" ") ?: "Simpan")
                            }
                        }

                        // Resume watch progress bar
                        if (lastHistory != null) {
                            val progress = (lastHistory.positionMs.toFloat() / lastHistory.durationMs.coerceAtLeast(1L).toFloat())
                                .coerceIn(0f, 1f)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onPlayEpisode(anime.id, lastHistory.episodeNumber) },
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "Progres: Episode ${lastHistory.episodeNumber}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = "${formatTimeMs(lastHistory.positionMs)} / ${formatTimeMs(lastHistory.durationMs)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CyanGlow,
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(4.dp)),
                                    )
                                }
                            }
                        }

                        // Tappable Genres
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            anime.genres.forEach { genre ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.clickable { onGenreClick(genre) },
                                ) {
                                    Text(
                                        text = genre,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }

                        // Expandable Synopsis
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                                .clickable { expandSynopsis = !expandSynopsis }
                                .padding(14.dp),
                        ) {
                            Text(
                                text = "Sinopsis",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = anime.synopsis,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = if (expandSynopsis) Int.MAX_VALUE else 4,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (expandSynopsis) "Tampilkan lebih sedikit" else "Baca selengkapnya",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }

                        // Structured Info Anime Grid Card
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "Informasi Anime",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    InfoCell("Studio", anime.studio, Modifier.weight(1f))
                                    InfoCell("Status", anime.status, Modifier.weight(1f), if (anime.isOngoing) CyanGlow else null)
                                }
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    InfoCell("Format", anime.type, Modifier.weight(1f))
                                    InfoCell("Total Episode", "${anime.totalEpisodes} Episode", Modifier.weight(1f))
                                }
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    InfoCell("Tahun Rilis", anime.year.toString(), Modifier.weight(1f))
                                    InfoCell("Rating Usia", anime.ageRating, Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // Episode Controls Header (Sort + Hide Filler + Ranges)
                item {
                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Daftar Episode (${filteredEpisodes.size})",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (anime.episodes.any { it.isFiller }) {
                                    FilterChip(
                                        selected = hideFiller,
                                        onClick = {
                                            hideFiller = !hideFiller
                                            selectedRangeIndex = 0
                                        },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.FilterAlt, null, modifier = Modifier.size(16.dp))
                                        },
                                        label = { Text("Canon") },
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant,
                                    ),
                                    modifier = Modifier
                                        .clickable {
                                            sortNewestFirst = !sortNewestFirst
                                            selectedRangeIndex = 0
                                        }
                                        .testTag("detail_episode_sort"),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SwapVert,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (sortNewestFirst) "Terbaru" else "Terlama",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }

                        if (episodeRanges.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                itemsIndexed(episodeRanges) { idx, label ->
                                    FilterChip(
                                        selected = idx == selectedRangeIndex,
                                        onClick = { selectedRangeIndex = idx },
                                        label = { Text("Ep $label") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = Color.White,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }

                // Visible Episodes
                items(visibleEpisodes, key = { it.number }) { ep ->
                    val isLastWatched = lastHistory?.episodeNumber == ep.number
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isLastWatched) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isLastWatched) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 5.dp)
                            .clickable { onPlayEpisode(anime.id, ep.number) }
                            .testTag("episode_item_${ep.number}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isLastWatched) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.primaryContainer
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = ep.number.toString(),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isLastWatched) Color.White else MaterialTheme.colorScheme.primary,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ep.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = buildString {
                                        append(ep.durationLabel)
                                        append(" • Sub Indo")
                                        if (isLastWatched) append(" • LANJUT")
                                        else if (ep.isFiller) append(" • Filler")
                                        else if (ep.isNew) append(" • BARU")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isLastWatched) MaterialTheme.colorScheme.primary
                                    else if (ep.isNew) CyanGlow
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Putar episode ${ep.number}",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }

                // Recommendations
                if (current.recommendations.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "Rekomendasi Serupa",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(current.recommendations, key = { "rec_${it.id}" }) { rec ->
                                AnimePosterCard(
                                    anime = rec,
                                    onClick = { onAnimeClick(rec.id) },
                                )
                            }
                        }
                    }
                }
            }

            if (showStatusSheet) {
                ModalBottomSheet(
                    onDismissRequest = { showStatusSheet = false },
                    containerColor = MaterialTheme.colorScheme.surface,
                ) {
                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                        Text("Simpan ke Koleksi", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(10.dp))
                        WatchStatus.entries.forEach { st ->
                            val selected = currentStatus == st
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.setWatchStatus(anime, st)
                                        showStatusSheet = false
                                    },
                            ) {
                                Text(
                                    text = st.labelId,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                                )
                            }
                        }
                        if (currentStatus != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.Transparent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.setWatchStatus(anime, null)
                                        showStatusSheet = false
                                    },
                            ) {
                                Text(
                                    text = "Hapus dari Koleksi",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accent: Color? = null,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = accent ?: MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
