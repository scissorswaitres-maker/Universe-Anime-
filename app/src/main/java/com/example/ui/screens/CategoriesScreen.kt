package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.SentimentVerySatisfied
import androidx.compose.material.icons.rounded.SportsBasketball
import androidx.compose.material.icons.rounded.TheaterComedy
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.SectionHeader
import com.example.ui.viewmodel.MainViewModel

data class AnimeCategoryCardData(
    val name: String,
    val malGenreId: Int,
    val subtitle: String,
    val icon: ImageVector,
    val startColor: Color,
    val endColor: Color,
)

private val ANIME_CATEGORIES = listOf(
    AnimeCategoryCardData("Aksi", 1, "Pertarungan & adrenalin", Icons.Rounded.FlashOn, Color(0xFFFF4757), Color(0xFF6B1523)),
    AnimeCategoryCardData("Fantasi", 10, "Sihir & dunia lain", Icons.Rounded.AutoAwesome, Color(0xFF8B5CF6), Color(0xFF281A5C)),
    AnimeCategoryCardData("Sci-Fi", 24, "Masa depan & teknologi", Icons.Rounded.RocketLaunch, Color(0xFF00B4D8), Color(0xFF0D2E4A)),
    AnimeCategoryCardData("Petualangan", 2, "Ekspedisi & perjalanan", Icons.Rounded.Explore, Color(0xFFFF9F1C), Color(0xFF5A3408)),
    AnimeCategoryCardData("Romansa", 22, "Kisah cinta & perasaan", Icons.Rounded.Favorite, Color(0xFFFF6B9E), Color(0xFF631E3E)),
    AnimeCategoryCardData("Komedi", 4, "Lucu & menghibur", Icons.Rounded.SentimentVerySatisfied, Color(0xFF26DE81), Color(0xFF0E4930)),
    AnimeCategoryCardData("Drama", 8, "Emosional & mendalam", Icons.Rounded.TheaterComedy, Color(0xFF5C7CFA), Color(0xFF1A285B)),
    AnimeCategoryCardData("Misteri", 7, "Teka-teki & investigasi", Icons.Rounded.Psychology, Color(0xFF9775FA), Color(0xFF291C4A)),
    AnimeCategoryCardData("Horor", 14, "Horor & ketegangan", Icons.Rounded.DarkMode, Color(0xFFD63031), Color(0xFF2D0D0F)),
    AnimeCategoryCardData("Supranatural", 37, "Roh & kekuatan gaib", Icons.Rounded.Visibility, Color(0xFF2ED5FF), Color(0xFF10374A)),
    AnimeCategoryCardData("Olahraga", 30, "Kompetisi & semangat", Icons.Rounded.SportsBasketball, Color(0xFFFF7F50), Color(0xFF5B2512)),
    AnimeCategoryCardData("Musik", 19, "Harmoni & panggung", Icons.Rounded.MusicNote, Color(0xFFEC4899), Color(0xFF4F1336)),
)

private data class FormatCollectionItem(
    val label: String,
    val typeFilter: String,
    val icon: ImageVector,
    val accent: Color,
)

private val FORMAT_COLLECTIONS = listOf(
    FormatCollectionItem("Sedang Tayang", "Sedang Tayang", Icons.Rounded.Whatshot, Color(0xFFFF4757)),
    FormatCollectionItem("Film Anime", "Film", Icons.Rounded.Movie, Color(0xFF2ED5FF)),
    FormatCollectionItem("Serial TV", "TV", Icons.Rounded.LiveTv, Color(0xFFFFB020)),
    FormatCollectionItem("ONA Eksklusif", "ONA", Icons.Rounded.AutoAwesome, Color(0xFF26DE81)),
)

@Composable
fun CategoriesScreen(
    viewModel: MainViewModel,
    onSelectGenre: (genreName: String, malGenreId: Int) -> Unit,
    onSelectFormat: (typeFilter: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val allLoaded = remember(homeState.trending, homeState.ongoing, homeState.movies) {
        (homeState.trending + homeState.ongoing + homeState.movies).distinctBy { it.id }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                Text(
                    text = "Kategori Anime",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Jelajahi koleksi anime berdasarkan genre favorit & format tayangan",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Format & Status shortcut rail
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(title = "Format Tayangan")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(FORMAT_COLLECTIONS) { fmt ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier
                                .clickable { onSelectFormat(fmt.typeFilter) }
                                .testTag("format_card_${fmt.typeFilter.lowercase().replace(" ", "_")}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(fmt.accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = fmt.icon,
                                        contentDescription = null,
                                        tint = fmt.accent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = fmt.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Genre Grid Title
        item {
            SectionHeader(title = "Semua Genre (${ANIME_CATEGORIES.size})")
        }

        // 2-column vibrant genre grid rows inside LazyColumn
        val rows = ANIME_CATEGORIES.chunked(2)
        items(rows) { pair ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                pair.forEach { cat ->
                    val count = allLoaded.count { anime ->
                        anime.genres.any { it.equals(cat.name, ignoreCase = true) }
                    }
                    GenreBannerCard(
                        category = cat,
                        cachedCount = count,
                        onClick = { onSelectGenre(cat.name, cat.malGenreId) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun GenreBannerCard(
    category: AnimeCategoryCardData,
    cachedCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(104.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(category.startColor.copy(alpha = 0.85f), category.endColor),
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
            .testTag("category_card_${category.name.lowercase()}"),
    ) {
        // Subtle oversized decorative icon silhouette in top-right
        Icon(
            imageVector = category.icon,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.2f),
            modifier = Modifier
                .size(56.dp)
                .align(Alignment.TopEnd),
        )

        Column(
            modifier = Modifier.align(Alignment.BottomStart),
        ) {
            Text(
                text = category.name,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (cachedCount > 0) "$cachedCount+ judul • ${category.subtitle}" else category.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.84f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
