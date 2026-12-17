package com.archieapps.maratona.ui.feature.shelves

import com.archieapps.maratona.ui.component.BookPosterSkeleton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.archieapps.maratona.core.data.ShelfFilter
import com.archieapps.maratona.core.data.ShelfInput
import com.archieapps.maratona.core.data.ShelfOrder
import com.archieapps.maratona.core.data.ShelfRepository
import com.archieapps.maratona.core.model.Reading
import com.archieapps.maratona.core.model.Shelf
import com.archieapps.maratona.core.net.SessionExpired
import com.archieapps.maratona.ui.RefreshesOnDataChange
import com.archieapps.maratona.ui.component.BackAction
import com.archieapps.maratona.ui.component.BookPoster
import com.archieapps.maratona.ui.component.ConfirmDialog
import com.archieapps.maratona.ui.component.EmptyState
import com.archieapps.maratona.ui.component.ErrorState
import com.archieapps.maratona.ui.component.LoadingBox
import com.archieapps.maratona.ui.component.MaratonaSheet
import com.archieapps.maratona.ui.component.MaratonaTopBar
import com.archieapps.maratona.ui.component.NoticeEffect
import com.archieapps.maratona.ui.component.Segment
import com.archieapps.maratona.ui.component.SegmentedPicker
import com.archieapps.maratona.ui.component.formFieldColors
import com.archieapps.maratona.ui.component.friendly
import com.archieapps.maratona.ui.design.Dimens
import com.archieapps.maratona.ui.design.FabShape
import com.archieapps.maratona.ui.design.LocalMaratonaPalette
import com.archieapps.maratona.ui.maratonaViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ShelfState(
    val shelf: Shelf? = null,
    val items: List<Reading> = emptyList(),
    val filter: ShelfFilter = ShelfFilter.All,
    val search: String = "",
    val page: Int = 0,
    val hasNext: Boolean = false,
    val total: Int? = null,
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val refreshing: Boolean = false,
    val error: String? = null,
    val notice: String? = null,
    val busy: Boolean = false,
    val removed: Boolean = false,
    val drawn: Reading? = null,
)

class ShelfViewModel(private val shelfId: String, private val shelves: ShelfRepository) : ViewModel(), RefreshesOnDataChange {
    private val _state = MutableStateFlow(ShelfState())
    val state: StateFlow<ShelfState> = _state.asStateFlow()
    private var job: Job? = null

    init {
        reload()
    }

    override fun onDataChanged() = reload(refreshing = false)

    fun refresh() = reload(refreshing = true)

    fun onFilter(filter: ShelfFilter) {
        _state.update { it.copy(filter = filter) }
        reload()
    }

    fun onSearch(text: String) {
        _state.update { it.copy(search = text) }
        job?.cancel()
        job = viewModelScope.launch {
            delay(350)
            fetchPage(0, replace = true)
        }
    }

    private fun reload(refreshing: Boolean = false) {
        job?.cancel()
        _state.update { it.copy(loading = it.items.isEmpty(), refreshing = refreshing, error = null) }
        job = viewModelScope.launch {
            runCatching { shelves.shelf(shelfId) }.onSuccess { shelf -> _state.update { it.copy(shelf = shelf) } }
            fetchPage(0, replace = true)
        }
    }

    fun loadMore() {
        val current = _state.value
        if (!current.hasNext || current.loadingMore || current.loading) return
        _state.update { it.copy(loadingMore = true) }
        viewModelScope.launch { fetchPage(current.page + 1, replace = false) }
    }

    private suspend fun fetchPage(page: Int, replace: Boolean) {
        val current = _state.value
        try {
            val result = shelves.books(shelfId, current.filter, page, current.search)
            _state.update {
                it.copy(
                    items = if (replace) result.results else (it.items + result.results).distinctBy { r -> r.id },
                    page = page,
                    hasNext = result.hasNext,
                    total = result.count,
                    loading = false,
                    loadingMore = false,
                    refreshing = false,
                )
            }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (expired: SessionExpired) {
            _state.update { it.copy(loading = false, loadingMore = false, refreshing = false) }
        } catch (error: Throwable) {
            _state.update {
                if (it.items.isEmpty()) it.copy(loading = false, loadingMore = false, refreshing = false, error = error.friendly())
                else it.copy(loadingMore = false, refreshing = false, notice = error.friendly())
            }
        }
    }

    private fun act(success: String?, onDone: () -> Unit = {}, block: suspend () -> Unit) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            val result = runCatching { block() }
            _state.update {
                it.copy(busy = false, notice = result.exceptionOrNull()?.takeIf { e -> e !is SessionExpired }?.friendly() ?: success)
            }
            if (result.isSuccess) onDone()
        }
    }

    fun save(input: ShelfInput, onDone: () -> Unit) = act("Estante salva", onDone) { shelves.save(input) }
    fun order(order: ShelfOrder, onDone: () -> Unit) = act("Estante ordenada por ${order.label.lowercase()}", onDone) { shelves.order(shelfId, order) }
    fun pin() = act(if (_state.value.shelf?.fixado == true) "Estante desafixada" else "Estante fixada") { shelves.pin(shelfId) }
    fun duplicate() = act("Estante duplicada") { shelves.duplicate(shelfId) }
    fun removeDuplicates() = act("Duplicados removidos") { shelves.removeDuplicates(shelfId) }
    fun remove() = act("Estante removida", onDone = { _state.update { it.copy(removed = true) } }) { shelves.remove(shelfId) }
    fun draw(unreadOnly: Boolean) = act(null) {
        val drawn = shelves.randomBook(shelfId, unreadOnly)
        _state.update { it.copy(drawn = drawn, notice = if (drawn == null) "Nenhum livro para sortear" else null) }
    }
    fun consumeDrawn() = _state.update { it.copy(drawn = null) }
    fun consumeNotice() = _state.update { it.copy(notice = null) }
}

private enum class ShelfDialog { Edit, Order, Remove }

@Composable
fun ShelfScreen(
    shelfId: String,
    onBack: () -> Unit,
    onOpenBook: (String) -> Unit,
    onAddBook: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = maratonaViewModel(key = "shelf-$shelfId") { ShelfViewModel(shelfId, it.shelves) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val palette = LocalMaratonaPalette.current
    var menu by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf<ShelfDialog?>(null) }
    var searching by remember { mutableStateOf(false) }
    val grid = rememberLazyGridState()

    NoticeEffect(state.notice, viewModel::consumeNotice)
    LaunchedEffect(state.removed) { if (state.removed) onBack() }
    LaunchedEffect(state.drawn) {
        state.drawn?.let {
            viewModel.consumeDrawn()
            onOpenBook(it.id)
        }
    }
    val nearEnd by remember {
        derivedStateOf {
            val last = grid.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= grid.layoutInfo.totalItemsCount - 6
        }
    }
    LaunchedEffect(nearEnd, state.items.size) { if (nearEnd) viewModel.loadMore() }

    Box(modifier = modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            val shelf = state.shelf
            MaratonaTopBar(
                title = shelf?.nome ?: "Estante",
                subtitle = shelf?.let { "${it.totalLivros} livros · ${it.totalLidos} lidos" },
                leading = { BackAction(onBack) },
                actions = {
                    IconButton(onClick = { searching = !searching }) { Icon(Icons.Rounded.Search, contentDescription = "Buscar na estante") }
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, contentDescription = "Mais opções") }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            val self = shelf?.self != false && shelf?.maratonaId == null
                            DropdownMenuItem(text = { Text("Sortear um livro não lido") }, onClick = { menu = false; viewModel.draw(true) })
                            if (self) {
                                DropdownMenuItem(text = { Text("Editar") }, onClick = { menu = false; dialog = ShelfDialog.Edit })
                                DropdownMenuItem(text = { Text("Ordenar") }, onClick = { menu = false; dialog = ShelfDialog.Order })
                                DropdownMenuItem(text = { Text(if (shelf?.fixado == true) "Desafixar" else "Fixar no topo") }, onClick = { menu = false; viewModel.pin() })
                                DropdownMenuItem(text = { Text("Duplicar estante") }, onClick = { menu = false; viewModel.duplicate() })
                                DropdownMenuItem(text = { Text("Remover livros duplicados") }, onClick = { menu = false; viewModel.removeDuplicates() })
                                DropdownMenuItem(
                                    text = { Text("Remover estante", color = MaterialTheme.colorScheme.error) },
                                    onClick = { menu = false; dialog = ShelfDialog.Remove },
                                )
                            }
                        }
                    }
                },
            )
            if (searching) {
                OutlinedTextField(
                    value = state.search,
                    onValueChange = viewModel::onSearch,
                    placeholder = { Text("Título ou autor") },
                    singleLine = true,
                    colors = formFieldColors(palette.accent),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding, vertical = Dimens.space4),
                )
            }
            SegmentedPicker(
                segments = ShelfFilter.entries.map { Segment(it.label) },
                selected = state.filter.ordinal,
                onSelect = { viewModel.onFilter(ShelfFilter.entries[it]) },
                modifier = Modifier.padding(horizontal = Dimens.screenPadding, vertical = Dimens.space8),
            )
            PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = viewModel::refresh, modifier = Modifier.weight(1f)) {
                when {
                    state.loading && state.items.isEmpty() -> LazyVerticalGrid(
                        columns = GridCells.Adaptive(108.dp),
                        contentPadding = PaddingValues(start = Dimens.screenPadding, end = Dimens.screenPadding, bottom = 96.dp),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.gutter),
                        verticalArrangement = Arrangement.spacedBy(Dimens.space16),
                        userScrollEnabled = false,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(9) { BookPosterSkeleton() }
                    }
                    state.error != null && state.items.isEmpty() -> ErrorState(state.error.orEmpty(), viewModel::refresh)
                    state.items.isEmpty() -> EmptyState(
                        title = if (state.search.isBlank()) "Estante vazia" else "Nada encontrado",
                        message = if (state.search.isBlank()) "Adicione livros pela busca." else "Tente outro termo.",
                    )
                    else -> LazyVerticalGrid(
                        state = grid,
                        columns = GridCells.Adaptive(108.dp),
                        contentPadding = PaddingValues(start = Dimens.screenPadding, end = Dimens.screenPadding, bottom = 96.dp),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.gutter),
                        verticalArrangement = Arrangement.spacedBy(Dimens.space16),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(state.items, key = { it.id }) { item ->
                            BookPoster(reading = item, onClick = { onOpenBook(item.id) })
                        }
                        if (state.loadingMore) {
                            items(3) { BookPosterSkeleton() }
                        }
                    }
                }
            }
        }
        if (state.shelf?.maratonaId == null) {
            ExtendedFloatingActionButton(
                onClick = onAddBook,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Adicionar livro") },
                shape = FabShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.align(Alignment.BottomEnd).padding(Dimens.screenPadding),
            )
        }
    }

    when (dialog) {
        ShelfDialog.Edit -> ShelfEditSheet(
            shelf = state.shelf,
            sending = state.busy,
            onSubmit = { viewModel.save(it) { dialog = null } },
            onDismiss = { dialog = null },
        )
        ShelfDialog.Order -> MaratonaSheet(
            title = "Ordenar estante",
            subtitle = "A nova ordem fica salva na estante, como no site.",
            onDismiss = { dialog = null },
        ) {
            ShelfOrder.entries.filter { it != ShelfOrder.Kept }.forEach { order ->
                Text(
                    order.label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.order(order) { dialog = null } }
                        .padding(vertical = Dimens.space12),
                )
            }
        }
        ShelfDialog.Remove -> ConfirmDialog(
            title = "Remover estante?",
            message = "A estante \"${state.shelf?.nome.orEmpty()}\" e os livros dela serão removidos. Isso não pode ser desfeito.",
            confirmLabel = "Remover",
            destructive = true,
            onConfirm = { dialog = null; viewModel.remove() },
            onDismiss = { dialog = null },
        )
        null -> Unit
    }
}
