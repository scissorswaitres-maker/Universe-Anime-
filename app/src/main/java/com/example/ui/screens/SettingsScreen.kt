package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.PlayerQuality
import com.example.ui.viewmodel.MainViewModel

@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    onOpenLocalVideo: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val hasAdminPin by viewModel.hasAdminCredential.collectAsStateWithLifecycle()
    val isAdminUnlocked by viewModel.isAdminUnlocked.collectAsStateWithLifecycle()
    val uploadedCount by viewModel.uploadedVideos.collectAsStateWithLifecycle()
    var showQualityDialog by remember { mutableStateOf(false) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var statusToast by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = "Setelan",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Atur preferensi pemutar video, tampilan, dan penyimpanan",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        item {
            SettingsGroupTitle("Khusus Admin")
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                ),
            ) {
                SettingActionRow(
                    icon = Icons.Rounded.AdminPanelSettings,
                    title = "Panel Admin • Upload Video",
                    subtitle = when {
                        isAdminUnlocked -> "Sesi aktif • ${uploadedCount.size} video terunggah"
                        hasAdminPin -> "Terkunci • Masukkan PIN untuk mengunggah"
                        else -> "Atur PIN Admin pertama untuk upload dari HP"
                    },
                    onClick = onOpenAdminPanel,
                )
            }
        }

        item {
            SettingsGroupTitle("Pemutar Video")
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column {
                    SettingSwitchRow(
                        icon = Icons.Rounded.SkipNext,
                        title = "Auto-Lanjut Episode",
                        subtitle = "Putar episode berikutnya otomatis saat selesai",
                        checked = settings.autoNextEpisode,
                        onCheckedChange = viewModel::setAutoNext,
                    )
                    SettingSwitchRow(
                        icon = Icons.Rounded.ClosedCaption,
                        title = "Subtitle Indonesia (CC)",
                        subtitle = "Tampilkan subtitle Sub Indo secara otomatis",
                        checked = settings.showSubtitles,
                        onCheckedChange = viewModel::setShowSubtitles,
                    )
                    SettingActionRow(
                        icon = Icons.Rounded.HighQuality,
                        title = "Kualitas Streaming Default",
                        subtitle = settings.defaultQuality.label,
                        onClick = { showQualityDialog = true },
                    )
                    SettingActionRow(
                        icon = Icons.Rounded.FastForward,
                        title = "Durasi Lewati Intro",
                        subtitle = "${settings.skipIntroSeconds} detik (ketuk untuk ubah)",
                        onClick = {
                            val next = when (settings.skipIntroSeconds) {
                                60 -> 85
                                85 -> 90
                                90 -> 120
                                else -> 60
                            }
                            viewModel.setSkipIntroSeconds(next)
                        },
                    )
                    SettingActionRow(
                        icon = Icons.Rounded.FolderOpen,
                        title = "Putar Video Lokal",
                        subtitle = "Buka berkas anime dari penyimpanan perangkat",
                        onClick = onOpenLocalVideo,
                    )
                }
            }
        }

        item {
            SettingsGroupTitle("Tampilan")
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column {
                    SettingSwitchRow(
                        icon = Icons.Rounded.DarkMode,
                        title = "Mode Gelap Sinema",
                        subtitle = "Nyaman untuk menonton anime di malam hari",
                        checked = settings.darkTheme,
                        onCheckedChange = viewModel::setDarkTheme,
                    )
                    SettingSwitchRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "Hitam Pekat AMOLED",
                        subtitle = "Hemat baterai pada layar OLED",
                        checked = settings.amoledBlack,
                        onCheckedChange = viewModel::setAmoledBlack,
                    )
                }
            }
        }

        item {
            SettingsGroupTitle("Data & Penyimpanan")
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column {
                    SettingActionRow(
                        icon = Icons.Rounded.DeleteSweep,
                        title = "Hapus Riwayat Tonton",
                        subtitle = statusToast ?: "Bersihkan seluruh progres episode tersimpan",
                        onClick = { showClearHistoryDialog = true },
                    )
                    SettingActionRow(
                        icon = Icons.Rounded.Info,
                        title = "Bersihkan Cache Katalog",
                        subtitle = "Muat ulang metadata anime terbaru dari server",
                        onClick = {
                            viewModel.clearCache()
                            viewModel.refreshHome()
                            statusToast = "Cache katalog berhasil dibersihkan"
                        },
                    )
                }
            }
        }

        item {
            Text(
                text = "KiroAnime v1.0 • Pemutar Video Anime Modern",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
            )
        }
    }

    if (showQualityDialog) {
        AlertDialog(
            onDismissRequest = { showQualityDialog = false },
            title = { Text("Pilih Kualitas Default") },
            text = {
                Column {
                    PlayerQuality.entries.forEach { q ->
                        Text(
                            text = q.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (q == settings.defaultQuality) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setDefaultQuality(q)
                                    showQualityDialog = false
                                }
                                .padding(vertical = 12.dp),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQualityDialog = false }) { Text("Tutup") }
            },
        )
    }

    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            title = { Text("Hapus Semua Riwayat?") },
            text = { Text("Progres lanjutkan menonton untuk semua episode akan dihapus secara permanen.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearHistory()
                        statusToast = "Riwayat tonton telah dikosongkan"
                        showClearHistoryDialog = false
                    },
                ) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) { Text("Batal") }
            },
        )
    }
}

@Composable
private fun SettingsGroupTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 8.dp),
    )
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary),
        )
    }
}

@Composable
private fun SettingActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
