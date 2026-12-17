package com.archieapps.maratona.ui.feature.search

import com.archieapps.maratona.ui.component.BookRowSkeleton
import com.archieapps.maratona.ui.component.SkeletonLabel
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.archieapps.maratona.core.data.AuthRepository
import com.archieapps.maratona.core.data.ReadingRepository
import com.archieapps.maratona.core.data.ShelfRepository
import com.archieapps.maratona.core.model.CatalogItem
import com.archieapps.maratona.core.model.Shelf
import com.archieapps.maratona.core.model.ShelfMembership
import com.archieapps.maratona.core.model.formatLabel
import com.archieapps.maratona.core.model.minutes
import com.archieapps.maratona.core.net.SessionExpired
import com.archieapps.maratona.ui.component.BackAction
import com.archieapps.maratona.ui.component.BookRow
import com.archieapps.maratona.ui.component.CoverImage
import com.archieapps.maratona.ui.component.EmptyState
import com.archieapps.maratona.ui.component.ListSkeleton
import com.archieapps.maratona.ui.component.LoadingBox
import com.archieapps.maratona.ui.component.MaratonaButton
import com.archieapps.maratona.ui.component.MaratonaOutlinedButton
import com.archieapps.maratona.ui.component.MaratonaSheet
import com.archieapps.maratona.ui.component.MaratonaTopBar
import com.archieapps.maratona.ui.component.NoticeEffect
import com.archieapps.maratona.ui.component.SoftBadge
import com.archieapps.maratona.ui.component.formFieldColors
import com.archieapps.maratona.ui.component.friendly
import com.archieapps.maratona.ui.design.Dimens
import com.archieapps.maratona.ui.design.LocalMaratonaPalette
import com.archieapps.maratona.ui.feature.reading.ShelfPickerSheet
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

data class EditionPreview(
    val item: CatalogItem,
    val synopsis: String? = null,
    val memberships: List<ShelfMembership> = emptyList(),
    val loading: Boolean = true,
)

data class SearchState(
    val query: String = "",
    val results: List<CatalogItem> = emptyList(),
    val total: Int = 0,
    val searching: Boolean = false,
    val error: String? = null,
    val notice: String? = null,
    val shelves: List<Shelf> = emptyList(),
    val preview: EditionPreview? = null,
    val pickingShelf: Boolean = false,
    val busy: Boolean = false,
)

class SearchViewModel(
    private val targetShelfId: String?,
    private val reading: ReadingRepository,
    private val shelves: ShelfRepository,
    private val auth: AuthRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(SearchState())
    val state: StateFlow<SearchState> = _state.asStateFlow()
    private var job: Job? = null

    init {
        viewModelScope.launch {
            val list = runCatching { shelves.shelves(auth.profileId()) }.getOrDefault(emptyList())
            _state.update { it.copy(shelves = list.filter { s -> s.maratonaId == null }) }
        }
    }

    val targetShelf: Shelf?
        get() = _state.value.shelves.firstOrNull { it.id == targetShelfId }

    fun onQuery(text: String) {
        _state.update { it.copy(query = text, error = null) }
        job?.cancel()
        if (text.trim().length < 3) {
            _state.update { it.copy(results = emptyList(), total = 0, searching = false) }
            return
        }
        job = viewModelScope.launch {
            delay(400)
            _state.update { it.copy(searching = true) }
            try {
                val result = reading.catalog(text)
                _state.update { it.copy(results = result.results, total = result.total, searching = false) }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Throwable) {
                _state.update { it.copy(searching = false, error = if (error is SessionExpired) null else error.friendly()) }
            }
        }
    }


    fun open(item: CatalogItem) {
        _state.update { it.copy(preview = EditionPreview(item)) }
        viewModelScope.launch {
            val preview = coroutineScope {
                val synopsis = async { runCatching { reading.synopsis(item.edicaoId) }.getOrNull() }
                val memberships = async { runCatching { reading.shelvesContaining(item.edicaoId) }.getOrDefault(emptyList()) }
                EditionPreview(item, synopsis.await()?.takeIf { it.isNotBlank() }, memberships.await().filter { it.contem }, loading = false)
            }
            _state.update { if (it.preview?.item?.edicaoId == item.edicaoId) it.copy(preview = preview) else it }
        }
    }

    fun close() = _state.update { it.copy(preview = null, pickingShelf = false) }
    fun pickShelf(open: Boolean) = _state.update { it.copy(pickingShelf = open) }

    fun add(shelfId: String = targetShelfId.orEmpty()) {
        val item = _state.value.preview?.item ?: return
        if (shelfId.isBlank() || _state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            val result = runCatching { shelves.addBook(shelfId, item.edicaoId) }
            val name = _state.value.shelves.firstOrNull { it.id == shelfId }?.nome ?: "a estante"
            _state.update {
                it.copy(
                    busy = false,
                    pickingShelf = false,
                    preview = if (result.isSuccess) null else it.preview,
                    notice = result.exceptionOrNull()?.friendly() ?: "Adicionado em $name",
                )
            }
        }
    }

    fun consumeNotice() = _state.update { it.copy(notice = null) }
}

@Composable
fun SearchScreen(
    shelfId: String?,
    onBack: () -> Unit,
    onOpenBook: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = maratonaViewModel(key = "search-$shelfId") { SearchViewModel(shelfId, it.reading, it.shelves, it.auth) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val palette = LocalMaratonaPalette.current
    val focus = remember { FocusRequester() }

    NoticeEffect(state.notice, viewModel::consumeNotice)
    LaunchedEffect(Unit) { focus.requestFocus() }

    Column(modifier.fillMaxSize()) {
        MaratonaTopBar(
            title = "Buscar livros",
            subtitle = viewModel.targetShelf?.let { "Adicionando em ${it.nome}" } ?: "Catálogo do Maratona",
            leading = { BackAction(onBack) },
        )
        OutlinedTextField(
            value = state.query,
            onValueChange = viewModel::onQuery,
            placeholder = { Text("Título, autor ou ISBN") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            colors = formFieldColors(palette.accent),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.screenPadding, vertical = Dimens.space4)
                .focusRequester(focus),
        )
        when {
            state.searching -> Column {
                SkeletonLabel("42 resultados", MaterialTheme.typography.labelMedium, Modifier.padding(horizontal = Dimens.screenPadding, vertical = Dimens.space4))
                repeat(8) { BookRowSkeleton(track = false) }
            }
            state.error != null -> EmptyState(title = "Não consegui buscar", message = state.error.orEmpty())
            state.query.trim().length < 3 -> EmptyState(
                title = "Busque no catálogo",
                message = "Digite pelo menos 3 letras.",
                icon = Icons.Rounded.Search,
            )
            state.results.isEmpty() -> EmptyState(title = "Nada encontrado", message = "Tente outro termo ou o ISBN.", icon = Icons.Rounded.Search)
            else -> LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Dimens.space32)) {
                item {
                    Text(
                        if (state.total > state.results.size) "Mostrando ${state.results.size} de ${state.total}. Refine a busca para achar mais." else "${state.total} resultados",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.inkFaint,
                        modifier = Modifier.padding(horizontal = Dimens.screenPadding, vertical = Dimens.space4),
                    )
                }
                items(state.results, key = { it.edicaoId }) { item ->
                    BookRow(
                        title = item.titulo,
                        subtitle = item.autor,
                        detail = catalogDetail(item),
                        coverUrl = item.cover,
                        onClick = { viewModel.open(item) },
                    )
                }
            }
        }
    }

    val preview = state.preview
    if (preview != null && !state.pickingShelf) {
        EditionSheet(
            preview = preview,
            targetName = viewModel.targetShelf?.nome,
            busy = state.busy,
            onAddToTarget = { viewModel.add() },
            onChooseShelf = { viewModel.pickShelf(true) },
            onOpenBook = { id -> viewModel.close(); onOpenBook(id) },
            onDismiss = viewModel::close,
        )
    }
    if (preview != null && state.pickingShelf) {
        ShelfPickerSheet(
            title = "Adicionar em",
            subtitle = preview.item.titulo,
            shelves = state.shelves.map { it.id to it.nome },
            checked = preview.memberships.map { it.id }.toSet(),
            onPick = { viewModel.add(it) },
            onDismiss = { viewModel.pickShelf(false) },
        )
    }
}

fun catalogDetail(item: CatalogItem): String = listOfNotNull(
    formatLabel(item.formato),
    item.paginas?.takeIf { it > 0 }?.let { "$it págs." },
    item.minutos?.takeIf { it > 0 }?.let { minutes(it.toLong()) },
    item.editoras.firstOrNull()?.nome,
    item.publicadoAt?.take(4),
    item.idioma,
).joinToString(" · ")

@Composable
private fun EditionSheet(
    preview: EditionPreview,
    targetName: String?,
    busy: Boolean,
    onAddToTarget: () -> Unit,
    onChooseShelf: () -> Unit,
    onOpenBook: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalMaratonaPalette.current
    val item = preview.item
    MaratonaSheet(title = item.titulo, subtitle = item.autor, onDismiss = onDismiss) {
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space16)) {
            CoverImage(coverUrl = item.cover, title = item.titulo, modifier = Modifier.width(96.dp).height(144.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.space4)) {
                Text(catalogDetail(item), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                item.serie?.takeIf { it.isNotBlank() }?.let {
                    Text("Série: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                preview.memberships.forEach { shelf ->
                    SoftBadge("Em ${shelf.nome}", palette.success)
                }
            }
        }
        if (preview.loading) {
            Column {
                repeat(5) { index ->
                    SkeletonLabel(
                        "Uma linha de sinopse com o tamanho de uma linha real",
                        MaterialTheme.typography.bodyMedium,
                        Modifier.fillMaxWidth(if (index == 4) 0.55f else 1f),
                    )
                }
            }
        } else {
            preview.synopsis?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 8,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        val existing = preview.memberships.firstOrNull { it.desafioId != null }
        if (existing?.desafioId != null) {
            MaratonaOutlinedButton(onClick = { onOpenBook(existing.desafioId) }, modifier = Modifier.fillMaxWidth()) { Text("Abrir meu livro") }
        }
        if (targetName != null) {
            MaratonaButton(onClick = onAddToTarget, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Adicionar em $targetName") }
            MaratonaOutlinedButton(onClick = onChooseShelf, modifier = Modifier.fillMaxWidth()) { Text("Outra estante") }
        } else {
            MaratonaButton(onClick = onChooseShelf, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Adicionar a uma estante") }
        }
    }
}
