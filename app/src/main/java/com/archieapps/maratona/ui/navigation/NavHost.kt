package com.archieapps.maratona.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.archieapps.maratona.ui.feature.book.BookScreen
import com.archieapps.maratona.ui.feature.diary.DiaryScreen
import com.archieapps.maratona.ui.feature.events.CreateGroupReadScreen
import com.archieapps.maratona.ui.feature.events.EventsScreen
import com.archieapps.maratona.ui.feature.events.GroupReadScreen
import com.archieapps.maratona.ui.feature.events.MarathonScreen
import com.archieapps.maratona.ui.feature.home.HomeScreen
import com.archieapps.maratona.ui.feature.profile.EditProfileScreen
import com.archieapps.maratona.ui.feature.profile.HistoryScreen
import com.archieapps.maratona.ui.feature.profile.PetsScreen
import com.archieapps.maratona.ui.feature.profile.ProfileScreen
import com.archieapps.maratona.ui.feature.profile.SettingsScreen
import com.archieapps.maratona.ui.feature.search.SearchScreen
import com.archieapps.maratona.ui.feature.shelves.CollectionScreen
import com.archieapps.maratona.ui.feature.shelves.CollectionsScreen
import com.archieapps.maratona.ui.feature.shelves.ShelfScreen
import com.archieapps.maratona.ui.feature.shelves.ShelvesScreen
import com.archieapps.maratona.ui.feature.social.ActivityScreen
import com.archieapps.maratona.ui.feature.social.ConnectionsScreen
import com.archieapps.maratona.ui.feature.social.ConversationScreen
import com.archieapps.maratona.ui.feature.social.ConversationsScreen
import com.archieapps.maratona.ui.feature.social.FeedScreen

@Composable
fun MaratonaNavHost(navController: NavHostController, modifier: Modifier = Modifier) {
    val go: (Route) -> Unit = { navController.navigate(it) }
    val back: () -> Unit = { navController.popBackStack() }
    val openBook: (String) -> Unit = { go(Route.Book(it)) }
    val openShelf: (String) -> Unit = { go(Route.ShelfDetail(it)) }
    val openPerson: (String) -> Unit = { go(Route.Person(it)) }
    val openMarathon: (String) -> Unit = { go(Route.Marathon(it)) }
    val openGroupRead: (String) -> Unit = { go(Route.GroupRead(it)) }

    NavHost(
        navController = navController,
        startDestination = Route.Home,
        modifier = modifier,
        enterTransition = { fadeIn() },
        exitTransition = { fadeOut() },
    ) {
        composable<Route.Home> {
            HomeScreen(
                onOpenBook = openBook,
                onOpenSearch = { go(Route.Search()) },
                onOpenDiary = { go(Route.Diary()) },
                onOpenMarathon = openMarathon,
                onOpenGroupRead = openGroupRead,
                onOpenActivity = { go(Route.ActivityDetail(it)) },
                onOpenSocial = {
                    navController.navigate(Route.Social) {
                        popUpTo(Route.Home)
                        launchSingleTop = true
                    }
                },
            )
        }
        composable<Route.Shelves> {
            ShelvesScreen(onOpenShelf = openShelf, onOpenCollections = { go(Route.Collections) }, onOpenSearch = { go(Route.Search()) })
        }
        composable<Route.Social> {
            FeedScreen(
                onOpenActivity = { go(Route.ActivityDetail(it)) },
                onOpenPerson = openPerson,
                onOpenConnections = { go(Route.Connections) },
                onOpenConversations = { go(Route.Conversations) },
                onOpenMarathon = openMarathon,
                onOpenGroupRead = openGroupRead,
            )
        }
        composable<Route.Events> {
            EventsScreen(onOpenMarathon = openMarathon, onOpenGroupRead = openGroupRead, onCreateGroupRead = { go(Route.CreateGroupRead) })
        }
        composable<Route.Me> {
            ProfileScreen(
                profileId = null,
                onBack = null,
                onOpenShelf = openShelf,
                onOpenBook = openBook,
                onOpenHistory = { go(Route.History) },
                onOpenEdit = { go(Route.EditProfile) },
                onOpenPets = { go(Route.Pets) },
                onOpenDiary = { go(Route.Diary()) },
                onOpenSettings = { go(Route.Settings) },
                onOpenCollections = { go(Route.Collections) },
            )
        }
        composable<Route.Book> { entry ->
            BookScreen(readingId = entry.toRoute<Route.Book>().readingId, onBack = back, onOpenShelf = openShelf, onOpenGroupRead = openGroupRead)
        }
        composable<Route.ShelfDetail> { entry ->
            val shelfId = entry.toRoute<Route.ShelfDetail>().shelfId
            ShelfScreen(shelfId = shelfId, onBack = back, onOpenBook = openBook, onAddBook = { go(Route.Search(shelfId)) })
        }
        composable<Route.Collections> {
            CollectionsScreen(onBack = back, onOpen = { go(Route.CollectionDetail(it)) })
        }
        composable<Route.CollectionDetail> { entry ->
            CollectionScreen(collectionId = entry.toRoute<Route.CollectionDetail>().collectionId, onBack = back, onOpenShelf = openShelf)
        }
        composable<Route.Search> { entry ->
            SearchScreen(shelfId = entry.toRoute<Route.Search>().shelfId, onBack = back, onOpenBook = openBook)
        }
        composable<Route.ActivityDetail> { entry ->
            ActivityScreen(
                activityId = entry.toRoute<Route.ActivityDetail>().activityId,
                onBack = back,
                onOpenPerson = openPerson,
                onOpenMarathon = openMarathon,
                onOpenGroupRead = openGroupRead,
            )
        }
        composable<Route.Person> { entry ->
            ProfileScreen(
                profileId = entry.toRoute<Route.Person>().profileId,
                onBack = back,
                onOpenShelf = openShelf,
                onOpenBook = openBook,
                onOpenHistory = { go(Route.History) },
                onOpenEdit = { go(Route.EditProfile) },
                onOpenPets = { go(Route.Pets) },
                onOpenDiary = { go(Route.Diary()) },
                onOpenSettings = { go(Route.Settings) },
                onOpenCollections = { go(Route.Collections) },
            )
        }
        composable<Route.Connections> { ConnectionsScreen(onBack = back, onOpenPerson = openPerson) }
        composable<Route.Conversations> {
            ConversationsScreen(onBack = back, onOpen = { go(Route.Conversation(it.id, it.person?.name.orEmpty())) })
        }
        composable<Route.Conversation> { entry ->
            val route = entry.toRoute<Route.Conversation>()
            ConversationScreen(conversationId = route.conversationId, name = route.name, onBack = back)
        }
        composable<Route.Marathon> { entry ->
            MarathonScreen(slug = entry.toRoute<Route.Marathon>().slug, onBack = back, onOpenBook = openBook, onOpenPerson = openPerson)
        }
        composable<Route.GroupRead> { entry ->
            GroupReadScreen(slug = entry.toRoute<Route.GroupRead>().slug, onBack = back, onOpenBook = openBook, onOpenPerson = openPerson)
        }
        composable<Route.CreateGroupRead> {
            CreateGroupReadScreen(onBack = back, onCreated = { slug ->
                navController.popBackStack()
                openGroupRead(slug)
            })
        }
        composable<Route.Diary> { entry -> DiaryScreen(start = entry.toRoute<Route.Diary>().day, onBack = back) }
        composable<Route.History> { HistoryScreen(onBack = back, onOpenBook = openBook) }
        composable<Route.EditProfile> { EditProfileScreen(onBack = back) }
        composable<Route.Pets> { PetsScreen(onBack = back) }
        composable<Route.Settings> { SettingsScreen(onBack = back) }
    }
}
