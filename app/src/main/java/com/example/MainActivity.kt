package com.example

import android.content.Intent
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.AppDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.remote.JikanApiService
import com.example.data.repository.AnimeRepository
import com.example.ui.navigation.Routes
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.DetailScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.KiroAnimeTheme
import com.example.ui.viewmodel.MainViewModel

private data class NavDestinationItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val TOP_DESTINATIONS = listOf(
    NavDestinationItem(Routes.HOME, "Beranda", Icons.Rounded.Home, Icons.Outlined.Home),
    NavDestinationItem(Routes.EXPLORE, "Cari", Icons.Rounded.Explore, Icons.Outlined.Explore),
    NavDestinationItem(Routes.CATEGORIES, "Kategori", Icons.Rounded.Category, Icons.Outlined.Category),
    NavDestinationItem(Routes.LIBRARY, "Koleksi", Icons.Rounded.CollectionsBookmark, Icons.Outlined.CollectionsBookmark),
    NavDestinationItem(Routes.SETTINGS, "Setelan", Icons.Rounded.Settings, Icons.Outlined.Settings),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )

        val database = AppDatabase.getInstance(applicationContext)
        val settingsStore = SettingsDataStore(applicationContext)
        val apiService = JikanApiService.create()
        val repository = AnimeRepository(apiService, database.animeDao(), settingsStore)
        val factory = MainViewModel.Factory(repository)

        setContent {
            val viewModel: MainViewModel = viewModel(factory = factory)
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            KiroAnimeTheme(
                darkTheme = settings.darkTheme,
                amoledBlack = settings.amoledBlack,
            ) {
                KiroAnimeApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun KiroAnimeApp(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val showChrome = currentRoute in setOf(
        Routes.HOME,
        Routes.EXPLORE,
        Routes.CATEGORIES,
        Routes.LIBRARY,
        Routes.SETTINGS,
    )

    // Zero-permission Android Photo/Video Picker for watching local anime files
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            val displayName = context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getString(0)?.substringBeforeLast(".")
                } else null
            } ?: "Video Anime Lokal"

            navController.navigate(Routes.localPlayer(uri.toString(), displayName)) {
                launchSingleTop = true
            }
        }
    }

    val openLocalVideo: () -> Unit = {
        videoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (showChrome && useRail) {
                NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                    TOP_DESTINATIONS.forEach { item ->
                        val selected = currentRoute == item.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(Routes.HOME) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label,
                                )
                            },
                            label = { Text(item.label) },
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (showChrome && !useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            TOP_DESTINATIONS.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(item.route) {
                                            popUpTo(Routes.HOME) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label,
                                        )
                                    },
                                    label = { Text(item.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = Routes.HOME,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = if (showChrome && !useRail) innerPadding.calculateBottomPadding() else 0.dp),
                ) {
                    composable(Routes.HOME) {
                        HomeScreen(
                            viewModel = viewModel,
                            onAnimeClick = { id -> navController.navigate(Routes.detail(id)) },
                            onPlayClick = { id, ep -> navController.navigate(Routes.player(id, ep)) },
                            onNavigateExplore = {
                                navController.navigate(Routes.EXPLORE) {
                                    popUpTo(Routes.HOME) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onQuickCategoryClick = { genre, type ->
                                viewModel.onGenreSelected(genre)
                                viewModel.onTypeSelected(type)
                                navController.navigate(Routes.EXPLORE) {
                                    popUpTo(Routes.HOME) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onOpenLocalVideo = openLocalVideo,
                            onPlayUploadedVideo = { uri, title ->
                                navController.navigate(Routes.localPlayer(uri, title)) {
                                    launchSingleTop = true
                                }
                            },
                        )
                    }

                    composable(Routes.EXPLORE) {
                        ExploreScreen(
                            viewModel = viewModel,
                            onAnimeClick = { id -> navController.navigate(Routes.detail(id)) },
                            onPlayClick = { id, ep -> navController.navigate(Routes.player(id, ep)) },
                        )
                    }

                    composable(Routes.CATEGORIES) {
                        CategoriesScreen(
                            viewModel = viewModel,
                            onSelectGenre = { genreName, malId ->
                                viewModel.browseByGenre(genreName, malId)
                                navController.navigate(Routes.EXPLORE) {
                                    popUpTo(Routes.HOME) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onSelectFormat = { typeFilter ->
                                viewModel.onGenreSelected("Semua")
                                viewModel.onTypeSelected(typeFilter)
                                navController.navigate(Routes.EXPLORE) {
                                    popUpTo(Routes.HOME) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                        )
                    }

                    composable(Routes.LIBRARY) {
                        LibraryScreen(
                            viewModel = viewModel,
                            onAnimeClick = { id -> navController.navigate(Routes.detail(id)) },
                            onPlayClick = { id, ep -> navController.navigate(Routes.player(id, ep)) },
                            onNavigateExplore = {
                                navController.navigate(Routes.EXPLORE) {
                                    popUpTo(Routes.HOME) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                        )
                    }

                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            viewModel = viewModel,
                            onOpenLocalVideo = openLocalVideo,
                            onOpenAdminPanel = {
                                navController.navigate(Routes.ADMIN) {
                                    launchSingleTop = true
                                }
                            },
                        )
                    }

                    composable(Routes.ADMIN) {
                        AdminScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onPlayUploadedVideo = { uri, title ->
                                navController.navigate(Routes.localPlayer(uri, title)) {
                                    launchSingleTop = true
                                }
                            },
                        )
                    }

                    composable(
                        route = Routes.DETAIL,
                        arguments = listOf(navArgument("animeId") { type = NavType.IntType }),
                    ) { backStackEntry ->
                        val animeId = backStackEntry.arguments?.getInt("animeId") ?: return@composable
                        DetailScreen(
                            animeId = animeId,
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onPlayEpisode = { id, ep -> navController.navigate(Routes.player(id, ep)) },
                            onAnimeClick = { id -> navController.navigate(Routes.detail(id)) },
                            onGenreClick = { genre ->
                                viewModel.onGenreSelected(genre)
                                navController.navigate(Routes.EXPLORE) {
                                    popUpTo(Routes.HOME) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                        )
                    }

                    composable(
                        route = Routes.PLAYER,
                        arguments = listOf(
                            navArgument("animeId") { type = NavType.IntType; defaultValue = -1 },
                            navArgument("episode") { type = NavType.IntType; defaultValue = 1 },
                            navArgument("localUri") { type = NavType.StringType; defaultValue = "" },
                            navArgument("localTitle") { type = NavType.StringType; defaultValue = "" },
                        ),
                    ) { backStackEntry ->
                        val animeId = backStackEntry.arguments?.getInt("animeId") ?: -1
                        val episode = backStackEntry.arguments?.getInt("episode") ?: 1
                        val localUri = backStackEntry.arguments?.getString("localUri")?.takeIf { it.isNotBlank() }
                        val localTitle = backStackEntry.arguments?.getString("localTitle")?.takeIf { it.isNotBlank() }
                        PlayerScreen(
                            animeId = animeId,
                            initialEpisode = episode,
                            localUri = localUri,
                            localTitle = localTitle,
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onOpenLocalVideo = openLocalVideo,
                        )
                    }
                }
            }
        }
    }
}
