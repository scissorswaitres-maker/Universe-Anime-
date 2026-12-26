package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.MediaStorageHelper
import com.example.data.local.UploadedVideoEntity
import kotlinx.coroutines.launch
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.EmeraldOnline
import com.example.ui.viewmodel.MainViewModel

private val ADMIN_GENRES = listOf(
    "Aksi", "Fantasi", "Sci-Fi", "Petualangan", "Drama", "Misteri", "Komedi", "Romansa"
)

@Composable
fun AdminScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onPlayUploadedVideo: (uri: String, title: String) -> Unit,
) {
    BackHandler(onBack = onBack)

    val hasCredential by viewModel.hasAdminCredential.collectAsStateWithLifecycle()
    val isUnlocked by viewModel.isAdminUnlocked.collectAsStateWithLifecycle()
    val authError by viewModel.adminAuthError.collectAsStateWithLifecycle()
    val uploadedVideos by viewModel.uploadedVideos.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("admin_back_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Panel Admin",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = if (isUnlocked) "Sesi aktif • Khusus upload & kelola video" else "Akses dilindungi PIN Admin",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isUnlocked) EmeraldOnline else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (isUnlocked) {
                IconButton(
                    onClick = { viewModel.lockAdmin() },
                    modifier = Modifier.testTag("admin_lock_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Kunci Panel Admin",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        if (!isUnlocked) {
            AdminAuthGate(
                isFirstRunSetup = !hasCredential,
                errorMessage = authError,
                onClearError = { viewModel.clearAdminError() },
                onSetupSubmit = { pin, confirm -> viewModel.setupAdminCredential(pin, confirm) },
                onUnlockSubmit = { pin -> viewModel.unlockAdmin(pin) },
            )
        } else {
            AdminUploadStudio(
                uploadedVideos = uploadedVideos,
                viewModel = viewModel,
                onPlayUploadedVideo = onPlayUploadedVideo,
            )
        }
    }
}

@Composable
private fun AdminAuthGate(
    isFirstRunSetup: Boolean,
    errorMessage: String?,
    onClearError: () -> Unit,
    onSetupSubmit: (String, String) -> Unit,
    onUnlockSubmit: (String) -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(72.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.AdminPanelSettings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(38.dp),
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = if (isFirstRunSetup) "Buat PIN Admin Pertama" else "Masukkan PIN Admin",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (isFirstRunSetup) {
                "Atur PIN/kata sandi minimal 6 karakter untuk mengunci fitur upload video khusus Admin di perangkat ini."
            } else {
                "Hanya Admin yang dapat mengunggah, mengedit, atau menghapus video dari HP."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(22.dp))

        OutlinedTextField(
            value = pin,
            onValueChange = {
                pin = it
                onClearError()
            },
            label = { Text("PIN / Kata Sandi Admin") },
            singleLine = true,
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { showPassword = !showPassword }) {
                    Icon(
                        imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (showPassword) "Sembunyikan" else "Tampilkan",
                    )
                }
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_pin_input"),
        )

        if (isFirstRunSetup) {
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = confirmPin,
                onValueChange = {
                    confirmPin = it
                    onClearError()
                },
                label = { Text("Konfirmasi PIN / Kata Sandi") },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_pin_confirm_input"),
            )
        }

        if (!errorMessage.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Spacer(Modifier.height(18.dp))

        Button(
            onClick = {
                if (isFirstRunSetup) onSetupSubmit(pin, confirmPin) else onUnlockSubmit(pin)
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("admin_auth_submit_button"),
        ) {
            Text(if (isFirstRunSetup) "Simpan & Buka Panel Admin" else "Masuk sebagai Admin")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminUploadStudio(
    uploadedVideos: List<UploadedVideoEntity>,
    viewModel: MainViewModel,
    onPlayUploadedVideo: (uri: String, title: String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }

    // Upload form state
    var editingId by remember { mutableIntStateOf(0) }
    var title by remember { mutableStateOf("") }
    var episodeNumberText by remember { mutableStateOf("1") }
    var episodeTitle by remember { mutableStateOf("") }
    var synopsis by remember { mutableStateOf("") }
    var selectedGenre by remember { mutableStateOf("Aksi") }
    var yearText by remember { mutableStateOf("2026") }
    var status by remember { mutableStateOf("Sedang Tayang") }
    var pickedVideoUri by remember { mutableStateOf<String?>(null) }
    var pickedVideoName by remember { mutableStateOf<String?>(null) }
    var pickedPosterUri by remember { mutableStateOf<String?>(null) }
    var isSavingMedia by remember { mutableStateOf(false) }

    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var isFeedbackError by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<UploadedVideoEntity?>(null) }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            val displayName = context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { c -> if (c.moveToFirst()) c.getString(0) else null } ?: "Video terpilih"

            isSavingMedia = true
            feedbackMessage = "Menyiapkan video dari galeri..."
            isFeedbackError = false
            scope.launch {
                val res = MediaStorageHelper.persistPickedMedia(context, uri, isVideo = true)
                isSavingMedia = false
                res.onSuccess { savedUri ->
                    pickedVideoUri = savedUri.toString()
                    pickedVideoName = displayName
                    if (title.isBlank()) {
                        title = displayName.substringBeforeLast(".").take(60)
                    }
                    feedbackMessage = null
                }.onFailure { err ->
                    isFeedbackError = true
                    feedbackMessage = err.message ?: "Gagal membaca file video dari galeri."
                }
            }
        }
    }

    val posterPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                MediaStorageHelper.persistPickedMedia(context, uri, isVideo = false)
                    .onSuccess { savedUri -> pickedPosterUri = savedUri.toString() }
                    .onFailure { err ->
                        isFeedbackError = true
                        feedbackMessage = err.message ?: "Gagal memuat gambar poster."
                    }
            }
        }
    }

    fun resetForm() {
        editingId = 0
        title = ""
        episodeNumberText = "1"
        episodeTitle = ""
        synopsis = ""
        selectedGenre = "Aksi"
        yearText = "2026"
        status = "Sedang Tayang"
        pickedVideoUri = null
        pickedVideoName = null
        pickedPosterUri = null
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.primary,
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(if (editingId > 0) "Edit Video" else "Upload Video") },
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Kelola (${uploadedVideos.size})") },
            )
        }

        if (selectedTab == 0) {
            LazyColumn(
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                        ),
                    ) {
                        Text(
                            text = "Catatan: Video disimpan aman di perangkat ini dan langsung tampil pada rak \"Upload Admin\" di Beranda Anime. Untuk sinkronisasi antar HP melalui internet, diperlukan server penyimpanan video cloud.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                // Video Picker Card
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (pickedVideoUri != null) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (pickedVideoUri != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                videoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            }
                            .testTag("admin_pick_video_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (pickedVideoUri != null) Icons.Rounded.CheckCircle else Icons.Rounded.UploadFile,
                                contentDescription = null,
                                tint = if (pickedVideoUri != null) EmeraldOnline else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (pickedVideoUri != null) "Video Siap Diunggah" else "Pilih File Video dari HP",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = pickedVideoName ?: "Ketuk untuk memilih file MP4/MKV dari galeri",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Optional Poster Picker
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(64.dp)
                                .aspectRatio(3f / 4f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                                .clickable {
                                    posterPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (pickedPosterUri != null) {
                                AsyncImage(
                                    model = Uri.parse(pickedPosterUri),
                                    contentDescription = "Poster pilihan",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Image,
                                    contentDescription = "Pilih poster",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            OutlinedButton(
                                onClick = {
                                    posterPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Text(if (pickedPosterUri != null) "Ganti Poster" else "Pilih Poster (Opsional)")
                            }
                            Text(
                                text = "Rasio 3:4 direkomendasikan",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }

                // Form inputs
                item {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Judul Anime *") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_title_input"),
                    )
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = episodeNumberText,
                            onValueChange = { episodeNumberText = it.filter(Char::isDigit).take(4) },
                            label = { Text("No. Ep") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(0.35f),
                        )
                        OutlinedTextField(
                            value = yearText,
                            onValueChange = { yearText = it.filter(Char::isDigit).take(4) },
                            label = { Text("Tahun") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(0.35f),
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = episodeTitle,
                        onValueChange = { episodeTitle = it },
                        label = { Text("Judul Episode (Opsional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                item {
                    Text(
                        text = "Status Tayang",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Sedang Tayang", "Tamat").forEach { st ->
                            FilterChip(
                                selected = status == st,
                                onClick = { status = st },
                                label = { Text(st) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = Color.White,
                                ),
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = "Genre",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ADMIN_GENRES.forEach { genre ->
                            FilterChip(
                                selected = selectedGenre == genre,
                                onClick = { selectedGenre = genre },
                                label = { Text(genre) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                                ),
                            )
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = synopsis,
                        onValueChange = { synopsis = it },
                        label = { Text("Sinopsis Singkat") },
                        minLines = 3,
                        maxLines = 5,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (!feedbackMessage.isNullOrBlank()) {
                    item {
                        Text(
                            text = feedbackMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isFeedbackError) MaterialTheme.colorScheme.error else EmeraldOnline,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (editingId > 0) {
                            OutlinedButton(
                                onClick = {
                                    resetForm()
                                    feedbackMessage = null
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.height(50.dp),
                            ) {
                                Text("Batal")
                            }
                        }
                        Button(
                            enabled = !isSavingMedia,
                            onClick = {
                                val epNum = episodeNumberText.toIntOrNull() ?: 1
                                val yr = yearText.toIntOrNull() ?: 2026
                                viewModel.saveUploadedVideo(
                                    existingId = editingId,
                                    title = title,
                                    episodeNumber = epNum,
                                    episodeTitle = episodeTitle,
                                    synopsis = synopsis,
                                    genre = selectedGenre,
                                    year = yr,
                                    status = status,
                                    videoUri = pickedVideoUri.orEmpty(),
                                    posterUri = pickedPosterUri,
                                ) { res ->
                                    res.onSuccess {
                                        isFeedbackError = false
                                        feedbackMessage = if (editingId > 0) {
                                            "Perubahan video berhasil disimpan."
                                        } else {
                                            "Video berhasil diterbitkan ke Beranda Anime!"
                                        }
                                        resetForm()
                                    }.onFailure { err ->
                                        isFeedbackError = true
                                        feedbackMessage = err.message ?: "Gagal menyimpan video."
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("admin_publish_button"),
                        ) {
                            Text(if (editingId > 0) "Simpan Perubahan" else "Terbitkan ke Beranda")
                        }
                    }
                }
            }
        } else {
            if (uploadedVideos.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(28.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Belum ada video yang diunggah Admin.\nPilih tab Upload Video untuk menambahkan file dari HP.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(uploadedVideos, key = { it.id }) { item ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(62.dp)
                                        .aspectRatio(3f / 4f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (!item.posterUri.isNullOrBlank()) {
                                        AsyncImage(
                                            model = Uri.parse(item.posterUri),
                                            contentDescription = item.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "Ep ${item.episodeNumber} • ${item.genre} • ${item.year}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CyanGlow,
                                    )
                                    Text(
                                        text = item.status,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(
                                    onClick = { onPlayUploadedVideo(item.videoUri, "${item.title} - Ep ${item.episodeNumber}") },
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Putar ${item.title}",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        editingId = item.id
                                        title = item.title
                                        episodeNumberText = item.episodeNumber.toString()
                                        episodeTitle = item.episodeTitle
                                        synopsis = item.synopsis
                                        selectedGenre = item.genre
                                        yearText = item.year.toString()
                                        status = item.status
                                        pickedVideoUri = item.videoUri
                                        pickedVideoName = "Video tersimpan"
                                        pickedPosterUri = item.posterUri
                                        feedbackMessage = null
                                        selectedTab = 0
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Edit ${item.title}",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { deleteCandidate = item }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Hapus ${item.title}",
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    deleteCandidate?.let { victim ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Hapus Video?") },
            text = { Text("Hapus \"${victim.title}\" (Ep ${victim.episodeNumber}) dari koleksi Admin?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        MediaStorageHelper.deleteIfInternalFile(context, victim.videoUri)
                        MediaStorageHelper.deleteIfInternalFile(context, victim.posterUri)
                        viewModel.deleteUploadedVideo(victim.id)
                        deleteCandidate = null
                    },
                ) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Batal") }
            },
        )
    }
}
