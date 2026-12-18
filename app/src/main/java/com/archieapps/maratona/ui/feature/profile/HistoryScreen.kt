package com.archieapps.maratona.ui.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.archieapps.maratona.core.data.AuthRepository
import com.archieapps.maratona.core.data.HistoryFilter
import com.archieapps.maratona.core.data.ProgressInput
import com.archieapps.maratona.core.data.RatingInput
import com.archieapps.maratona.core.data.ReadingRepository
import com.archieapps.maratona.core.logic.DateText
import com.archieapps.maratona.core.model.Emotions
import com.archieapps.maratona.core.model.HistoryEntry
import com.archieapps.maratona.core.model.Ratings
import com.archieapps.maratona.core.model.Visibility
import com.archieapps.maratona.ui.LoadViewModel
import com.archieapps.maratona.ui.LoadedContent
import com.archieapps.maratona.ui.component.BackAction
import com.archieapps.maratona.ui.component.BarAction
import com.archieapps.maratona.ui.component.ConfirmDialog
import com.archieapps.maratona.ui.component.DateField
import com.archieapps.maratona.ui.component.EmptyState
import com.archieapps.maratona.ui.component.FormToggle
import com.archieapps.maratona.ui.component.MaratonaButton
import com.archieapps.maratona.ui.component.MaratonaCard
import com.archieapps.maratona.ui.component.MaratonaOutlinedButton
import com.archieapps.maratona.ui.component.MaratonaSheet
import com.archieapps.maratona.ui.component.MaratonaTopBar
import com.archieapps.maratona.ui.component.Segment
import com.archieapps.maratona.ui.component.SegmentedPicker
import com.archieapps.maratona.ui.component.SelectableChip
import com.archieapps.maratona.ui.component.chart.ChartLegend
import com.archieapps.maratona.ui.component.chart.StackedBar
import com.archieapps.maratona.ui.component.chart.StackedBarSeries
import com.archieapps.maratona.ui.component.formFieldColors
import com.archieapps.maratona.ui.design.Dimens
import com.archieapps.maratona.ui.design.Ember
import com.archieapps.maratona.ui.design.LocalMaratonaPalette
import com.archieapps.maratona.ui.feature.book.DayDivider
import com.archieapps.maratona.ui.feature.book.HistoryRow
import com.archieapps.maratona.ui.feature.book.HistoryTimelineSkeleton
import com.archieapps.maratona.ui.feature.reading.EmotionPicker
import com.archieapps.maratona.ui.feature.reading.ProgressSheet
import com.archieapps.maratona.ui.feature.reading.RatingSheet
import com.archieapps.maratona.ui.maratonaViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

data class HistoryData(val entries: List<HistoryEntry>, val page: Int, val hasNext: Boolean, val total: Int, val loadingMore: Boolean = false)

private val kinds = listOf("" to "Todos", "atualizacao" to "Progresso", "avaliacao" to "Avaliações", "pausa" to "Pausas")

class HistoryViewModel(private val reading: ReadingRepository, private val auth: AuthRepository) : LoadViewModel<HistoryData>() {
    private val _filter = MutableStateFlow(HistoryFilter())
    val filter: StateFlow<HistoryFilter> = _filter.asStateFlow()
    private val _newestFirst = MutableStateFlow(true)
    val newestFirst: StateFlow<Boolean> = _newestFirst.asStateFlow()
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()
    private var typing: Job? = null

    init {
        load()
    }

    override suspend fun fetch(): HistoryData {
        val first = reading.filteredHistory(auth.profileId(), _filter.value, _newestFirst.value, 0)
        return HistoryData(first.results, 0, first.hasNext, first.count)
    }

    fun applyFilter(filter: HistoryFilter) {
        if (filter == _filter.value) return
        _filter.value = filter
        reload()
    }

    fun onQuery(text: String) {
        _query.value = text
        typing?.cancel()
        typing = viewModelScope.launch {
            delay(450)
            applyFilter(_filter.value.copy(book = text.trim()))
        }
    }

    fun clearAll() {
        typing?.cancel()
        _query.value = ""
        applyFilter(HistoryFilter())
    }

    fun toggleOrder() {
        _newestFirst.value = !_newestFirst.value
        reload()
    }

    fun loadMore() {
        val data = state.value.data ?: return
        if (!data.hasNext || data.loadingMore) return
        updateData { it.copy(loadingMore = true) }
        act {
            val next = reading.filteredHistory(auth.profileId(), _filter.value, _newestFirst.value, data.page + 1)
            updateData {
                it.copy(
                    entries = (it.entries + next.results).distinctBy { e -> e.id },
                    page = data.page + 1,
                    hasNext = next.hasNext,
                    loadingMore = false,
                )
            }
        }
    }

    fun remove(entry: HistoryEntry) = act("Registro removido") { reading.removeHistory(entry.id) }
    fun progress(input: ProgressInput, onDone: () -> Unit) = act("Registro atualizado", onDone) { reading.updateProgress(input) }
    fun rate(input: RatingInput, onDone: () -> Unit) = act("Avaliação atualizada", onDone) { reading.rate(input) }
}

private val monthLabel = DateTimeFormatter.ofPattern("MMM", Locale("pt", "BR"))
private val dayLabel = DateTimeFormatter.ofPattern("dd/MM/yy")

private fun shortDate(iso: String): String = runCatching { LocalDate.parse(iso).format(dayLabel) }.getOrDefault(iso)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryScreen(onBack: () -> Unit, onOpenBook: (String) -> Unit, modifier: Modifier = Modifier) {
    val viewModel = maratonaViewModel { HistoryViewModel(it.reading, it.auth) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val newestFirst by viewModel.newestFirst.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val palette = LocalMaratonaPalette.current
    val list = rememberLazyListState()
    var removing by remember { mutableStateOf<HistoryEntry?>(null) }
    var editing by remember { mutableStateOf<HistoryEntry?>(null) }
    var filtering by remember { mutableStateOf(false) }
    val nearEnd by remember {
        derivedStateOf { (list.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) >= list.layoutInfo.totalItemsCount - 4 }
    }
    LaunchedEffect(nearEnd, state.data?.entries?.size) { if (nearEnd) viewModel.loadMore() }

    Column(modifier.fillMaxSize()) {
        MaratonaTopBar(
            title = "Histórico",
            subtitle = state.data?.let { if (it.total == 1) "1 registro" else "${it.total} registros" },
            leading = { BackAction(onBack) },
            actions = {
                BarAction(Icons.Rounded.SwapVert, if (newestFirst) "Mostrar mais antigos primeiro" else "Mostrar mais recentes primeiro", viewModel::toggleOrder)
                BarAction(Icons.Rounded.Tune, "Filtros", { filtering = true }, badge = filter.advancedCount > 0)
            },
        )
        OutlinedTextField(
            value = query,
            onValueChange = viewModel::onQuery,
            placeholder = { Text("Buscar livro ou autoria") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = if (query.isNotEmpty()) ({
                IconButton(onClick = { viewModel.onQuery("") }) { Icon(Icons.Rounded.Close, contentDescription = "Limpar busca") }
            }) else null,
            singleLine = true,
            colors = formFieldColors(palette.accent),
            modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding, vertical = Dimens.space4),
        )
        SegmentedPicker(
            segments = kinds.map { Segment(it.second) },
            selected = kinds.indexOfFirst { it.first == filter.kind }.coerceAtLeast(0),
            onSelect = { viewModel.applyFilter(filter.copy(kind = kinds[it].first)) },
            modifier = Modifier.padding(horizontal = Dimens.screenPadding, vertical = Dimens.space4),
        )
        if (filter.advancedCount > 0) {
            ActiveFilters(filter = filter, onChange = viewModel::applyFilter, onClear = viewModel::clearAll)
        }
        Text(
            if (newestFirst) "Mais recentes primeiro" else "Mais antigos primeiro",
            style = MaterialTheme.typography.labelSmall,
            color = palette.inkFaint,
            modifier = Modifier.padding(horizontal = Dimens.screenPadding, vertical = Dimens.space4),
        )
        PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = viewModel::refresh, modifier = Modifier.weight(1f)) {
            LoadedContent(state, viewModel::refresh, viewModel::consumeNotice, placeholder = { HistorySkeleton(withChart = filter.isDefault && newestFirst) }) { data ->
                if (data.entries.isEmpty()) {
                    if (filter.isDefault) {
                        EmptyState(title = "Nenhum registro", message = "Registre sua leitura para ver o histórico aqui.")
                    } else {
                        EmptyState(
                            title = "Nenhum registro encontrado",
                            message = "Nada combina com esses filtros.",
                            actionLabel = "Limpar filtros",
                            onAction = viewModel::clearAll,
                        )
                    }
                } else {
                    LazyColumn(state = list, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Dimens.space32)) {
                        if (filter.isDefault && newestFirst) {
                            item { MonthlyChart(data) }
                        }
                        val groups = data.entries.groupBy { DateText.parse(it.registradoAt) ?: LocalDate.MIN }
                        groups.forEach { (day, entries) ->
                            item(key = "day-$day") { DayDivider(if (day == LocalDate.MIN) "Sem data" else DateText.short(day.toString())) }
                            itemsIndexed(entries, key = { _, entry -> entry.id }) { index, entry ->
                                HistoryRow(
                                    entry = entry,
                                    isLast = index == entries.lastIndex,
                                    title = entry.userDesafio?.title,
                                    coverUrl = entry.userDesafio?.edicao?.cover,
                                    onRemove = { removing = entry },
                                    onEdit = entry.userDesafio?.let { { editing = entry } },
                                    onClick = entry.userDesafio?.id?.let { id -> { onOpenBook(id) } },
                                )
                            }
                        }
                        if (data.loadingMore) item { Column { HistoryTimelineSkeleton(rows = 2, withTitle = true) } }
                    }
                }
            }
        }
    }

    if (filtering) {
        HistoryFilterSheet(
            current = filter,
            onApply = { viewModel.applyFilter(it); filtering = false },
            onDismiss = { filtering = false },
        )
    }
    editing?.let { entry ->
        val book = entry.userDesafio
        if (book != null) {
            if (entry.tipo == "avaliacao") {
                RatingSheet(
                    reading = book,
                    sending = state.busy,
                    editing = entry,
                    onSubmit = { viewModel.rate(it) { editing = null } },
                    onDismiss = { editing = null },
                )
            } else {
                ProgressSheet(
                    reading = book,
                    sending = state.busy,
                    editing = entry,
                    onSubmit = { viewModel.progress(it) { editing = null } },
                    onDismiss = { editing = null },
                )
            }
        }
    }
    removing?.let { entry ->
        ConfirmDialog(
            title = "Apagar registro?",
            message = "${entry.userDesafio?.title.orEmpty()} · ${entry.amount}",
            confirmLabel = "Apagar",
            destructive = true,
            onConfirm = { removing = null; viewModel.remove(entry) },
            onDismiss = { removing = null },
        )
    }
}

@Composable
private fun MonthlyChart(data: HistoryData) {
    val palette = LocalMaratonaPalette.current
    val now = YearMonth.now()
    val months = (5 downTo 0).map { now.minusMonths(it.toLong()) }
    val byMonth = data.entries.groupBy { entry -> DateText.parse(entry.registradoAt)?.let { YearMonth.from(it) } }
    val bars = months.map { month ->
        val entries = byMonth[month].orEmpty()
        StackedBar(
            label = month.atDay(1).format(monthLabel).replace(".", ""),
            parts = listOf(
                palette.accent to entries.count { it.tipo != "avaliacao" && !it.completo },
                palette.success to entries.count { it.completo && it.tipo != "avaliacao" },
                Ember to entries.count { it.tipo == "avaliacao" },
            ),
        )
    }
    MaratonaCard(modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding, vertical = Dimens.space8)) {
        Text("Registros por mês", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        StackedBarSeries(bars = bars, modifier = Modifier.padding(top = Dimens.space12), barHeight = 120)
        ChartLegend(
            entries = listOf("Progresso" to palette.accent, "Terminou" to palette.success, "Avaliação" to Ember),
            modifier = Modifier.padding(top = Dimens.space8),
        )
        if (data.hasNext) {
            Text(
                "Baseado nos registros carregados até agora.",
                style = MaterialTheme.typography.labelSmall,
                color = palette.inkFaint,
                modifier = Modifier.padding(top = Dimens.space4),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveFilters(filter: HistoryFilter, onChange: (HistoryFilter) -> Unit, onClear: () -> Unit) {
    val accent = LocalMaratonaPalette.current.accent
    val chips = buildList<Pair<String, HistoryFilter>> {
        if (filter.hasProgress) add("${filter.progressMin}–${filter.progressMax}%" to filter.copy(progressMin = 0, progressMax = 100))
        if (filter.after.isNotBlank()) add("Depois de ${shortDate(filter.after)}" to filter.copy(after = ""))
        if (filter.before.isNotBlank()) add("Antes de ${shortDate(filter.before)}" to filter.copy(before = ""))
        filter.ratings.forEach { code -> Ratings.of(code)?.let { add("${it.emoji} ${it.label}" to filter.copy(ratings = filter.ratings - code)) } }
        filter.emotions.forEach { id -> Emotions.all.firstOrNull { it.id == id }?.let { add(it.name to filter.copy(emotions = filter.emotions - id)) } }
        if (filter.comment.isNotBlank()) add("“${filter.comment}”" to filter.copy(comment = ""))
        if (filter.withGifs) add("Com GIF" to filter.copy(withGifs = false))
        filter.visibility?.let { v -> add(Visibility.of(v).label to filter.copy(visibility = null)) }
    }
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding, vertical = Dimens.space4),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        chips.forEach { (label, without) ->
            SelectableChip(label = label, selected = true, accent = accent, onClick = { onChange(without) }, icon = Icons.Rounded.Close)
        }
        SelectableChip(label = "Limpar tudo", selected = false, accent = accent, onClick = onClear)
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun HistoryFilterSheet(current: HistoryFilter, onApply: (HistoryFilter) -> Unit, onDismiss: () -> Unit) {
    val palette = LocalMaratonaPalette.current
    var draft by remember { mutableStateOf(current) }
    val visibilities = listOf<Pair<String?, String>>(null to "Todas") + Visibility.entries.map { it.wire to it.label }

    MaratonaSheet(title = "Filtrar histórico", onDismiss = onDismiss) {
        SheetLabel("Progresso: ${draft.progressMin}% – ${draft.progressMax}%")
        RangeSlider(
            value = draft.progressMin.toFloat()..draft.progressMax.toFloat(),
            onValueChange = { draft = draft.copy(progressMin = it.start.toInt(), progressMax = it.endInclusive.toInt()) },
            valueRange = 0f..100f,
            colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent),
        )
        SheetLabel("Registrado entre")
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space8)) {
            DateField(label = "Depois de", value = draft.after, onValue = { draft = draft.copy(after = it) }, modifier = Modifier.weight(1f))
            DateField(label = "Antes de", value = draft.before, onValue = { draft = draft.copy(before = it) }, modifier = Modifier.weight(1f))
        }
        SheetLabel("Avaliações")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Ratings.all.forEach { rating ->
                val active = rating.code in draft.ratings
                SelectableChip(
                    label = "${rating.emoji} ${rating.label}",
                    selected = active,
                    accent = Color(rating.color),
                    onClick = { draft = draft.copy(ratings = if (active) draft.ratings - rating.code else draft.ratings + rating.code) },
                )
            }
        }
        SheetLabel("Emoções")
        EmotionPicker(selected = draft.emotions, onChange = { draft = draft.copy(emotions = it) }, limit = Emotions.all.size)
        OutlinedTextField(
            value = draft.comment,
            onValueChange = { draft = draft.copy(comment = it) },
            label = { Text("Texto no comentário") },
            singleLine = true,
            colors = formFieldColors(palette.accent),
            modifier = Modifier.fillMaxWidth(),
        )
        FormToggle(label = "Apenas com GIF", checked = draft.withGifs, accent = palette.accent, onToggle = { draft = draft.copy(withGifs = !draft.withGifs) })
        SheetLabel("Visibilidade")
        SegmentedPicker(
            segments = visibilities.map { Segment(it.second) },
            selected = visibilities.indexOfFirst { it.first == draft.visibility }.coerceAtLeast(0),
            onSelect = { draft = draft.copy(visibility = visibilities[it].first) },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space8), verticalAlignment = Alignment.CenterVertically) {
            MaratonaOutlinedButton(
                onClick = { draft = HistoryFilter(kind = current.kind, book = current.book) },
                modifier = Modifier.weight(1f),
            ) { Text("Limpar") }
            MaratonaButton(onClick = { onApply(draft) }, modifier = Modifier.weight(1f)) { Text("Aplicar") }
        }
    }
}

@Composable
private fun SheetLabel(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(top = Dimens.space4))
}

@Composable
internal fun HistorySkeleton(withChart: Boolean = true) {
    val palette = LocalMaratonaPalette.current
    val now = YearMonth.now()
    val bars = (5 downTo 0).map { now.minusMonths(it.toLong()) }.map { month ->
        StackedBar(label = month.atDay(1).format(monthLabel).replace(".", ""), parts = emptyList())
    }
    Column {
        if (withChart) {
            MaratonaCard(modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding, vertical = Dimens.space8)) {
                Text("Registros por mês", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                StackedBarSeries(bars = bars, modifier = Modifier.padding(top = Dimens.space12), barHeight = 120)
                ChartLegend(
                    entries = listOf("Progresso" to palette.accent, "Terminou" to palette.success, "Avaliação" to Ember),
                    modifier = Modifier.padding(top = Dimens.space8),
                )
            }
        }
        HistoryTimelineSkeleton(rows = 4, withTitle = true)
    }
}
