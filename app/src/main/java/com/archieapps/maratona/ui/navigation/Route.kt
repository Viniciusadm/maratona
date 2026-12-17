package com.archieapps.maratona.ui.navigation

import androidx.annotation.DrawableRes
import com.archieapps.maratona.R
import kotlinx.serialization.Serializable

@Serializable
sealed interface Route {
    @Serializable
    data object Home : Route

    @Serializable
    data object Shelves : Route

    @Serializable
    data object Social : Route

    @Serializable
    data object Events : Route

    @Serializable
    data object Me : Route

    @Serializable
    data class Book(val readingId: String) : Route

    @Serializable
    data class ShelfDetail(val shelfId: String) : Route

    @Serializable
    data object Collections : Route

    @Serializable
    data class CollectionDetail(val collectionId: String) : Route

    @Serializable
    data class Search(val shelfId: String? = null) : Route

    @Serializable
    data class ActivityDetail(val activityId: String) : Route

    @Serializable
    data class Person(val profileId: String) : Route

    @Serializable
    data object Connections : Route

    @Serializable
    data object Conversations : Route

    @Serializable
    data class Conversation(val conversationId: String, val name: String) : Route

    @Serializable
    data class Marathon(val slug: String) : Route

    @Serializable
    data class GroupRead(val slug: String) : Route

    @Serializable
    data object CreateGroupRead : Route

    @Serializable
    data class Diary(val day: String? = null) : Route

    @Serializable
    data object History : Route

    @Serializable
    data object EditProfile : Route

    @Serializable
    data object Pets : Route

    @Serializable
    data object Settings : Route
}

enum class TopLevel(val route: Route, val label: String, @param:DrawableRes val icon: Int) {
    Home(Route.Home, "Início", R.drawable.ic_home),
    Shelves(Route.Shelves, "Estantes", R.drawable.ic_books),
    Social(Route.Social, "Social", R.drawable.ic_social),
    Events(Route.Events, "Maratonas", R.drawable.ic_flag),
    Me(Route.Me, "Perfil", R.drawable.ic_person),
}
