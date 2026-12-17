package com.archieapps.maratona.ui.feature.profile

import com.archieapps.maratona.ui.feature.reading.RatingSheet
import com.archieapps.maratona.ui.feature.reading.ProgressSheet
import com.archieapps.maratona.core.data.RatingInput
import com.archieapps.maratona.core.data.ProgressInput
import com.archieapps.maratona.ui.feature.book.HistoryTimelineSkeleton
import com.archieapps.maratona.ui.design.Ember
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.archieapps.maratona.core.data.AuthRepository
import com.archieapps.maratona.core.data.ReadingRepository
import com.archieapps.maratona.core.logic.DateText
import com.archieapps.maratona.core.model.HistoryEntry
import com.archieapps.maratona.ui.LoadViewModel
import com.archieapps.maratona.ui.LoadedContent
import com.archieapps.maratona.ui.component.BackAction
import com.archieapps.maratona.ui.component.ConfirmDialog
import com.archieapps.maratona.ui.component.EmptyState
import com.archieapps.maratona.ui.component.ListSkeleton
import com.archieapps.maratona.ui.component.LoadingBox
import com.archieapps.maratona.ui.component.MaratonaCard
import com.archieapps.maratona.ui.component.MaratonaTopBar
import com.archieapps.maratona.ui.component.SectionHeader
import com.archieapps.maratona.ui.component.chart.ChartLegend
import com.archieapps.maratona.ui.component.chart.StackedBar
import com.archieapps.maratona.ui.component.chart.StackedBarSeries
import com.archieapps.maratona.ui.design.Dimens
import com.archieapps.maratona.ui.design.LocalMaratonaPalette
import com.archieapps.maratona.ui.feature.book.DayDivider
import com.archieapps.maratona.ui.feature.book.HistoryRow
import com.archieapps.maratona.ui.maratonaViewModel
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

data class HistoryData(val entries: List<HistoryEntry>, val page: Int, val hasNext: Boolean, val total: Int, val loadingMore: Boolean = false)

class HistoryViewModel(private val reading: ReadingRepository, private val auth: AuthRepository) : LoadViewModel<HistoryData>() {
    init {
        load()
    }

    override suspend fun fetch(): HistoryData {
        val id = auth.profileId()
        val first = reading.history(id, 0)
        return HistoryData(first.results, 0, first.hasNext, first.count)
    }

    fun loadMore() {
        val data = state.value.data ?: return
        if (!data.hasNext || data.loadingMore) return
        updateData { it.copy(loadingMore = true) }
        act {
            val next = reading.history(auth.profileId(), data.page + 1)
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

@Composable
fun HistoryScreen(onBack: () -> Unit, onOpenBook: (String) -> Unit, modifier: Modifier = Modifier) {
    val viewModel = maratonaViewModel { HistoryViewModel(it.reading, it.auth) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val palette = LocalMaratonaPalette.current
    val list = rememberLazyListState()
    var removing by remember { mutableStateOf<HistoryEntry?>(null) }
    var editing by remember { mutableStateOf<HistoryEntry?>(null) }
    val nearEnd by remember {
        derivedStateOf { (list.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) >= list.layoutInfo.totalItemsCount - 4 }
    }
    LaunchedEffect(nearEnd, state.data?.entries?.size) { if (nearEnd) viewModel.loadMore() }

    Column(modifier.fillMaxSize()) {
        MaratonaTopBar(
            title = "Histórico",
            subtitle = state.data?.let { "${it.total} registros" },
            leading = { BackAction(onBack) },
        )
        PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = viewModel::refresh, modifier = Modifier.weight(1f)) {
            LoadedContent(state, viewModel::refresh, viewModel::consumeNotice, placeholder = { HistorySkeleton() }) { data ->
                if (data.entries.isEmpty()) {
                    EmptyState(title = "Nenhum registro", message = "Registre sua leitura para ver o histórico aqui.")
                } else {
                    LazyColumn(state = list, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Dimens.space32)) {
                        item {
                            val now = YearMonth.now()
                            val months = (5 downTo 0).map { now.minusMonths(it.toLong()) }
                            val byMonth = data.entries.groupBy { entry ->
                                DateText.parse(entry.registradoAt)?.let { YearMonth.from(it) }
                            }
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
                        val groups = data.entries.groupBy { DateText.parse(it.registradoAt) ?: LocalDate.MIN }
                        groups.forEach { (day, entries) ->
                            item(key = "day-$day") { DayDivider(if (day == LocalDate.MIN) "Sem data" else DateText.short(day.toString())) }
                            itemsIndexed(entries, key = { _, entry -> entry.id }) { index, entry ->
                                HistoryRow(
                                    entry = entry,
                                    isLast = index == entries.lastIndex,
                                    title = entry.userDesafio?.title,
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
internal fun HistorySkeleton() {
    val palette = LocalMaratonaPalette.current
    val now = YearMonth.now()
    val bars = (5 downTo 0).map { now.minusMonths(it.toLong()) }.map { month ->
        StackedBar(label = month.atDay(1).format(monthLabel).replace(".", ""), parts = emptyList())
    }
    Column {
        MaratonaCard(modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding, vertical = Dimens.space8)) {
            Text("Registros por mês", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            StackedBarSeries(bars = bars, modifier = Modifier.padding(top = Dimens.space12), barHeight = 120)
            ChartLegend(
                entries = listOf("Progresso" to palette.accent, "Terminou" to palette.success, "Avaliação" to Ember),
                modifier = Modifier.padding(top = Dimens.space8),
            )
        }
        HistoryTimelineSkeleton(rows = 4, withTitle = true)
    }
}
