package com.archieapps.maratona.ui.feature.shelves

import com.archieapps.maratona.ui.component.SkeletonLabel
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.RowScope
import androidx.lifecycle.viewModelScope
import com.archieapps.maratona.core.data.ShelfFilter
import com.archieapps.maratona.core.model.Reading
import com.archieapps.maratona.ui.component.CoverImage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.archieapps.maratona.ui.component.shimmer
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.text.font.FontWeight
import com.archieapps.maratona.ui.design.LilacSoft
import com.archieapps.maratona.ui.component.CountPill
import com.archieapps.maratona.ui.component.ShelfFrame
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.archieapps.maratona.core.data.AuthRepository
import com.archieapps.maratona.core.data.ShelfInput
import com.archieapps.maratona.core.data.ShelfRepository
import com.archieapps.maratona.core.model.Shelf
import com.archieapps.maratona.ui.LoadViewModel
import com.archieapps.maratona.ui.LoadedContent
import com.archieapps.maratona.ui.component.BarAction
import com.archieapps.maratona.ui.component.EmptyState
import com.archieapps.maratona.ui.component.ListSkeleton
import com.archieapps.maratona.ui.component.MaratonaCard
import com.archieapps.maratona.ui.component.MaratonaTopBar
import com.archieapps.maratona.ui.component.ProgressTrack
import com.archieapps.maratona.ui.design.Dimens
import com.archieapps.maratona.ui.design.FabShape
import com.archieapps.maratona.ui.design.LocalMaratonaPalette
import com.archieapps.maratona.ui.maratonaViewModel

class ShelvesViewModel(private val shelves: ShelfRepository, private val auth: AuthRepository) : LoadViewModel<List<Shelf>>() {
    init {
        load()
    }

    private val loader = ShelfPreviewLoader(shelves, viewModelScope)
    val previews: StateFlow<Map<String, List<Reading>>> = loader.previews

    override suspend fun fetch(): List<Shelf> {
        val list = shelves.shelves(auth.profileId()).sortedWith(compareByDescending<Shelf> { it.fixado }.thenBy { it.indice ?: Int.MAX_VALUE })
        loader.load(list)
        return list
    }

    fun save(input: ShelfInput, onDone: () -> Unit) = act("Estante criada", onDone) { shelves.save(input) }
}

@Composable
fun ShelvesScreen(
    onOpenShelf: (String) -> Unit,
    onOpenCollections: () -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = maratonaViewModel { ShelvesViewModel(it.shelves, it.auth) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val previews by viewModel.previews.collectAsStateWithLifecycle()
    var creating by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = viewModel::refresh, modifier = Modifier.fillMaxSize()) {
            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
                item {
                    val data = state.data
                    MaratonaTopBar(
                        title = "Estantes",
                        subtitle = data?.let { list -> "${list.size} estantes · ${list.sumOf { it.totalLivros }} livros" },
                        large = true,
                        actions = {
                            BarAction(Icons.Rounded.Search, "Buscar livros", onOpenSearch)
                            BarAction(Icons.Rounded.CollectionsBookmark, "Coleções", onOpenCollections)
                        },
                    )
                }
                item {
                    LoadedContent(
                        state = state,
                        onRetry = viewModel::refresh,
                        onConsumeNotice = viewModel::consumeNotice,
                        placeholder = { ShelvesSkeleton() },
                    ) { list ->
                        if (list.isEmpty()) {
                            EmptyState(
                                title = "Nenhuma estante",
                                message = "Crie uma estante para organizar seus livros.",
                                actionLabel = "Nova estante",
                                onAction = { creating = true },
                            )
                        }
                    }
                }
                items(state.data.orEmpty(), key = { it.id }) { shelf ->
                    ShelfCard(shelf = shelf, preview = previews[shelf.id], onClick = { onOpenShelf(shelf.id) })
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = { creating = true },
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text("Nova estante") },
            shape = FabShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.align(Alignment.BottomEnd).padding(Dimens.screenPadding),
        )
    }

    if (creating) {
        ShelfEditSheet(
            shelf = null,
            sending = state.busy,
            onSubmit = { viewModel.save(it) { creating = false } },
            onDismiss = { creating = false },
        )
    }
}

@Composable
fun ShelfCard(shelf: Shelf, onClick: () -> Unit, modifier: Modifier = Modifier, preview: List<Reading>? = null) {
    val palette = LocalMaratonaPalette.current
    val color = cssColor(shelf.corBorda)
    ShelfFrame(
        modifier = modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding, vertical = 6.dp),
        onClick = onClick,
        color = color,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                shelf.nome,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (shelf.fixado) Icon(Icons.Rounded.PushPin, contentDescription = "Fixada", tint = palette.accent, modifier = Modifier.size(14.dp))
            if (shelf.visibilidade == "secreto") Icon(Icons.Rounded.Lock, contentDescription = "Secreta", tint = palette.inkFaint, modifier = Modifier.size(14.dp))
        }
        Spacer(Modifier.height(Dimens.space8))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CountPill(if (shelf.totalLidos == 1) "1 lido" else "${shelf.totalLidos} lidos", color = LilacSoft)
            CountPill(if (shelf.totalLivros == 1) "1 livro" else "${shelf.totalLivros} livros")
        }
        if (shelf.totalLivros > 0) {
            CoverStrip(total = shelf.totalLivros, books = preview, modifier = Modifier.padding(top = Dimens.space12))
            ProgressTrack(
                fraction = shelf.totalLidos / shelf.totalLivros.toFloat(),
                accent = color,
                modifier = Modifier.fillMaxWidth().padding(top = Dimens.space12),
            )
        }
    }
}

@Composable
fun ShelvesSkeleton() {
    Column {
        repeat(3) {
            ShelfFrame(
                modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding, vertical = 6.dp),
                color = LocalMaratonaPalette.current.hairline,
            ) {
                SkeletonLabel("Nome da estante", MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                Spacer(Modifier.height(Dimens.space8))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CountPill("0 lidos", Modifier.shimmer(corner = 10.dp))
                    CountPill("10 livros", Modifier.shimmer(corner = 10.dp))
                }
                CoverStrip(total = PREVIEW_SLOTS, books = null, modifier = Modifier.padding(top = Dimens.space12))
                Box(Modifier.fillMaxWidth().padding(top = Dimens.space12).height(Dimens.trackHeight).shimmer(2.dp))
            }
        }
    }
}

const val PREVIEW_SLOTS = 6

class ShelfPreviewLoader(private val shelves: ShelfRepository, private val scope: CoroutineScope) {
    private val _previews = MutableStateFlow<Map<String, List<Reading>>>(emptyMap())
    val previews: StateFlow<Map<String, List<Reading>>> = _previews.asStateFlow()

    fun load(list: List<Shelf>) {
        list.filter { it.totalLivros > 0 }.forEach { shelf ->
            scope.launch {
                val books = runCatching { shelves.books(shelf.id, ShelfFilter.All, page = 0, limit = PREVIEW_SLOTS).results }.getOrNull()
                if (books != null) _previews.update { it + (shelf.id to books) }
            }
        }
    }
}

@Composable
fun CoverStrip(total: Int, books: List<Reading>?, modifier: Modifier = Modifier) {
    val palette = LocalMaratonaPalette.current
    val overflow = total > PREVIEW_SLOTS
    val covers = if (overflow) PREVIEW_SLOTS - 1 else minOf(total, PREVIEW_SLOTS)
    val shape = RoundedCornerShape(6.dp)
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.space8)) {
        repeat(covers) { index ->
            val book = books?.getOrNull(index)
            when {
                books == null -> CoverSlot { Box(Modifier.fillMaxSize().shimmer(6.dp)) }
                book != null -> CoverSlot {
                    CoverImage(coverUrl = book.edicao?.cover, title = book.title, modifier = Modifier.fillMaxSize(), shape = shape)
                }
                else -> CoverSlot { EmptySlot() }
            }
        }
        if (overflow) {
            CoverSlot {
                Box(
                    modifier = Modifier.fillMaxSize().clip(shape).background(palette.accentWash),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "+${total - covers}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.accentInk,
                    )
                }
            }
        }
        repeat(PREVIEW_SLOTS - covers - if (overflow) 1 else 0) { CoverSlot { EmptySlot() } }
    }
}

@Composable
private fun RowScope.CoverSlot(content: @Composable () -> Unit) {
    Box(Modifier.weight(1f).aspectRatio(2f / 3f)) { content() }
}

@Composable
private fun EmptySlot() {
    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(6.dp)).background(LocalMaratonaPalette.current.hairline.copy(alpha = 0.35f)))
}
