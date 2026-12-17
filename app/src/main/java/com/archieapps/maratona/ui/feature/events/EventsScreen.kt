package com.archieapps.maratona.ui.feature.events

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import com.archieapps.maratona.ui.component.SkeletonLabel
import com.archieapps.maratona.ui.component.shimmer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.archieapps.maratona.core.data.AuthRepository
import com.archieapps.maratona.core.data.EventRepository
import com.archieapps.maratona.core.logic.DateText
import com.archieapps.maratona.core.model.EventListItem
import com.archieapps.maratona.core.model.Page
import com.archieapps.maratona.core.net.SessionExpired
import com.archieapps.maratona.ui.RefreshesOnDataChange
import com.archieapps.maratona.ui.component.EmptyState
import com.archieapps.maratona.ui.component.ErrorState
import com.archieapps.maratona.ui.component.EventLogo
import com.archieapps.maratona.ui.component.ListSkeleton
import com.archieapps.maratona.ui.component.LoadingBox
import com.archieapps.maratona.ui.component.MaratonaCard
import com.archieapps.maratona.ui.component.MaratonaTopBar
import com.archieapps.maratona.ui.component.NoticeEffect
import com.archieapps.maratona.ui.component.ProgressTrack
import com.archieapps.maratona.ui.component.SectionHeader
import com.archieapps.maratona.ui.component.Segment
import com.archieapps.maratona.ui.component.SegmentedPicker
import com.archieapps.maratona.ui.component.SoftBadge
import com.archieapps.maratona.ui.component.formFieldColors
import com.archieapps.maratona.ui.component.friendly
import com.archieapps.maratona.ui.design.Dimens
import com.archieapps.maratona.ui.design.FabShape
import com.archieapps.maratona.ui.design.LocalMaratonaPalette
import com.archieapps.maratona.ui.maratonaViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class EventTab(val label: String) { Mine("Minhas"), Marathons("Maratonas"), GroupReads("Coletivas") }

data class MineEntry(val item: EventListItem, val groupRead: Boolean, val reading: com.archieapps.maratona.core.model.Reading?)

data class EventsState(
    val tab: EventTab = EventTab.Mine,
    val query: String = "",
    val mine: List<MineEntry> = emptyList(),
    val items: List<EventListItem> = emptyList(),
    val page: Int = 0,
    val hasNext: Boolean = false,
    val total: Int = 0,
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val refreshing: Boolean = false,
    val error: String? = null,
    val notice: String? = null,
)

class EventsViewModel(private val events: EventRepository, private val auth: AuthRepository) : ViewModel(), RefreshesOnDataChange {
    private val _state = MutableStateFlow(EventsState())
    val state: StateFlow<EventsState> = _state.asStateFlow()
    private var job: Job? = null

    init {
        reload()
    }

    override fun onDataChanged() = reload()
    fun refresh() = reload(refreshing = true)

    fun onTab(tab: EventTab) {
        _state.update { it.copy(tab = tab, items = emptyList(), page = 0) }
        reload()
    }

    fun onQuery(text: String) {
        _state.update { it.copy(query = text) }
        job?.cancel()
        job = viewModelScope.launch {
            delay(400)
            fetch(0)
        }
    }

    private fun reload(refreshing: Boolean = false) {
        job?.cancel()
        _state.update { it.copy(loading = it.items.isEmpty() && it.mine.isEmpty(), refreshing = refreshing, error = null) }
        job = viewModelScope.launch { fetch(0) }
    }

    fun loadMore() {
        val current = _state.value
        if (current.tab == EventTab.Mine || !current.hasNext || current.loadingMore || current.loading || current.page >= 15) return
        _state.update { it.copy(loadingMore = true) }
        viewModelScope.launch { fetch(current.page + 1) }
    }

    private suspend fun fetch(page: Int) {
        val current = _state.value
        try {
            when (current.tab) {
                EventTab.Mine -> {
                    val mine = coroutineScope {
                        val id = auth.profileId()
                        val marathons = async { runCatching { events.myMarathons(id).results }.getOrDefault(emptyList()) }
                        val groupReads = async { runCatching { events.myGroupReads(id).results }.getOrDefault(emptyList()) }
                        groupReads.await().mapNotNull { r -> r.lc?.let { MineEntry(it, true, r.desafio) } } +
                            marathons.await().mapNotNull { m -> m.maratona?.let { MineEntry(it, false, null) } }
                    }
                    _state.update { it.copy(mine = mine, loading = false, refreshing = false) }
                }
                EventTab.Marathons, EventTab.GroupReads -> {
                    val result: Page<EventListItem> = if (current.tab == EventTab.Marathons) events.marathons(page, current.query)
                    else events.groupReads(page, current.query)
                    _state.update {
                        it.copy(
                            items = if (page == 0) result.results else (it.items + result.results).distinctBy { e -> e.identificador },
                            page = page,
                            hasNext = result.hasNext,
                            total = result.count,
                            loading = false,
                            loadingMore = false,
                            refreshing = false,
                        )
                    }
                }
            }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Throwable) {
            val message = if (error is SessionExpired) null else error.friendly()
            _state.update { it.copy(loading = false, loadingMore = false, refreshing = false, error = if (it.items.isEmpty() && it.mine.isEmpty()) message else null, notice = message) }
        }
    }

    fun consumeNotice() = _state.update { it.copy(notice = null) }
}

@Composable
fun EventsScreen(
    onOpenMarathon: (String) -> Unit,
    onOpenGroupRead: (String) -> Unit,
    onCreateGroupRead: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = maratonaViewModel { EventsViewModel(it.events, it.auth) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val palette = LocalMaratonaPalette.current
    val list = rememberLazyListState()
    val nearEnd by remember {
        derivedStateOf { (list.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) >= list.layoutInfo.totalItemsCount - 4 }
    }
    LaunchedEffect(nearEnd, state.items.size) { if (nearEnd) viewModel.loadMore() }
    NoticeEffect(state.notice.takeIf { state.error == null }, viewModel::consumeNotice)

    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            MaratonaTopBar(title = "Maratonas", subtitle = "Maratonas e leituras coletivas", large = true)
            SegmentedPicker(
                segments = EventTab.entries.map { Segment(it.label) },
                selected = state.tab.ordinal,
                onSelect = { viewModel.onTab(EventTab.entries[it]) },
                modifier = Modifier.padding(horizontal = Dimens.screenPadding),
            )
            if (state.tab != EventTab.Mine) {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = viewModel::onQuery,
                    placeholder = { Text("Buscar pelo nome") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    colors = formFieldColors(palette.social),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding, vertical = Dimens.space8),
                )
            }
            PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = viewModel::refresh, modifier = Modifier.weight(1f).padding(top = Dimens.space4)) {
                when {
                    state.loading -> EventsSkeleton(mine = state.tab == EventTab.Mine)
                    state.error != null -> ErrorState(state.error.orEmpty(), viewModel::refresh)
                    state.tab == EventTab.Mine -> MineList(state.mine, onOpenMarathon, onOpenGroupRead)
                    state.items.isEmpty() -> EmptyState(title = "Nada encontrado", message = "Tente outro nome.")
                    else -> LazyColumn(state = list, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
                        items(state.items, key = { it.identificador }) { item ->
                            EventCard(
                                item = item,
                                groupRead = state.tab == EventTab.GroupReads,
                                onClick = { if (state.tab == EventTab.GroupReads) onOpenGroupRead(item.identificador) else onOpenMarathon(item.identificador) },
                            )
                        }
                        if (state.loadingMore) items(2) { EventCardSkeleton(withReading = false) }
                    }
                }
            }
        }
        if (state.tab == EventTab.GroupReads || state.tab == EventTab.Mine) {
            ExtendedFloatingActionButton(
                onClick = onCreateGroupRead,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Criar coletiva") },
                shape = FabShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.align(Alignment.BottomEnd).padding(Dimens.screenPadding),
            )
        }
    }
}

@Composable
private fun MineList(entries: List<MineEntry>, onOpenMarathon: (String) -> Unit, onOpenGroupRead: (String) -> Unit) {
    if (entries.isEmpty()) {
        EmptyState(title = "Você não participa de nada ainda", message = "Veja as maratonas e coletivas abertas nas outras abas.")
        return
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
        val groupReads = entries.filter { it.groupRead }
        val marathons = entries.filterNot { it.groupRead }
        if (groupReads.isNotEmpty()) {
            item { SectionHeader("Leituras coletivas") }
            items(groupReads, key = { "lc-" + it.item.identificador }) { entry ->
                EventCard(entry.item, groupRead = true, onClick = { onOpenGroupRead(entry.item.identificador) }, reading = entry.reading)
            }
        }
        if (marathons.isNotEmpty()) {
            item { SectionHeader("Maratonas") }
            items(marathons, key = { "m-" + it.item.identificador }) { entry ->
                EventCard(entry.item, groupRead = false, onClick = { onOpenMarathon(entry.item.identificador) })
            }
        }
    }
}

fun situationLabel(raw: String?): String? = when (raw) {
    "ativa" -> "Ativa"
    "finalizada" -> "Finalizada"
    "cancelada" -> "Cancelada"
    "agendada", "aguardando" -> "Em breve"
    null, "" -> null
    else -> raw.replaceFirstChar(Char::uppercase)
}

@Composable
fun EventCard(
    item: EventListItem,
    groupRead: Boolean,
    onClick: () -> Unit,
    reading: com.archieapps.maratona.core.model.Reading? = null,
) {
    val palette = LocalMaratonaPalette.current
    MaratonaCard(modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding, vertical = 6.dp), onClick = onClick) {
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space12), verticalAlignment = Alignment.CenterVertically) {
            val cover = item.logo ?: reading?.edicao?.cover ?: item.desafio?.edicao?.cover
            EventLogo(url = cover, title = item.titulo)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(item.titulo, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    listOfNotNull(DateText.range(item.diaInicio, item.diaFim), item.responsavel?.name).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    situationLabel(item.situacao)?.let { SoftBadge(it, if (item.situacao == "ativa") palette.success else palette.inkFaint) }
                    SoftBadge(if (groupRead) "Coletiva" else "Maratona", palette.social)
                    if (item.possuiSenha) Icon(Icons.Rounded.Lock, contentDescription = "Com senha", tint = palette.inkFaint, modifier = Modifier.padding(start = 2.dp))
                }
                if (reading != null) {
                    ProgressTrack(fraction = reading.fraction, accent = palette.accent, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
                    Text(reading.summary, style = MaterialTheme.typography.labelSmall, color = palette.inkFaint)
                }
            }
        }
    }
}

@Composable
internal fun EventsSkeleton(mine: Boolean) {
    Column {
        if (mine) {
            SectionHeader("Leituras coletivas")
            repeat(2) { EventCardSkeleton(withReading = true) }
        } else {
            repeat(6) { EventCardSkeleton(withReading = false) }
        }
    }
}

@Composable
internal fun EventCardSkeleton(withReading: Boolean) {
    val palette = LocalMaratonaPalette.current
    val type = MaterialTheme.typography
    MaratonaCard(modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding, vertical = 6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space12), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(56.dp).shimmer(corner = 14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SkeletonLabel("Nome da leitura coletiva", type.titleSmall)
                SkeletonLabel("1 de dez – 31 de dez · Pessoa", type.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SoftBadge("Ativa", palette.success, Modifier.shimmer(corner = 12.dp))
                    SoftBadge("Coletiva", palette.social, Modifier.shimmer(corner = 12.dp))
                }
                if (withReading) {
                    Box(Modifier.fillMaxWidth().padding(top = 6.dp).height(Dimens.trackHeight).shimmer(2.dp))
                    SkeletonLabel("48 de 480 páginas · 10%", type.labelSmall)
                }
            }
        }
    }
}
