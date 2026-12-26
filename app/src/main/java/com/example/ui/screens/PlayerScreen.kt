package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ClosedCaptionDisabled
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.local.FeaturedAnimeSeed
import com.example.data.model.AnimeItem
import com.example.data.model.EpisodeItem
import com.example.data.model.PlayerQuality
import com.example.data.model.WatchStatus
import com.example.ui.components.formatTimeMs
import com.example.ui.theme.CyanGlow
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    animeId: Int,
    initialEpisode: Int,
    localUri: String?,
    localTitle: String?,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenLocalVideo: () -> Unit,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    val isLocalMode = !localUri.isNullOrBlank()
    var anime by remember { mutableStateOf<AnimeItem?>(null) }
    var currentEpisodeNumber by remember { mutableIntStateOf(initialEpisode.coerceAtLeast(1)) }
    var isFullscreen by remember { mutableStateOf(false) }
    var isLocked by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    var showSubtitles by remember(settings.showSubtitles) { mutableStateOf(settings.showSubtitles) }
    var selectedQuality by remember(settings.defaultQuality) { mutableStateOf(settings.defaultQuality) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var isZoomFill by remember { mutableStateOf(false) }

    var showSpeedSheet by remember { mutableStateOf(false) }
    var showQualitySheet by remember { mutableStateOf(false) }

    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var isUserSeeking by remember { mutableStateOf(false) }
    var seekSliderMs by remember { mutableLongStateOf(0L) }

    val watchlistFlow = remember(animeId) {
        if (animeId > 0) viewModel.observeWatchlistItem(animeId) else null
    }
    val watchlistEntry = watchlistFlow?.collectAsStateWithLifecycle(initialValue = null)?.value

    // Load anime metadata when streaming catalog title
    LaunchedEffect(animeId) {
        if (!isLocalMode && animeId > 0) {
            anime = viewModel.getAnimeForPlayer(animeId)
        }
    }

    val currentEpisode: EpisodeItem? = remember(anime, currentEpisodeNumber) {
        val list = anime?.episodes.orEmpty()
        list.find { it.number == currentEpisodeNumber } ?: list.firstOrNull()
    }

    val activeTitle = if (isLocalMode) {
        localTitle?.ifBlank { "Video Anime Lokal" } ?: "Video Anime Lokal"
    } else {
        anime?.title ?: "Memuat Anime..."
    }

    val activeEpisodeTitle = if (isLocalMode) {
        "Penyimpanan Perangkat"
    } else {
        currentEpisode?.let { "Ep ${it.number} • ${it.title}" } ?: "Episode $currentEpisodeNumber"
    }

    val activeStreamUrl = remember(isLocalMode, localUri, currentEpisode, anime) {
        when {
            isLocalMode -> localUri.orEmpty()
            currentEpisode != null -> currentEpisode.streamUrl
            anime != null -> anime!!.defaultStreamUrl
            else -> FeaturedAnimeSeed.streamForEpisode(animeId.coerceAtLeast(1), currentEpisodeNumber)
        }
    }

    val subtitleCues = remember(activeEpisodeTitle, isLocalMode) {
        if (isLocalMode) emptyList() else FeaturedAnimeSeed.sampleIndonesianSubtitles(activeEpisodeTitle)
    }

    val activeSubtitleText = remember(positionMs, showSubtitles, subtitleCues) {
        if (!showSubtitles) null
        else subtitleCues.firstOrNull { positionMs in it.startMs..it.endMs }?.text
    }

    // Build ExoPlayer instance
    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = true
        }
    }

    // Persist progress helper
    fun persistCurrentProgress() {
        if (!isLocalMode && animeId > 0) {
            val cur = exoPlayer.currentPosition
            val dur = exoPlayer.duration.coerceAtLeast(0L)
            if (cur > 1_000L) {
                viewModel.saveProgress(
                    animeId = animeId,
                    title = activeTitle,
                    posterUrl = anime?.posterUrl,
                    episodeNumber = currentEpisodeNumber,
                    episodeTitle = currentEpisode?.title ?: "Episode $currentEpisodeNumber",
                    streamUrl = activeStreamUrl,
                    positionMs = cur,
                    durationMs = dur,
                )
            }
        }
    }

    // Load media item when URL changes
    LaunchedEffect(activeStreamUrl, anime?.id, currentEpisodeNumber) {
        if (activeStreamUrl.isBlank()) return@LaunchedEffect
        errorMessage = null
        isBuffering = true
        val mediaUri = if (isLocalMode) Uri.parse(activeStreamUrl) else Uri.parse(activeStreamUrl)
        val resumeMs = if (!isLocalMode && animeId > 0) {
            viewModel.getSavedPositionMs(animeId, currentEpisodeNumber)
        } else {
            0L
        }
        exoPlayer.setMediaItem(MediaItem.fromUri(mediaUri))
        exoPlayer.prepare()
        if (resumeMs > 2_000L) {
            exoPlayer.seekTo(resumeMs)
        }
        exoPlayer.setPlaybackSpeed(playbackSpeed)
        exoPlayer.playWhenReady = true
    }

    // Listener for playback state & auto-next episode
    DisposableEffect(exoPlayer, settings.autoNextEpisode, anime, currentEpisodeNumber) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                    errorMessage = null
                }
                if (playbackState == Player.STATE_ENDED && !isLocalMode && settings.autoNextEpisode) {
                    val eps = anime?.episodes.orEmpty()
                    val nextEp = eps.firstOrNull { it.number == currentEpisodeNumber + 1 }
                    if (nextEp != null) {
                        currentEpisodeNumber = nextEp.number
                    }
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                errorMessage = "Video gagal diputar. Periksa koneksi internet Anda lalu coba lagi."
            }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener) }
    }

    // Lifecycle save & pause
    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    persistCurrentProgress()
                    exoPlayer.pause()
                }
                Lifecycle.Event.ON_STOP -> exoPlayer.pause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            persistCurrentProgress()
            exoPlayer.release()
            activity?.applyFullscreen(false)
        }
    }

    // Fullscreen system bar & orientation controller
    LaunchedEffect(isFullscreen) {
        activity?.applyFullscreen(isFullscreen)
    }

    // Position polling + periodic save
    LaunchedEffect(exoPlayer) {
        var tick = 0
        while (true) {
            if (!isUserSeeking) {
                positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                val dur = exoPlayer.duration
                if (dur > 0L) durationMs = dur
            }
            tick++
            if (tick % 12 == 0 && exoPlayer.isPlaying) {
                persistCurrentProgress()
            }
            delay(500L)
        }
    }

    // Auto-hide controls after 4 seconds while playing
    LaunchedEffect(controlsVisible, isPlaying, isLocked) {
        if (controlsVisible && isPlaying && !isLocked && !isUserSeeking) {
            delay(4000L)
            controlsVisible = false
        }
    }

    BackHandler {
        if (isFullscreen) {
            isFullscreen = false
        } else {
            persistCurrentProgress()
            onBack()
        }
    }

    val skipIntroSec = settings.skipIntroSeconds
    val showSkipIntro = !isLocalMode && positionMs in 2_000L..((skipIntroSec + 10) * 1000L)

    val playerBoxModifier = if (isFullscreen) {
        Modifier
            .fillMaxSize()
            .background(Color.Black)
    } else {
        Modifier
            .fillMaxWidth()
            .background(Color.Black)
            .statusBarsPadding()
            .aspectRatio(16f / 9f)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Box(
            modifier = playerBoxModifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                controlsVisible = !controlsVisible
            },
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        player = exoPlayer
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                    }
                },
                update = { view ->
                    view.resizeMode = if (isZoomFill) {
                        AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    } else {
                        AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )

            // Live Indonesian subtitle overlay
            if (!activeSubtitleText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.72f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(
                            bottom = if (controlsVisible) 88.dp else 18.dp,
                            start = 24.dp,
                            end = 24.dp,
                        ),
                ) {
                    Text(
                        text = activeSubtitleText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
            }

            // Buffering indicator
            if (isBuffering && errorMessage == null) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 3.dp,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(44.dp),
                )
            }

            // Error retry state
            if (errorMessage != null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.84f))
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(38.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            errorMessage = null
                            isBuffering = true
                            exoPlayer.prepare()
                            exoPlayer.play()
                        },
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("Coba Lagi")
                    }
                }
            }

            // Skip Intro floating pill
            androidx.compose.animation.AnimatedVisibility(
                visible = showSkipIntro && !isLocked && errorMessage == null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = if (controlsVisible) 82.dp else 18.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Black.copy(alpha = 0.78f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .clickable {
                            exoPlayer.seekTo((skipIntroSec * 1000L).coerceAtMost(durationMs))
                        }
                        .testTag("skip_intro_button"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = "Lewati Intro +${skipIntroSec}d",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.FastForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            // Locked overlay (shows only unlock button)
            if (isLocked && controlsVisible) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.72f),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 16.dp),
                ) {
                    IconButton(onClick = { isLocked = false }) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Buka kunci layar",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            // Full custom controls overlay
            androidx.compose.animation.AnimatedVisibility(
                visible = controlsVisible && !isLocked && errorMessage == null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.72f),
                                0.4f to Color.Black.copy(alpha = 0.25f),
                                0.65f to Color.Black.copy(alpha = 0.28f),
                                1.0f to Color.Black.copy(alpha = 0.85f),
                            )
                        )
                ) {
                    // Top bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = {
                                if (isFullscreen) isFullscreen = false else {
                                    persistCurrentProgress()
                                    onBack()
                                }
                            },
                            modifier = Modifier.testTag("player_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Kembali",
                                tint = Color.White,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = activeEpisodeTitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        // Quality badge pill
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .clickable { showQualitySheet = true },
                        ) {
                            Text(
                                text = selectedQuality.badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanGlow,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            )
                        }
                        IconButton(onClick = { showSubtitles = !showSubtitles }) {
                            Icon(
                                imageVector = if (showSubtitles) Icons.Rounded.ClosedCaption else Icons.Rounded.ClosedCaptionDisabled,
                                contentDescription = "Subtitle Indonesia",
                                tint = if (showSubtitles) CyanGlow else Color.White.copy(alpha = 0.7f),
                            )
                        }
                        IconButton(onClick = { isZoomFill = !isZoomFill }) {
                            Icon(
                                imageVector = Icons.Rounded.AspectRatio,
                                contentDescription = "Rasio layar",
                                tint = Color.White,
                            )
                        }
                        IconButton(onClick = { isLocked = true }) {
                            Icon(
                                imageVector = Icons.Rounded.LockOpen,
                                contentDescription = "Kunci layar",
                                tint = Color.White,
                            )
                        }
                    }

                    // Center playback transport buttons
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = {
                                exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .background(Color.Black.copy(alpha = 0.45f), CircleShape),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Replay10,
                                contentDescription = "Mundur 10 detik",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp),
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(62.dp)
                                .clickable {
                                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                }
                                .testTag("player_play_pause_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) "Jeda" else "Putar",
                                    tint = Color.White,
                                    modifier = Modifier.size(36.dp),
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                val target = (exoPlayer.currentPosition + 10_000L)
                                    .coerceAtMost(durationMs.coerceAtLeast(exoPlayer.currentPosition))
                                exoPlayer.seekTo(target)
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .background(Color.Black.copy(alpha = 0.45f), CircleShape),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Forward10,
                                contentDescription = "Maju 10 detik",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }

                    // Bottom scrub bar & quick controls
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        val sliderValue = if (isUserSeeking) seekSliderMs else positionMs
                        val maxDur = durationMs.coerceAtLeast(1L)
                        Slider(
                            value = (sliderValue.toFloat() / maxDur.toFloat()).coerceIn(0f, 1f),
                            onValueChange = { fraction ->
                                isUserSeeking = true
                                seekSliderMs = (fraction * maxDur).toLong()
                            },
                            onValueChangeFinished = {
                                exoPlayer.seekTo(seekSliderMs)
                                positionMs = seekSliderMs
                                isUserSeeking = false
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = Color.White.copy(alpha = 0.3f),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(26.dp),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${formatTimeMs(sliderValue)} / ${formatTimeMs(durationMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                            )
                            Spacer(Modifier.weight(1f))
                            // Speed button
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .clickable { showSpeedSheet = true }
                                    .padding(end = 2.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Speed,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "${playbackSpeed}x",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                    )
                                }
                            }
                            if (!isLocalMode && (anime?.episodes?.any { it.number == currentEpisodeNumber + 1 } == true)) {
                                IconButton(
                                    onClick = {
                                        persistCurrentProgress()
                                        currentEpisodeNumber += 1
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = "Episode berikutnya",
                                        tint = Color.White,
                                    )
                                }
                            }
                            IconButton(onClick = { isFullscreen = !isFullscreen }) {
                                Icon(
                                    imageVector = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                    contentDescription = if (isFullscreen) "Keluar layar penuh" else "Layar penuh",
                                    tint = Color.White,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Below-player info & Episode List in portrait mode
        if (!isFullscreen) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                            .padding(14.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = if (isLocalMode) {
                                        "Diputar langsung dari penyimpanan perangkat"
                                    } else {
                                        "${anime?.studio ?: "Kiro Studio"} • ${anime?.year ?: 2026} • Sub Indo ${selectedQuality.badge}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (!isLocalMode && anime != null) {
                                val saved = watchlistEntry != null
                                IconButton(
                                    onClick = {
                                        viewModel.setWatchStatus(
                                            anime!!,
                                            if (saved) null else WatchStatus.WATCHING,
                                        )
                                    },
                                ) {
                                    Icon(
                                        imageVector = if (saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                        contentDescription = "Simpan ke daftar tonton",
                                        tint = if (saved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { showSpeedSheet = true },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Icon(Icons.Rounded.Speed, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("${playbackSpeed}x", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = { showQualitySheet = true },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(selectedQuality.badge, style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = onOpenLocalVideo,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Icon(Icons.Rounded.FolderOpen, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Video Lokal", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                if (!isLocalMode) {
                    item {
                        Text(
                            text = "Daftar Episode (${anime?.episodes?.size ?: 0})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }

                    items(anime?.episodes.orEmpty(), key = { it.number }) { ep ->
                        val isCurrent = ep.number == currentEpisodeNumber
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isCurrent) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (!isCurrent) {
                                        persistCurrentProgress()
                                        currentEpisodeNumber = ep.number
                                    }
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isCurrent) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    modifier = Modifier.size(38.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = ep.number.toString(),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (isCurrent) Color.White else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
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
                                        text = if (ep.isNew) "${ep.durationLabel} • Baru Rilis" else ep.durationLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (ep.isNew) CyanGlow else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Putar episode ${ep.number}",
                                    tint = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Catatan: Pratinjau pemutaran menggunakan aliran video animasi terbuka berlisensi publik untuk demonstrasi pemutar ExoPlayer HD. Gunakan tombol \"Video Lokal\" untuk memutar berkas anime dari perangkat Anda.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
            }
        }
    }

    // Speed selector sheet
    if (showSpeedSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSpeedSheet = false },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
                Text("Kecepatan Putar", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                    val selected = playbackSpeed == speed
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                playbackSpeed = speed
                                exoPlayer.setPlaybackSpeed(speed)
                                showSpeedSheet = false
                            },
                    ) {
                        Text(
                            text = if (speed == 1.0f) "1.0x (Normal)" else "${speed}x",
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }

    // Quality selector sheet
    if (showQualitySheet) {
        ModalBottomSheet(
            onDismissRequest = { showQualitySheet = false },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
                Text("Kualitas Video", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                PlayerQuality.entries.forEach { quality ->
                    val selected = selectedQuality == quality
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedQuality = quality
                                viewModel.setDefaultQuality(quality)
                                showQualitySheet = false
                            },
                    ) {
                        Text(
                            text = quality.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }
}

private fun Context.findActivity(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

private fun Activity.applyFullscreen(enable: Boolean) {
    requestedOrientation = if (enable) {
        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    } else {
        ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }
    val controller = WindowCompat.getInsetsController(window, window.decorView)
    controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    if (enable) {
        controller.hide(WindowInsetsCompat.Type.systemBars())
    } else {
        controller.show(WindowInsetsCompat.Type.systemBars())
    }
}
