package com.example.ui.navigation

import android.net.Uri

object Routes {
    const val HOME = "home"
    const val EXPLORE = "explore"
    const val CATEGORIES = "categories"
    const val LIBRARY = "library"
    const val SETTINGS = "settings"
    const val ADMIN = "admin"
    const val DETAIL = "detail/{animeId}"
    const val PLAYER = "player?animeId={animeId}&episode={episode}&localUri={localUri}&localTitle={localTitle}"

    fun detail(animeId: Int): String = "detail/$animeId"

    fun player(animeId: Int, episode: Int = 1): String =
        "player?animeId=$animeId&episode=$episode&localUri=&localTitle="

    fun localPlayer(uri: String, title: String): String =
        "player?animeId=-1&episode=1&localUri=${Uri.encode(uri)}&localTitle=${Uri.encode(title)}"
}
