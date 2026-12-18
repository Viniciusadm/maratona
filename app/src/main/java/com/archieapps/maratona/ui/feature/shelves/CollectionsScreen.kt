package com.archieapps.maratona.ui.feature.shelves

import com.archieapps.maratona.core.model.Reading
import kotlinx.coroutines.flow.StateFlow
import androidx.lifecycle.viewModelScope
import com.archieapps.maratona.ui.component.SkeletonLabel
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.archieapps.maratona.core.data.AuthRepository
import com.archieapps.maratona.core.data.CollectionInput
import com.archieapps.maratona.core.data.ShelfRepository
import com.archieapps.maratona.core.model.Collection
import com.archieapps.maratona.core.model.Shelf
import com.archieapps.maratona.core.model.ShelfMembership
import com.archieapps.maratona.core.model.Visibility
import com.archieapps.maratona.ui.LoadViewModel
import com.archieapps.maratona.ui.LoadedContent
import com.archieapps.maratona.ui.component.BackAction
import com.archieapps.maratona.ui.component.ConfirmDialog
import com.archieapps.maratona.ui.component.EmptyState
import com.archieapps.maratona.ui.component.ListSkeleton
import com.archieapps.maratona.ui.component.MaratonaCard
import com.archieapps.maratona.ui.component.MaratonaSheet
import com.archieapps.maratona.ui.component.MaratonaTopBar
import com.archieapps.maratona.ui.component.SendingButton
import com.archieapps.maratona.ui.design.Dimens
import com.archieapps.maratona.ui.design.FabShape
import com.archieapps.maratona.ui.design.LocalMaratonaPalette
import com.archieapps.maratona.ui.maratonaViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

class CollectionsViewModel(private val shelves: ShelfRepository, private val auth: AuthRepository) : LoadViewModel<List<Collection>>() {
    init {
        load()
    }

    override suspend fun fetch(): List<Collection> = shelves.collections(auth.profileId())

    fun save(input: CollectionInput, onDone: () -> Unit) = act("Coleção criada", onDone) { shelves.saveCollection(input) }
}

@Composable
fun CollectionsScreen(onBack: () -> Unit, onOpen: (String) -> Unit, modifier: Modifier = Modifier) {
    val viewModel = maratonaViewModel { CollectionsViewModel(it.shelves, it.auth) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    var creating by remember { mutableStateOf(false) }

    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            MaratonaTopBar(title = "Coleções", subtitle = "Grupos de estantes", leading = { BackAction(onBack) })
            PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = viewModel::refresh, modifier = Modifier.weight(1f)) {
                LoadedContent(state, viewModel::refresh, viewModel::consumeNotice, placeholder = { CollectionsSkeleton() }) { list ->
                    if (list.isEmpty()) {
                        EmptyState(
                            title = "Nenhuma coleção",
                            message = "Coleções juntam várias estantes, como \"Lidos em 2026\" ou \"Fantasia\".",
                            actionLabel = "Nova coleção",
                            onAction = { creating = true },
                        )
                    } else {
                        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
                            items(list, key = { it.id }) { collection ->
                                MaratonaCard(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding, vertical = 6.dp),
                                    onClick = { onOpen(collection.id) },
                                ) {
                                    Text(collection.nome, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                    val parts = listOfNotNull(
                                        collection.totalEstantes?.let { "$it estantes" },
                                        collection.totalLivros?.let { "$it livros" },
                                        Visibility.of(collection.visibilidade).label,
                                    )
                                    Text(parts.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    collection.descricao?.takeIf { it.isNotBlank() }?.let {
                                        Text(it, style = MaterialTheme.typography.bodySmall, color = LocalMaratonaPalette.current.inkFaint)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = { creating = true },
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text("Nova coleção") },
            shape = FabShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.align(Alignment.BottomEnd).padding(Dimens.screenPadding),
        )
    }

    if (creating) {
        CollectionEditSheet(null, state.busy, onSubmit = { viewModel.save(it) { creating = false } }, onDismiss = { creating = false })
    }
}

data class CollectionData(val collection: Collection?, val shelves: List<Shelf>, val memberships: List<ShelfMembership>)

class CollectionViewModel(private val collectionId: String, private val repository: ShelfRepository) : LoadViewModel<CollectionData>() {
    var removed by mutableStateOf(false)
        private set
    private val loader = ShelfPreviewLoader(repository, viewModelScope)
    val previews: StateFlow<Map<String, List<Reading>>> = loader.previews

    init {
        load()
    }

    override suspend fun fetch(): CollectionData = coroutineScope {
        val collection = async { runCatching { repository.collection(collectionId) }.getOrNull() }
        val shelves = async { runCatching { repository.collectionShelves(collectionId) }.getOrDefault(emptyList()) }
        val memberships = async { repository.shelvesOfCollection(collectionId) }
        val linked = memberships.await()
        val shelfList = shelves.await().ifEmpty {
            linked.filter { it.contem }.map { Shelf(id = it.id, nome = it.nome) }
        }
        loader.load(shelfList)
        CollectionData(collection.await(), shelfList, linked)
    }

    fun save(input: CollectionInput, onDone: () -> Unit) = act("Coleção salva", onDone) { repository.saveCollection(input) }
    fun link(ids: List<String>, onDone: () -> Unit) = act("Estantes atualizadas", onDone) { repository.linkShelves(collectionId, ids) }
    fun remove() = act("Coleção removida", onDone = { removed = true }) { repository.removeCollection(collectionId) }
}

@Composable
fun CollectionScreen(collectionId: String, onBack: () -> Unit, onOpenShelf: (String) -> Unit, modifier: Modifier = Modifier) {
    val viewModel = maratonaViewModel(key = "collection-$collectionId") { CollectionViewModel(collectionId, it.shelves) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val previews by viewModel.previews.collectAsStateWithLifecycle()
    var menu by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var linking by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf(false) }

    if (viewModel.removed) {
        androidx.compose.runtime.LaunchedEffect(Unit) { onBack() }
    }

    Column(modifier.fillMaxSize()) {
        MaratonaTopBar(
            title = state.data?.collection?.nome ?: "Coleção",
            subtitle = state.data?.collection?.descricao,
            leading = { BackAction(onBack) },
            actions = {
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, contentDescription = "Mais opções") }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("Escolher estantes") }, onClick = { menu = false; linking = true })
                        DropdownMenuItem(text = { Text("Editar") }, onClick = { menu = false; editing = true })
                        DropdownMenuItem(
                            text = { Text("Remover coleção", color = MaterialTheme.colorScheme.error) },
                            onClick = { menu = false; removing = true },
                        )
                    }
                }
            },
        )
        PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = viewModel::refresh, modifier = Modifier.weight(1f)) {
            LoadedContent(state, viewModel::refresh, viewModel::consumeNotice, placeholder = { ShelvesSkeleton() }) { data ->
                if (data.shelves.isEmpty()) {
                    EmptyState(
                        title = "Coleção vazia",
                        message = "Escolha as estantes que fazem parte desta coleção.",
                        actionLabel = "Escolher estantes",
                        onAction = { linking = true },
                    )
                } else {
                    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Dimens.space32)) {
                        items(data.shelves, key = { it.id }) { shelf -> ShelfCard(shelf = shelf, preview = previews[shelf.id], onClick = { onOpenShelf(shelf.id) }) }
                    }
                }
            }
        }
    }

    val data = state.data
    if (editing) {
        CollectionEditSheet(data?.collection, state.busy, onSubmit = { viewModel.save(it) { editing = false } }, onDismiss = { editing = false })
    }
    if (linking && data != null) {
        LinkShelvesSheet(
            memberships = data.memberships,
            sending = state.busy,
            onSubmit = { viewModel.link(it) { linking = false } },
            onDismiss = { linking = false },
        )
    }
    if (removing) {
        ConfirmDialog(
            title = "Remover coleção?",
            message = "As estantes continuam existindo; só a coleção é apagada.",
            confirmLabel = "Remover",
            destructive = true,
            onConfirm = { removing = false; viewModel.remove() },
            onDismiss = { removing = false },
        )
    }
}

@Composable
private fun LinkShelvesSheet(
    memberships: List<ShelfMembership>,
    sending: Boolean,
    onSubmit: (List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalMaratonaPalette.current
    var chosen by remember { mutableStateOf(memberships.filter { it.contem }.map { it.id }.toSet()) }
    MaratonaSheet(title = "Estantes da coleção", onDismiss = onDismiss) {
        memberships.filter { !it.event }.forEach { shelf ->
            val checked = shelf.id in chosen
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable { chosen = if (checked) chosen - shelf.id else chosen + shelf.id }
                    .padding(horizontal = Dimens.space12, vertical = Dimens.space4),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.space8),
            ) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = { chosen = if (checked) chosen - shelf.id else chosen + shelf.id },
                    colors = CheckboxDefaults.colors(checkedColor = palette.accent),
                )
                Text(shelf.nome, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            }
        }
        SendingButton(label = "Salvar", sending = sending, onClick = { onSubmit(chosen.toList()) })
    }
}

@Composable
internal fun CollectionsSkeleton() {
    val type = MaterialTheme.typography
    Column {
        repeat(4) {
            MaratonaCard(modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding, vertical = 6.dp)) {
                SkeletonLabel("Nome da coleção", type.titleMedium)
                SkeletonLabel("3 estantes · 40 livros · Pública", type.bodySmall)
            }
        }
    }
}
