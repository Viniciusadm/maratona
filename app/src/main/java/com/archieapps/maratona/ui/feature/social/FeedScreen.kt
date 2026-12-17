package com.archieapps.maratona.ui.feature.social

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.archieapps.maratona.core.data.FeedScope
import com.archieapps.maratona.core.data.SocialRepository
import com.archieapps.maratona.core.model.Activity
import com.archieapps.maratona.core.net.SessionExpired
import com.archieapps.maratona.ui.RefreshesOnDataChange
import com.archieapps.maratona.ui.component.BarAction
import com.archieapps.maratona.ui.component.ConfirmDialog
import com.archieapps.maratona.ui.component.EmptyState
import com.archieapps.maratona.ui.component.ErrorState
import com.archieapps.maratona.ui.component.ListSkeleton
import com.archieapps.maratona.ui.component.LoadingBox
import com.archieapps.maratona.ui.component.MaratonaTopBar
import com.archieapps.maratona.ui.component.NoticeEffect
import com.archieapps.maratona.ui.component.Segment
import com.archieapps.maratona.ui.component.SegmentedPicker
import com.archieapps.maratona.ui.component.friendly
import com.archieapps.maratona.ui.design.Dimens
import com.archieapps.maratona.ui.maratonaViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FeedState(
    val scope: FeedScope = FeedScope.All,
    val items: List<Activity> = emptyList(),
    val cursor: String? = null,
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val refreshing: Boolean = false,
    val error: String? = null,
    val notice: String? = null,
    val pendingWhispers: Int = 0,
)

class FeedViewModel(private val social: SocialRepository) : ViewModel(), RefreshesOnDataChange {
    private val _state = MutableStateFlow(FeedState())
    val state: StateFlow<FeedState> = _state.asStateFlow()
    private var job: Job? = null

    init {
        reload()
    }

    override fun onDataChanged() = reload()

    fun refresh() = reload(refreshing = true)

    fun onScope(scope: FeedScope) {
        _state.update { it.copy(scope = scope, items = emptyList(), cursor = null) }
        reload()
    }

    private fun reload(refreshing: Boolean = false) {
        job?.cancel()
        _state.update { it.copy(loading = it.items.isEmpty(), refreshing = refreshing, error = null) }
        job = viewModelScope.launch {
            launch {
                val pending = runCatching { social.pendingWhispers() }.getOrDefault(0)
                _state.update { it.copy(pendingWhispers = pending) }
            }
            fetch(null)
        }
    }

    fun loadMore() {
        val current = _state.value
        if (current.cursor == null || current.loadingMore || current.loading) return
        _state.update { it.copy(loadingMore = true) }
        viewModelScope.launch { fetch(current.cursor) }
    }

    private suspend fun fetch(cursor: String?) {
        try {
            val page = social.feed(_state.value.scope, cursor)
            _state.update {
                it.copy(
                    items = if (cursor == null) page.results else (it.items + page.results).distinctBy { a -> a.id },
                    cursor = page.nextCursor,
                    loading = false,
                    loadingMore = false,
                    refreshing = false,
                )
            }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Throwable) {
            val message = if (error is SessionExpired) null else error.friendly()
            _state.update {
                if (it.items.isEmpty()) it.copy(loading = false, loadingMore = false, refreshing = false, error = message)
                else it.copy(loadingMore = false, refreshing = false, notice = message)
            }
        }
    }

    fun love(activity: Activity) {
        val loved = !activity.amei
        replace(activity.id) { it.copy(amei = loved, totalAmei = (it.totalAmei + if (loved) 1 else -1).coerceAtLeast(0)) }
        viewModelScope.launch {
            runCatching { social.love(activity.id, loved) }.onFailure { error ->
                replace(activity.id) { it.copy(amei = activity.amei, totalAmei = activity.totalAmei) }
                _state.update { it.copy(notice = error.friendly()) }
            }
        }
    }

    fun remove(activity: Activity) {
        viewModelScope.launch {
            runCatching { social.removeActivity(activity.id) }
                .onSuccess { _state.update { s -> s.copy(items = s.items.filterNot { it.id == activity.id }, notice = "Atividade apagada") } }
                .onFailure { error -> _state.update { it.copy(notice = error.friendly()) } }
        }
    }

    private fun replace(id: String, transform: (Activity) -> Activity) {
        _state.update { s -> s.copy(items = s.items.map { if (it.id == id) transform(it) else it }) }
    }

    fun consumeNotice() = _state.update { it.copy(notice = null) }
}

fun openEvent(activity: Activity, onMarathon: (String) -> Unit, onGroupRead: (String) -> Unit) {
    val slug = activity.maratona?.identificador ?: return
    if (activity.tipo == "participar_lc") onGroupRead(slug) else onMarathon(slug)
}

@Composable
fun FeedScreen(
    onOpenActivity: (String) -> Unit,
    onOpenPerson: (String) -> Unit,
    onOpenConnections: () -> Unit,
    onOpenConversations: () -> Unit,
    onOpenMarathon: (String) -> Unit,
    onOpenGroupRead: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = maratonaViewModel { FeedViewModel(it.social) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val list = rememberLazyListState()
    var removing by remember { mutableStateOf<Activity?>(null) }
    val nearEnd by remember {
        derivedStateOf { (list.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) >= list.layoutInfo.totalItemsCount - 4 }
    }

    NoticeEffect(state.notice, viewModel::consumeNotice)
    LaunchedEffect(nearEnd, state.items.size) { if (nearEnd) viewModel.loadMore() }

    Column(modifier.fillMaxSize()) {
        MaratonaTopBar(
            title = "Social",
            large = true,
            actions = {
                BarAction(Icons.Rounded.Group, "Pessoas", onOpenConnections)
                BarAction(Icons.Rounded.Forum, "Sussurros", onOpenConversations, badge = state.pendingWhispers > 0)
            },
        )
        SegmentedPicker(
            segments = FeedScope.entries.map { Segment(it.label) },
            selected = state.scope.ordinal,
            onSelect = { viewModel.onScope(FeedScope.entries[it]) },
            modifier = Modifier.padding(horizontal = Dimens.screenPadding, vertical = Dimens.space8),
        )
        PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = viewModel::refresh, modifier = Modifier.weight(1f)) {
            when {
                state.loading && state.items.isEmpty() -> Column { repeat(4) { ActivityCardSkeleton() } }
                state.error != null && state.items.isEmpty() -> ErrorState(state.error.orEmpty(), viewModel::refresh)
                state.items.isEmpty() -> EmptyState(
                    title = "Nada por aqui",
                    message = if (state.scope == FeedScope.Mine) "Suas atividades aparecem aqui." else "Siga leitores para ver o que eles estão lendo.",
                    actionLabel = if (state.scope == FeedScope.Mine) null else "Encontrar pessoas",
                    onAction = onOpenConnections,
                )
                else -> LazyColumn(state = list, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Dimens.space32)) {
                    items(state.items, key = { it.id }) { activity ->
                        ActivityCard(
                            activity = activity,
                            onOpen = { onOpenActivity(activity.id) },
                            onLove = { viewModel.love(activity) },
                            onOpenPerson = onOpenPerson,
                            onOpenEvent = { openEvent(it, onOpenMarathon, onOpenGroupRead) },
                            onRemove = { removing = activity },
                        )
                    }
                    if (state.loadingMore) items(2) { ActivityCardSkeleton() }
                    if (state.cursor == null && state.items.size > 3) {
                        item {
                            Text(
                                "Isso é tudo.",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(Dimens.screenPadding),
                            )
                        }
                    }
                }
            }
        }
    }

    removing?.let { activity ->
        ConfirmDialog(
            title = "Apagar atividade?",
            message = "Ela some do feed de todo mundo, com os comentários.",
            confirmLabel = "Apagar",
            destructive = true,
            onConfirm = { removing = null; viewModel.remove(activity) },
            onDismiss = { removing = null },
        )
    }
}
