package com.archieapps.maratona.ui.feature.book

import androidx.compose.runtime.LaunchedEffect
import com.archieapps.maratona.ui.container
import com.archieapps.maratona.core.data.EventRepository
import kotlinx.coroutines.awaitAll
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import com.archieapps.maratona.ui.component.SkeletonButton
import com.archieapps.maratona.ui.component.SkeletonLabel
import com.archieapps.maratona.ui.component.shimmer
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.archieapps.maratona.core.data.AuthRepository
import com.archieapps.maratona.core.data.ProgressInput
import com.archieapps.maratona.core.data.RatingInput
import com.archieapps.maratona.core.data.ReadingRepository
import com.archieapps.maratona.core.data.ShelfRepository
import com.archieapps.maratona.core.logic.DateText
import com.archieapps.maratona.core.model.Emotions
import com.archieapps.maratona.core.model.HistoryEntry
import com.archieapps.maratona.core.model.Ratings
import com.archieapps.maratona.core.model.Reading
import com.archieapps.maratona.core.model.ReadingMode
import com.archieapps.maratona.core.model.Shelf
import com.archieapps.maratona.core.model.ShelfMembership
import com.archieapps.maratona.ui.LoadViewModel
import com.archieapps.maratona.ui.LoadedContent
import com.archieapps.maratona.ui.component.BackAction
import com.archieapps.maratona.ui.component.ConfirmDialog
import com.archieapps.maratona.ui.component.CoverImage
import com.archieapps.maratona.ui.component.DetailHeroSkeleton
import com.archieapps.maratona.ui.component.FactList
import com.archieapps.maratona.ui.component.MaratonaButton
import com.archieapps.maratona.ui.component.MaratonaCard
import com.archieapps.maratona.ui.component.MaratonaOutlinedButton
import com.archieapps.maratona.ui.component.MaratonaSheet
import com.archieapps.maratona.ui.component.MaratonaTopBar
import com.archieapps.maratona.ui.component.ProgressTrack
import com.archieapps.maratona.ui.component.SectionHeader
import com.archieapps.maratona.ui.component.Segment
import com.archieapps.maratona.ui.component.SegmentedPicker
import com.archieapps.maratona.ui.component.SendingButton
import com.archieapps.maratona.ui.component.SoftBadge
import com.archieapps.maratona.ui.component.formFieldColors
import com.archieapps.maratona.ui.design.Dimens
import com.archieapps.maratona.ui.design.LocalMaratonaPalette
import com.archieapps.maratona.ui.feature.reading.ProgressSheet
import com.archieapps.maratona.ui.feature.reading.RatingSheet
import com.archieapps.maratona.ui.feature.reading.ShelfPickerSheet
import com.archieapps.maratona.ui.maratonaViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

data class BookData(
    val reading: Reading,
    val synopsis: String?,
    val history: List<HistoryEntry>,
    val memberships: List<ShelfMembership>,
    val shelves: List<Shelf>,
    val isCurrent: Boolean,
    val peers: PeerGroup? = null,
)

class BookViewModel(
    private val readingId: String,
    private val reading: ReadingRepository,
    private val shelves: ShelfRepository,
    private val auth: AuthRepository,
    private val events: EventRepository,
) : LoadViewModel<BookData>() {
    var notes by mutableStateOf<List<PeerNote>?>(null)
        private set
    var peerHistory by mutableStateOf<Pair<Peer, List<HistoryEntry>?>?>(null)
        private set
    private var peersJob: Job? = null

    init {
        load()
    }

    private fun loadNotes(group: PeerGroup) {
        peersJob?.cancel()
        peersJob = viewModelScope.launch {
            notes = runCatching { peerNotes(group.peers) }.getOrDefault(emptyList())
        }
    }

    private suspend fun peerNotes(peers: List<Peer>): List<PeerNote> = coroutineScope {
        peers.filter { !it.self && (it.reading.lidas > 0 || it.reading.completo) }
            .take(15)
            .map { peer -> async { runCatching { reading.readingHistory(peer.reading.id).results }.getOrDefault(emptyList()).map { PeerNote(peer, it) } } }
            .awaitAll()
            .flatten()
            .filter { !it.entry.comentario.isNullOrBlank() }
            .sortedByDescending { it.entry.registradoAt }
            .take(30)
    }

    private suspend fun findPeers(item: Reading, profileId: String): PeerGroup? = coroutineScope {
        val editionId = item.edicaoId ?: item.edicao?.id
        val mine = events.myGroupReads(profileId).results.firstOrNull { group ->
            group.desafio?.id == item.id ||
                (editionId != null && (group.desafio?.edicaoId == editionId || group.lc?.desafio?.edicaoId == editionId))
        } ?: return@coroutineScope null
        val slug = mine.lc?.identificador ?: return@coroutineScope null
        val detail = events.groupRead(slug)
        val participants = buildList {
            var page = 0
            while (page < 5) {
                val result = events.participants(detail.id, page)
                addAll(result.results)
                if (!result.hasNext) break
                page++
            }
        }
        val list = participants.mapNotNull { participant ->
            participant.livro?.let { Peer(participant.participante, it, participant.participante?.profileId == profileId) }
        }.distinctBy { it.reading.id }
        PeerGroup(detail.titulo ?: mine.lc.titulo, slug, list, emptyList())
    }

    fun openPeer(peer: Peer) {
        peerHistory = peer to null
        viewModelScope.launch {
            val entries = runCatching { reading.readingHistory(peer.reading.id).results }.getOrDefault(emptyList())
            if (peerHistory?.first == peer) peerHistory = peer to entries
        }
    }

    fun closePeer() {
        peerHistory = null
    }

    override suspend fun fetch(): BookData = coroutineScope {
        val profileId = auth.profileId()
        val item = reading.reading(readingId)
        val editionId = item.edicaoId ?: item.edicao?.id
        val synopsis = async { editionId?.let { runCatching { reading.synopsis(it) }.getOrNull() } }
        val history = async { runCatching { reading.history(profileId, readingId = readingId).results }.getOrDefault(emptyList()) }
        val memberships = async { editionId?.let { runCatching { reading.shelvesContaining(it) }.getOrNull() }.orEmpty() }
        val myShelves = async { runCatching { shelves.shelves(profileId) }.getOrDefault(emptyList()) }
        val me = async { runCatching { reading.me() }.getOrNull() }
        val peers = async { runCatching { findPeers(item, profileId) }.getOrNull() }
        val group = peers.await()
        if (group != null) loadNotes(group)
        BookData(
            reading = item,
            synopsis = synopsis.await()?.takeIf { it.isNotBlank() },
            history = history.await().filter { it.userDesafioId == null || it.userDesafioId == readingId },
            memberships = memberships.await().filter { it.contem },
            shelves = myShelves.await().filter { it.maratonaId == null },
            isCurrent = me.await()?.perfil?.leitura?.id == readingId,
            peers = group,
        )
    }

    fun progress(input: ProgressInput, onDone: () -> Unit) = act(if (input.historyId == null) "Leitura registrada" else "Registro atualizado", onDone) { reading.updateProgress(input) }
    fun rate(input: RatingInput, onDone: () -> Unit) = act(if (input.historyId == null) "Avaliação salva" else "Avaliação atualizada", onDone) { reading.rate(input) }
    fun setCurrent(current: Boolean) = act(if (current) "Agora é sua leitura atual" else "Leitura atual removida") {
        reading.setCurrent(if (current) readingId else null)
    }
    fun removeHistory(entry: HistoryEntry) = act("Registro removido") { reading.removeHistory(entry.id) }
    fun resume() = act("Leitura retomada") { reading.removePause(readingId) }
    fun move(shelfId: String, onDone: () -> Unit) = act("Livro movido", onDone) { shelves.moveBook(readingId, shelfId) }
    fun remove(onDone: () -> Unit) = act("Livro removido da estante", onDone) { shelves.removeBook(readingId) }
    fun fixTotal(mode: ReadingMode, total: Int, onDone: () -> Unit) = act("Total corrigido", onDone) {
        reading.fixTotal(
            readingId,
            mode,
            pages = total.takeIf { mode == ReadingMode.Pages },
            minutes = total.takeIf { mode == ReadingMode.Duration },
        )
    }
}

private enum class BookSheet { Progress, Rating, Move, Total }

@Composable
fun BookScreen(
    readingId: String,
    onBack: () -> Unit,
    onOpenShelf: (String) -> Unit,
    onOpenGroupRead: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = maratonaViewModel(key = "book-$readingId") { BookViewModel(readingId, it.reading, it.shelves, it.auth, it.events) }
    var allNotes by remember { mutableStateOf(false) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val hints = container().hints
    val peersHint = remember(readingId) { hints.count("book.peers.$readingId") }
    val notesHint = remember(readingId) { hints.count("book.notes.$readingId") }
    LaunchedEffect(state.data) {
        state.data?.let { hints.remember("book.peers.$readingId", it.peers?.peers?.size ?: 0) }
    }
    LaunchedEffect(viewModel.notes) {
        viewModel.notes?.let { hints.remember("book.notes.$readingId", it.size.coerceAtMost(3)) }
    }
    val palette = LocalMaratonaPalette.current
    var sheet by remember { mutableStateOf<BookSheet?>(null) }
    var menu by remember { mutableStateOf(false) }
    var confirmRemove by remember { mutableStateOf(false) }
    var removeEntry by remember { mutableStateOf<HistoryEntry?>(null) }
    var editEntry by remember { mutableStateOf<HistoryEntry?>(null) }
    var synopsisOpen by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        MaratonaTopBar(
            title = state.data?.reading?.title ?: "Livro",
            leading = { BackAction(onBack) },
            actions = {
                if (state.data != null) {
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, contentDescription = "Mais opções") }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            val data = state.data
                            DropdownMenuItem(
                                text = { Text(if (data?.isCurrent == true) "Deixar de ser leitura atual" else "Definir como leitura atual") },
                                onClick = { menu = false; viewModel.setCurrent(data?.isCurrent != true) },
                            )
                            DropdownMenuItem(text = { Text("Mover para outra estante") }, onClick = { menu = false; sheet = BookSheet.Move })
                            DropdownMenuItem(text = { Text("Corrigir total") }, onClick = { menu = false; sheet = BookSheet.Total })
                            DropdownMenuItem(
                                text = { Text("Remover da estante", color = MaterialTheme.colorScheme.error) },
                                onClick = { menu = false; confirmRemove = true },
                            )
                        }
                    }
                }
            },
        )
        PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = viewModel::refresh, modifier = Modifier.weight(1f)) {
            LoadedContent(
                state = state,
                onRetry = viewModel::refresh,
                onConsumeNotice = viewModel::consumeNotice,
                placeholder = { BookSkeleton(peers = peersHint, notes = notesHint) },
            ) { data ->
                val item = data.reading
                val edition = item.edicao
                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Dimens.space32)) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding, vertical = Dimens.space8),
                            horizontalArrangement = Arrangement.spacedBy(Dimens.space16),
                        ) {
                            CoverImage(coverUrl = edition?.cover, title = item.title, modifier = Modifier.width(120.dp).height(180.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.space4)) {
                                Text(item.title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
                                edition?.subtitulo?.takeIf { it.isNotBlank() }?.let {
                                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                edition?.authorLine?.takeIf { it.isNotBlank() }?.let {
                                    Text(it, style = MaterialTheme.typography.titleSmall, color = palette.accent)
                                }
                                Spacer(Modifier.height(Dimens.space4))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (data.isCurrent) SoftBadge("Leitura atual", palette.accent)
                                    if (item.completo) SoftBadge("Lido", palette.success)
                                    if (item.pausadoAt != null) SoftBadge("Pausado", palette.warn)
                                    Ratings.of(item.avaliacaoTipo)?.let { SoftBadge("${it.emoji} ${it.label}", Color(it.color)) }
                                }
                            }
                        }
                    }
                    item {
                        MaratonaCard(modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding, vertical = Dimens.space8)) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    if (item.completo) "Lido" else "${item.percent}%",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(Modifier.width(Dimens.space8))
                                Text(
                                    item.summary.substringBefore(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 6.dp),
                                )
                            }
                            Spacer(Modifier.height(Dimens.space8))
                            ProgressTrack(fraction = item.fraction, accent = palette.accent, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(Dimens.space12))
                            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space8)) {
                                if (item.pausadoAt != null) {
                                    MaratonaButton(onClick = viewModel::resume, modifier = Modifier.weight(1f)) { Text("Retomar") }
                                } else {
                                    MaratonaButton(onClick = { sheet = BookSheet.Progress }, modifier = Modifier.weight(1f)) { Text("Registrar leitura") }
                                }
                                MaratonaOutlinedButton(onClick = { sheet = BookSheet.Rating }) { Text("Avaliar") }
                            }
                            item.avaliacaoComentario?.takeIf { it.isNotBlank() }?.let {
                                Spacer(Modifier.height(Dimens.space12))
                                Text("“$it”", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    data.peers?.let { group ->
                        item(key = "peers") {
                            Column {
                                PeersSection(
                                    group = group,
                                    notes = viewModel.notes,
                                    notesHint = notesHint,
                                    myFraction = if (item.completo) 1f else item.fraction,
                                    onOpenGroup = { onOpenGroupRead(group.slug) },
                                    onOpenPeer = viewModel::openPeer,
                                    onShowAllNotes = { allNotes = true },
                                )
                            }
                        }
                    }
                    if (data.memberships.isNotEmpty()) {
                        item { SectionHeader("Nas estantes") }
                        item {
                            FlowRow(
                                modifier = Modifier.padding(horizontal = Dimens.screenPadding),
                                horizontalArrangement = Arrangement.spacedBy(Dimens.space8),
                                verticalArrangement = Arrangement.spacedBy(Dimens.space8),
                            ) {
                                data.memberships.forEach { shelf ->
                                    SoftBadge(
                                        text = shelf.nome,
                                        color = palette.accent,
                                        modifier = Modifier.clickable { onOpenShelf(shelf.id) },
                                    )
                                }
                            }
                        }
                    }
                    data.synopsis?.let { synopsis ->
                        item { SectionHeader("Sinopse") }
                        item {
                            Text(
                                text = synopsis,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = if (synopsisOpen) Int.MAX_VALUE else 6,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .padding(horizontal = Dimens.screenPadding)
                                    .clickable { synopsisOpen = !synopsisOpen },
                            )
                        }
                    }
                    if (edition != null) {
                        item { SectionHeader("Edição") }
                        item {
                            FactList(
                                facts = listOfNotNull(
                                    edition.formatLabel?.let { "Formato" to it },
                                    edition.numeroPaginas?.takeIf { it > 0 }?.let { "Páginas" to it.toString() },
                                    edition.tempoDuracao?.takeIf { it > 0 }?.let { "Duração" to com.archieapps.maratona.core.model.minutes(it.toLong()) },
                                    edition.editoras.firstOrNull()?.let { "Editora" to it.nome },
                                    edition.idioma?.takeIf { it.isNotBlank() }?.let { "Idioma" to it },
                                    edition.publicadoAt?.let { "Publicado" to DateText.numeric(it) },
                                    edition.serie?.takeIf { it.isNotBlank() }?.let { "Série" to (edition.volume?.let { v -> "$it #${v.toString().removeSuffix(".0")}" } ?: it) },
                                    (edition.isbn13 ?: edition.isbn10)?.takeIf { it.isNotBlank() }?.let { "ISBN" to it },
                                ),
                                modifier = Modifier.padding(horizontal = Dimens.screenPadding),
                            )
                        }
                    }
                    item { SectionHeader("Histórico", trailing = data.history.size.takeIf { it > 0 }?.toString()) }
                    if (data.history.isEmpty()) {
                        item {
                            Text(
                                "Nenhum registro ainda.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = Dimens.screenPadding),
                            )
                        }
                    }
                    val deltas = progressDeltas(data.history)
                    data.history.groupBy { DateText.parse(it.registradoAt) }.forEach { (day, entries) ->
                        item(key = "day-$day") { DayDivider(day?.let { DateText.short(it.toString()) } ?: "Sem data") }
                        itemsIndexed(entries, key = { _, entry -> entry.id }) { index, entry ->
                            HistoryRow(
                                entry = entry,
                                onRemove = { removeEntry = entry },
                                onEdit = { editEntry = entry },
                                isLast = index == entries.lastIndex,
                                delta = deltas[entry.id],
                            )
                        }
                    }
                }
            }
        }
    }

    val data = state.data
    val editing = editEntry
    if (data != null && editing != null) {
        if (editing.tipo == "avaliacao") {
            RatingSheet(
                reading = data.reading,
                sending = state.busy,
                editing = editing,
                onSubmit = { viewModel.rate(it) { editEntry = null } },
                onDismiss = { editEntry = null },
            )
        } else {
            ProgressSheet(
                reading = data.reading,
                sending = state.busy,
                editing = editing,
                onSubmit = { viewModel.progress(it) { editEntry = null } },
                onDismiss = { editEntry = null },
            )
        }
    }
    if (data != null) {
        when (sheet) {
            BookSheet.Progress -> ProgressSheet(
                reading = data.reading,
                sending = state.busy,
                onSubmit = { viewModel.progress(it) { sheet = null } },
                onDismiss = { sheet = null },
            )
            BookSheet.Rating -> RatingSheet(
                reading = data.reading,
                sending = state.busy,
                onSubmit = { viewModel.rate(it) { sheet = null } },
                onDismiss = { sheet = null },
            )
            BookSheet.Move -> ShelfPickerSheet(
                title = "Mover para",
                shelves = data.shelves.map { it.id to it.nome },
                checked = setOfNotNull(data.reading.userEstanteId),
                onPick = { viewModel.move(it) { sheet = null } },
                onDismiss = { sheet = null },
            )
            BookSheet.Total -> FixTotalSheet(
                reading = data.reading,
                sending = state.busy,
                onSubmit = { mode, total -> viewModel.fixTotal(mode, total) { sheet = null } },
                onDismiss = { sheet = null },
            )
            null -> Unit
        }
    }

    val group = state.data?.peers
    val loadedNotes = viewModel.notes
    if (allNotes && group != null && loadedNotes != null) {
        PeerNotesSheet(group, loadedNotes, myFraction = state.data?.reading?.let { if (it.completo) 1f else it.fraction } ?: 0f, onDismiss = { allNotes = false })
    }
    viewModel.peerHistory?.let { (peer, entries) ->
        PeerHistorySheet(peer, entries, onDismiss = viewModel::closePeer)
    }
    if (confirmRemove) {
        ConfirmDialog(
            title = "Remover da estante?",
            message = "O livro sai da estante junto com o progresso dele. Isso não pode ser desfeito.",
            confirmLabel = "Remover",
            destructive = true,
            onConfirm = { confirmRemove = false; viewModel.remove(onBack) },
            onDismiss = { confirmRemove = false },
        )
    }
    removeEntry?.let { entry ->
        ConfirmDialog(
            title = "Apagar registro?",
            message = "O registro de ${DateText.short(entry.registradoAt)} (${entry.amount}) será apagado.",
            confirmLabel = "Apagar",
            destructive = true,
            onConfirm = { removeEntry = null; viewModel.removeHistory(entry) },
            onDismiss = { removeEntry = null },
        )
    }
}

@Composable
private fun FixTotalSheet(
    reading: Reading,
    sending: Boolean,
    onSubmit: (ReadingMode, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalMaratonaPalette.current
    var mode by remember { mutableStateOf(if (reading.mode == ReadingMode.Duration) ReadingMode.Duration else ReadingMode.Pages) }
    var total by remember { mutableStateOf(reading.total?.takeIf { reading.mode != ReadingMode.Percent }?.toString().orEmpty()) }
    MaratonaSheet(title = "Corrigir total", subtitle = reading.title, onDismiss = onDismiss) {
        SegmentedPicker(
            segments = listOf(Segment("Páginas"), Segment("Minutos")),
            selected = if (mode == ReadingMode.Pages) 0 else 1,
            onSelect = { mode = if (it == 0) ReadingMode.Pages else ReadingMode.Duration },
        )
        OutlinedTextField(
            value = total,
            onValueChange = { total = it.filter(Char::isDigit) },
            label = { Text(if (mode == ReadingMode.Pages) "Total de páginas" else "Duração total (min)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = formFieldColors(palette.accent),
            modifier = Modifier.fillMaxWidth(),
        )
        SendingButton(
            label = "Salvar",
            sending = sending,
            enabled = (total.toIntOrNull() ?: 0) > 0,
            onClick = { onSubmit(mode, total.toInt()) },
        )
    }
}

@Composable
internal fun BookSkeleton(peers: Int = 0, notes: Int = 0) {
    val type = MaterialTheme.typography
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding, vertical = Dimens.space8),
            horizontalArrangement = Arrangement.spacedBy(Dimens.space16),
        ) {
            Box(Modifier.width(120.dp).height(180.dp).shimmer(Dimens.coverRadius))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.space4)) {
                SkeletonLabel("Título do livro", type.headlineSmall)
                SkeletonLabel("Nome do autor", type.titleSmall)
                Spacer(Modifier.height(Dimens.space4))
                SoftBadge("Leitura atual", palette().accent, Modifier.shimmer(corner = 12.dp))
            }
        }
        MaratonaCard(modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding, vertical = Dimens.space8)) {
            Row(verticalAlignment = Alignment.Bottom) {
                SkeletonLabel("10%", type.headlineMedium)
                Spacer(Modifier.width(Dimens.space8))
                SkeletonLabel("48 de 480 páginas", type.bodySmall, Modifier.padding(bottom = 6.dp))
            }
            Spacer(Modifier.height(Dimens.space8))
            Box(Modifier.fillMaxWidth().height(Dimens.trackHeight).shimmer(2.dp))
            Spacer(Modifier.height(Dimens.space12))
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space8)) {
                SkeletonButton(modifier = Modifier.weight(1f))
                SkeletonButton(width = 84.dp)
            }
        }
        if (peers > 0) PeersSkeleton(peers, notes)
        SectionHeader("Nas estantes")
        SoftBadge("Nome da estante", palette().accent, Modifier.padding(horizontal = Dimens.screenPadding).shimmer(corner = 12.dp))
        SectionHeader("Sinopse")
        Column(Modifier.padding(horizontal = Dimens.screenPadding)) {
            repeat(4) { index ->
                SkeletonLabel(
                    "Uma linha de sinopse com o tamanho de uma linha real",
                    type.bodyMedium,
                    Modifier.fillMaxWidth(if (index == 3) 0.6f else 1f),
                )
            }
        }
    }
}

@Composable
private fun palette() = LocalMaratonaPalette.current
