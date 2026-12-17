package com.archieapps.maratona.ui.feature.home

import com.archieapps.maratona.ui.component.BookPosterSkeleton
import com.archieapps.maratona.ui.feature.events.EventCardSkeleton
import androidx.compose.runtime.LaunchedEffect
import com.archieapps.maratona.ui.container
import com.archieapps.maratona.core.cache.LayoutHints
import com.archieapps.maratona.ui.feature.events.MineEntry
import com.archieapps.maratona.ui.feature.events.EventCard
import com.archieapps.maratona.ui.design.OnLilac
import com.archieapps.maratona.ui.design.Lilac
import com.archieapps.maratona.ui.component.SkeletonLabel
import com.archieapps.maratona.ui.component.Avatar
import com.archieapps.maratona.core.model.Activity
import com.archieapps.maratona.core.logic.WeekSummary
import com.archieapps.maratona.core.logic.WeekStats
import com.archieapps.maratona.core.data.FeedScope
import com.archieapps.maratona.core.data.SocialRepository
import com.archieapps.maratona.core.data.EventRepository
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material.icons.rounded.Check
import androidx.compose.foundation.border
import com.archieapps.maratona.ui.component.shimmer
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import com.archieapps.maratona.ui.component.SkeletonButton
import com.archieapps.maratona.ui.component.SkeletonText
import com.archieapps.maratona.ui.component.SkeletonPill
import com.archieapps.maratona.ui.component.SkeletonBlock
import androidx.compose.foundation.layout.widthIn
import com.archieapps.maratona.ui.component.CountPill
import com.archieapps.maratona.ui.component.ShelfFrame
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.archieapps.maratona.core.data.ProfileRepository
import com.archieapps.maratona.core.data.ProgressInput
import com.archieapps.maratona.core.data.RatingInput
import com.archieapps.maratona.core.data.ReadingRepository
import com.archieapps.maratona.core.logic.DateText
import com.archieapps.maratona.core.model.Emotions
import com.archieapps.maratona.core.model.Mission
import com.archieapps.maratona.core.model.Ratings
import com.archieapps.maratona.core.model.Reading
import com.archieapps.maratona.core.model.TaskCategories
import com.archieapps.maratona.ui.LoadViewModel
import com.archieapps.maratona.ui.LoadedContent
import com.archieapps.maratona.ui.component.BarAction
import com.archieapps.maratona.ui.component.BookPoster
import com.archieapps.maratona.ui.component.CoverImage
import com.archieapps.maratona.ui.component.EmptyState
import com.archieapps.maratona.ui.component.MaratonaButton
import com.archieapps.maratona.ui.component.MaratonaCard
import com.archieapps.maratona.ui.component.MaratonaOutlinedButton
import com.archieapps.maratona.ui.component.MaratonaTopBar
import com.archieapps.maratona.ui.component.MascotBadge
import com.archieapps.maratona.ui.component.ProgressTrack
import com.archieapps.maratona.ui.component.SectionHeader
import com.archieapps.maratona.ui.component.ListSkeleton
import com.archieapps.maratona.ui.design.CounterStyle
import com.archieapps.maratona.ui.design.Dimens
import com.archieapps.maratona.ui.design.LocalMaratonaPalette
import com.archieapps.maratona.ui.feature.reading.ProgressSheet
import com.archieapps.maratona.ui.feature.reading.RatingSheet
import com.archieapps.maratona.ui.maratonaViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.time.LocalDate
import java.time.LocalTime

data class HomeData(
    val firstName: String,
    val current: Reading?,
    val recent: List<Reading>,
    val missions: List<Mission>,
    val week: WeekSummary,
    val events: List<MineEntry>,
    val friends: List<Activity>,
)

class HomeViewModel(
    private val reading: ReadingRepository,
    private val profiles: ProfileRepository,
    private val events: EventRepository,
    private val social: SocialRepository,
) : LoadViewModel<HomeData>() {
    init {
        load()
    }

    override suspend fun fetch(): HomeData = coroutineScope {
        val me = reading.me()
        val profile = me?.perfil
        val profileId = profile?.perfilId ?: profile?.id
        val missions = async { runCatching { profiles.missions() }.getOrDefault(emptyList()) }
        val history = async {
            profileId?.let { id -> runCatching { reading.history(id).results }.getOrDefault(emptyList()) }.orEmpty()
        }
        val mine = async {
            profileId?.let { id ->
                val marathons = async { runCatching { events.myMarathons(id).results }.getOrDefault(emptyList()) }
                val groupReads = async { runCatching { events.myGroupReads(id).results }.getOrDefault(emptyList()) }
                groupReads.await().mapNotNull { r -> r.lc?.let { MineEntry(it, true, r.desafio) } } +
                    marathons.await().mapNotNull { m -> m.maratona?.let { MineEntry(it, false, null) } }
            }.orEmpty().filter { it.item.situacao == null || it.item.situacao == "ativa" }
        }
        val friends = async {
            runCatching { social.feed(FeedScope.All, null).results }.getOrDefault(emptyList()).filterNot { it.self }.take(3)
        }
        val current = profile?.leitura
        val recent = history.await()
            .mapNotNull { it.userDesafio }
            .filter { it.id != current?.id && it.edicao != null }
            .distinctBy { it.edicaoId ?: it.id }
            .take(10)
        HomeData(
            firstName = (profile?.nomePublico ?: me?.nomePublico).orEmpty().substringBefore(' '),
            current = current,
            recent = recent,
            missions = missions.await(),
            week = WeekStats.of(history.await()),
            events = mine.await(),
            friends = friends.await(),
        )
    }

    fun progress(input: ProgressInput, onDone: () -> Unit) =
        act(success = "Leitura registrada", onDone = onDone) { reading.updateProgress(input) }

    fun rate(input: RatingInput, onDone: () -> Unit) =
        act(success = "Avaliação salva", onDone = onDone) { reading.rate(input) }

}

private val greeting: String
    get() = when (LocalTime.now().hour) {
        in 5..11 -> "Bom dia"
        in 12..17 -> "Boa tarde"
        else -> "Boa noite"
    }

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    onOpenBook: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenDiary: () -> Unit,
    onOpenMarathon: (String) -> Unit,
    onOpenGroupRead: (String) -> Unit,
    onOpenActivity: (String) -> Unit,
    onOpenSocial: () -> Unit,
) {
    val viewModel = maratonaViewModel { HomeViewModel(it.reading, it.profiles, it.events, it.social) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    var progressFor by remember { mutableStateOf<Reading?>(null) }
    var ratingFor by remember { mutableStateOf<Reading?>(null) }
    val hints = container().hints
    val shape = remember { HomeShape.from(hints) }
    LaunchedEffect(state.data) {
        state.data?.let { HomeShape.of(it).save(hints) }
    }

    PullToRefreshBox(
        isRefreshing = state.refreshing,
        onRefresh = viewModel::refresh,
        modifier = modifier.fillMaxSize(),
    ) {
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Dimens.space32)) {
            item {
                val name = state.data?.firstName.orEmpty()
                MaratonaTopBar(
                    title = if (name.isBlank()) greeting else "$greeting, $name",
                    subtitle = DateText.long(LocalDate.now().toString()),
                    large = true,
                    leading = { MascotBadge() },
                    actions = {
                        BarAction(Icons.Rounded.Search, "Buscar livros", onOpenSearch)
                        BarAction(Icons.Rounded.EditCalendar, "Diário", onOpenDiary)
                    },
                )
            }
            item {
                LoadedContent(
                    state = state,
                    onRetry = viewModel::refresh,
                    onConsumeNotice = viewModel::consumeNotice,
                    placeholder = { HomeSkeleton(shape) },
                ) { data ->
                    Column {
                        val current = data.current
                        if (current != null) {
                            CurrentReadingCard(
                                reading = current,
                                onOpen = { onOpenBook(current.id) },
                                onProgress = { progressFor = current },
                                onRate = { ratingFor = current },
                            )
                        } else {
                            EmptyState(
                                title = "Nenhuma leitura atual",
                                message = "Abra um livro e escolha \"Definir como leitura atual\".",
                                actionLabel = "Buscar livros",
                                onAction = onOpenSearch,
                            )
                        }

                        SectionHeader(title = "Sua semana")
                        WeekCard(data.week)

                        if (data.events.isNotEmpty()) {
                            SectionHeader(title = "Em andamento")
                            data.events.forEach { entry ->
                                EventCard(
                                    entry.item,
                                    groupRead = entry.groupRead,
                                    onClick = { if (entry.groupRead) onOpenGroupRead(entry.item.identificador) else onOpenMarathon(entry.item.identificador) },
                                    reading = entry.reading,
                                )
                            }
                        }

                        if (data.recent.isNotEmpty()) {
                            SectionHeader(title = "Leituras recentes")
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = Dimens.screenPadding),
                                horizontalArrangement = Arrangement.spacedBy(Dimens.gutter),
                            ) {
                                items(data.recent, key = { it.id }) { item ->
                                    BookPoster(
                                        reading = item,
                                        modifier = Modifier.width(132.dp),
                                        onClick = { onOpenBook(item.id) },
                                        onAdvance = { progressFor = item },
                                    )
                                }
                            }
                        }


                        if (data.missions.isNotEmpty()) {
                            SectionHeader(title = "Missões")
                            Column(
                                modifier = Modifier.padding(horizontal = Dimens.screenPadding),
                                verticalArrangement = Arrangement.spacedBy(Dimens.space8),
                            ) {
                                data.missions.forEach { MissionRow(it) }
                            }
                        }

                        if (data.friends.isNotEmpty()) {
                            SectionHeader(title = "Dos amigos", trailing = "Ver mais", onTrailing = onOpenSocial)
                            MaratonaCard(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding),
                                padding = PaddingValues(vertical = Dimens.space4),
                            ) {
                                data.friends.forEachIndexed { index, activity ->
                                    if (index > 0) HorizontalDivider(color = LocalMaratonaPalette.current.hairline)
                                    FriendRow(activity, onClick = { onOpenActivity(activity.id) })
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    progressFor?.let { reading ->
        ProgressSheet(
            reading = reading,
            sending = state.busy,
            onSubmit = { viewModel.progress(it) { progressFor = null } },
            onDismiss = { progressFor = null },
        )
    }
    ratingFor?.let { reading ->
        RatingSheet(
            reading = reading,
            sending = state.busy,
            onSubmit = { viewModel.rate(it) { ratingFor = null } },
            onDismiss = { ratingFor = null },
        )
    }
}

@Composable
fun CurrentReadingCard(
    reading: Reading,
    onOpen: () -> Unit,
    onProgress: () -> Unit,
    onRate: () -> Unit,
) {
    val palette = LocalMaratonaPalette.current
    val edition = reading.edicao
    ShelfFrame(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding),
        onClick = onOpen,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space16)) {
            CoverImage(
                coverUrl = edition?.cover,
                title = reading.title,
                modifier = Modifier.width(96.dp).height(144.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.space4)) {
                CountPill("lendo agora")
                Text(
                    reading.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                edition?.authorLine?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("${reading.percent}%", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.width(Dimens.space8))
                    Text(
                        reading.summary.substringBefore(" · "),
                        style = CounterStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
                ProgressTrack(fraction = reading.fraction, accent = palette.accent, modifier = Modifier.fillMaxWidth())
            }
        }
        Spacer(Modifier.height(Dimens.space16))
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space8)) {
            MaratonaButton(onClick = onProgress, modifier = Modifier.weight(1f)) { Text("Registrar leitura", maxLines = 1) }
            MaratonaOutlinedButton(onClick = onRate, modifier = Modifier.widthIn(max = 150.dp)) {
                Text(
                    Ratings.of(reading.avaliacaoTipo)?.let { "${it.emoji} ${it.label}" } ?: "Avaliar",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}



@Composable
private fun MissionRow(mission: Mission) {
    val palette = LocalMaratonaPalette.current
    MaratonaCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.space12)) {
            Icon(
                imageVector = if (mission.concluida) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (mission.concluida) palette.success else palette.accent,
            )
            Column(Modifier.weight(1f)) {
                Text(mission.titulo ?: "Missão", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                mission.descricao?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                val goal = mission.meta
                if (goal != null && goal > 0) {
                    Spacer(Modifier.height(6.dp))
                    ProgressTrack(fraction = (mission.progresso ?: 0) / goal.toFloat(), accent = palette.accent, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

data class HomeShape(val groupReads: Int, val marathons: Int, val recent: Boolean, val missions: Int, val friends: Int) {
    fun save(hints: LayoutHints) {
        hints.remember("home.groupReads", groupReads)
        hints.remember("home.marathons", marathons)
        hints.remember("home.recent", if (recent) 1 else 0)
        hints.remember("home.missions", missions)
        hints.remember("home.friends", friends)
    }

    companion object {
        fun of(data: HomeData) = HomeShape(
            groupReads = data.events.count { it.groupRead },
            marathons = data.events.count { !it.groupRead },
            recent = data.recent.isNotEmpty(),
            missions = data.missions.size,
            friends = data.friends.size,
        )

        fun from(hints: LayoutHints) = HomeShape(
            groupReads = hints.count("home.groupReads"),
            marathons = hints.count("home.marathons"),
            recent = hints.count("home.recent") > 0,
            missions = hints.count("home.missions"),
            friends = hints.count("home.friends"),
        )
    }
}

@Composable
fun HomeSkeleton(shape: HomeShape = HomeShape(0, 0, false, 0, 0)) {
    val type = MaterialTheme.typography
    Column {
        ShelfFrame(modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space16)) {
                SkeletonBlock(modifier = Modifier.width(96.dp).height(144.dp), corner = Dimens.coverRadius)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.space4)) {
                    CountPill("lendo agora")
                    SkeletonText(type.titleLarge, widthFraction = 0.75f)
                    SkeletonText(type.bodyMedium, widthFraction = 0.5f)
                    Spacer(Modifier.height(0.dp))
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Dimens.space8)) {
                        SkeletonText(type.headlineMedium, width = 52.dp)
                        SkeletonText(CounterStyle, width = 110.dp, modifier = Modifier.padding(bottom = 6.dp))
                    }
                    SkeletonBlock(modifier = Modifier.fillMaxWidth().height(Dimens.trackHeight), corner = 2.dp)
                }
            }
            Spacer(Modifier.height(Dimens.space16))
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space8)) {
                SkeletonButton(modifier = Modifier.weight(1f))
                SkeletonButton(width = 80.dp)
            }
        }
        SectionHeader(title = "Sua semana")
        WeekCardSkeleton()
        if (shape.groupReads + shape.marathons > 0) {
            SectionHeader(title = "Em andamento")
            repeat(shape.groupReads) { EventCardSkeleton(withReading = true) }
            repeat(shape.marathons) { EventCardSkeleton(withReading = false) }
        }
        if (shape.recent) {
            SectionHeader(title = "Leituras recentes")
            Row(
                modifier = Modifier.padding(horizontal = Dimens.screenPadding),
                horizontalArrangement = Arrangement.spacedBy(Dimens.gutter),
            ) {
                repeat(3) { BookPosterSkeleton(Modifier.width(132.dp)) }
            }
        }
        if (shape.missions > 0) {
            SectionHeader(title = "Missões")
            Column(
                modifier = Modifier.padding(horizontal = Dimens.screenPadding),
                verticalArrangement = Arrangement.spacedBy(Dimens.space8),
            ) {
                repeat(shape.missions) {
                    MaratonaCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.space12)) {
                            Box(Modifier.size(24.dp).shimmer(corner = 12.dp))
                            Column(Modifier.weight(1f)) {
                                SkeletonLabel("Nome da missão", type.titleSmall)
                                SkeletonLabel("Descrição curta da missão", type.bodySmall)
                            }
                        }
                    }
                }
            }
        }
        if (shape.friends > 0) {
            SectionHeader(title = "Dos amigos", trailing = "Ver mais", onTrailing = {})
            MaratonaCard(
                modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding),
                padding = PaddingValues(vertical = Dimens.space4),
            ) {
                repeat(shape.friends) { index ->
                    if (index > 0) HorizontalDivider(color = LocalMaratonaPalette.current.hairline)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.space16, vertical = Dimens.space12),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Dimens.space12),
                    ) {
                        Box(Modifier.size(36.dp).shimmer(corner = 18.dp))
                        Column(Modifier.weight(1f)) {
                            SkeletonLabel("Nome do leitor está lendo", type.bodyMedium)
                            SkeletonLabel("Título do livro", type.bodySmall)
                        }
                        SkeletonLabel("há 2 h", type.labelSmall)
                    }
                }
            }
        }
    }
}

private val weekLetters = listOf("S", "T", "Q", "Q", "S", "S", "D")

@Composable
private fun WeekCard(week: WeekSummary) {
    val palette = LocalMaratonaPalette.current
    val today = LocalDate.now()
    MaratonaCard(modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            week.days.forEachIndexed { index, day ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        weekLetters[index],
                        style = MaterialTheme.typography.labelSmall,
                        color = if (day.date == today) MaterialTheme.colorScheme.onSurface else palette.inkFaint,
                    )
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(if (day.read) Lilac else Color.Transparent)
                            .border(
                                width = if (day.date == today && !day.read) 2.dp else Dimens.hairline,
                                color = when {
                                    day.read -> Color.Transparent
                                    day.date == today -> palette.accent
                                    else -> palette.hairline
                                },
                                shape = CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (day.read) {
                            Icon(Icons.Rounded.Check, contentDescription = "Leu", tint = OnLilac, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(Dimens.space12))
        HorizontalDivider(color = palette.hairline)
        Spacer(Modifier.height(Dimens.space12))
        Row(Modifier.fillMaxWidth()) {
            WeekFigure(week.pages.toString(), if (week.pages == 1) "página" else "páginas", Modifier.weight(1f))
            WeekFigure("${week.activeDays}/7", "dias com leitura", Modifier.weight(1f))
            WeekFigure(week.streak.toString(), if (week.streak == 1) "dia seguido" else "dias seguidos", Modifier.weight(1f))
        }
    }
}

@Composable
private fun WeekFigure(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

@Composable
private fun FriendRow(activity: Activity, onClick: () -> Unit) {
    val palette = LocalMaratonaPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = Dimens.space16, vertical = Dimens.space12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.space12),
    ) {
        Avatar(person = activity.responsavel, size = 36.dp)
        Column(Modifier.weight(1f)) {
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)) {
                        append(activity.responsavel?.nomePublico ?: "Alguém")
                    }
                    append(" ")
                    append(activity.headline)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            activity.detail?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = palette.accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Text(DateText.ago(activity.createdAt), style = MaterialTheme.typography.labelSmall, color = palette.inkFaint, maxLines = 1)
    }
}

@Composable
private fun WeekCardSkeleton() {
    val palette = LocalMaratonaPalette.current
    val type = MaterialTheme.typography
    MaratonaCard(modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            weekLetters.forEach { letter ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(letter, style = type.labelSmall, color = palette.inkFaint)
                    Box(Modifier.size(30.dp).shimmer(corner = 15.dp))
                }
            }
        }
        Spacer(Modifier.height(Dimens.space12))
        HorizontalDivider(color = palette.hairline)
        Spacer(Modifier.height(Dimens.space12))
        Row(Modifier.fillMaxWidth()) {
            listOf("páginas", "dias com leitura", "dias seguidos").forEach { label ->
                Column(Modifier.weight(1f)) {
                    SkeletonLabel("12", type.titleLarge)
                    Text(label, style = type.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
            }
        }
    }
}
