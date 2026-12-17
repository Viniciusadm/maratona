package com.archieapps.maratona.ui.feature.events

import com.archieapps.maratona.ui.component.PersonRowSkeleton
import com.archieapps.maratona.ui.component.SkeletonButton
import com.archieapps.maratona.ui.component.SkeletonLabel
import com.archieapps.maratona.ui.component.shimmer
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.archieapps.maratona.core.data.EventKind
import com.archieapps.maratona.core.data.EventRepository
import com.archieapps.maratona.core.data.ProgressInput
import com.archieapps.maratona.core.data.ReadingRepository
import com.archieapps.maratona.core.logic.DateText
import com.archieapps.maratona.core.model.ChallengeProgress
import com.archieapps.maratona.core.model.EventDetail
import com.archieapps.maratona.core.model.Participant
import com.archieapps.maratona.core.model.Reading
import com.archieapps.maratona.ui.LoadViewModel
import com.archieapps.maratona.ui.LoadedContent
import com.archieapps.maratona.ui.component.BackAction
import com.archieapps.maratona.ui.component.BookRow
import com.archieapps.maratona.ui.component.ConfirmDialog
import com.archieapps.maratona.ui.component.CoverImage
import com.archieapps.maratona.ui.component.DetailHeroSkeleton
import com.archieapps.maratona.ui.component.EventLogo
import com.archieapps.maratona.ui.component.MaratonaButton
import com.archieapps.maratona.ui.component.MaratonaCard
import com.archieapps.maratona.ui.component.MaratonaOutlinedButton
import com.archieapps.maratona.ui.component.MaratonaSheet
import com.archieapps.maratona.ui.component.MaratonaTopBar
import com.archieapps.maratona.ui.component.PersonRow
import com.archieapps.maratona.ui.component.ProgressTrack
import com.archieapps.maratona.ui.component.SectionHeader
import com.archieapps.maratona.ui.component.SendingButton
import com.archieapps.maratona.ui.component.SoftBadge
import com.archieapps.maratona.ui.component.formFieldColors
import com.archieapps.maratona.ui.design.Dimens
import com.archieapps.maratona.ui.design.LocalMaratonaPalette
import com.archieapps.maratona.ui.feature.reading.ProgressSheet
import com.archieapps.maratona.ui.feature.search.CatalogPickerSheet
import com.archieapps.maratona.ui.maratonaViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

data class MarathonData(val detail: EventDetail, val challenges: List<ChallengeProgress>)

class MarathonViewModel(private val slug: String, private val events: EventRepository) : LoadViewModel<MarathonData>() {
    init {
        load()
    }

    override suspend fun fetch(): MarathonData {
        val detail = events.marathon(slug)
        val challenges = if (detail.participando) runCatching { events.challenges(detail.id) }.getOrDefault(emptyList()) else emptyList()
        return MarathonData(detail, challenges)
    }

    fun join(password: String?, onDone: () -> Unit) = act("Você entrou na maratona", onDone) { events.join(EventKind.Marathon, slug, password) }
    fun leave() = act("Você saiu da maratona") { events.leaveMarathon(slug) }

    fun check(challenge: ChallengeProgress) {
        val id = state.value.data?.detail?.id ?: return
        act(if (challenge.concluido) "Desafio desmarcado" else "Desafio concluído") {
            events.checkChallenge(id, challenge.maratonaDesafioId, !challenge.concluido)
        }
    }

    fun saveLink(challenge: ChallengeProgress, link: String, onDone: () -> Unit) {
        val id = state.value.data?.detail?.id ?: return
        act("Link salvo", onDone) { events.checkChallenge(id, challenge.maratonaDesafioId, link.isNotBlank(), link.trim()) }
    }

    fun addBook(challenge: ChallengeProgress, editionId: String, onDone: () -> Unit) {
        val shelf = state.value.data?.detail?.estanteId
        if (shelf == null) {
            notify("Entre na maratona para vincular livros.")
            return
        }
        act("Livro vinculado ao desafio", onDone) { events.addBookToChallenge(shelf, challenge.maratonaDesafioId, editionId) }
    }
}

@Composable
fun MarathonScreen(slug: String, onBack: () -> Unit, onOpenBook: (String) -> Unit, onOpenPerson: (String) -> Unit, modifier: Modifier = Modifier) {
    val viewModel = maratonaViewModel(key = "marathon-$slug") { MarathonViewModel(slug, it.events) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val palette = LocalMaratonaPalette.current
    var joining by remember { mutableStateOf(false) }
    var leaving by remember { mutableStateOf(false) }
    var challengeOpen by remember { mutableStateOf<ChallengeProgress?>(null) }
    var linking by remember { mutableStateOf<ChallengeProgress?>(null) }

    Column(modifier.fillMaxSize()) {
        MaratonaTopBar(title = state.data?.detail?.titulo ?: "Maratona", leading = { BackAction(onBack) })
        PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = viewModel::refresh, modifier = Modifier.weight(1f)) {
            LoadedContent(state, viewModel::refresh, viewModel::consumeNotice, placeholder = { EventDetailSkeleton(groupRead = false) }) { data ->
                val detail = data.detail
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Dimens.space32)) {
                    eventHeader(detail, groupRead = false, onOpenPerson = onOpenPerson)
                    item {
                        Box(Modifier.padding(horizontal = Dimens.screenPadding, vertical = Dimens.space8)) {
                            if (detail.participando) {
                                MaratonaOutlinedButton(onClick = { leaving = true }, modifier = Modifier.fillMaxWidth()) { Text("Sair da maratona") }
                            } else if (detail.situacao == "ativa" || detail.situacao == null) {
                                MaratonaButton(onClick = { joining = true }, modifier = Modifier.fillMaxWidth()) { Text("Participar") }
                            }
                        }
                    }
                    if (detail.participando && data.challenges.isNotEmpty()) {
                        val done = data.challenges.count { it.concluido }
                        item {
                            MaratonaCard(modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding)) {
                                Text("$done de ${data.challenges.size} desafios", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Spacer(Modifier.height(Dimens.space8))
                                ProgressTrack(done / data.challenges.size.toFloat(), palette.social, Modifier.fillMaxWidth())
                            }
                        }
                    }
                    val grouped = if (detail.participando && data.challenges.isNotEmpty()) {
                        data.challenges.groupBy { it.categoria ?: "Desafios" }
                    } else {
                        detail.desafios.map {
                            ChallengeProgress(it.id, it.categoria, it.categoriaId, it.descricao, it.diario, it.indice, it.tipo)
                        }.groupBy { it.categoria ?: "Desafios" }
                    }
                    grouped.forEach { (category, challenges) ->
                        item(key = "cat-$category") { SectionHeader(category, trailing = challenges.size.toString()) }
                        items(challenges, key = { it.maratonaDesafioId }) { challenge ->
                            ChallengeRow(
                                challenge = challenge,
                                participating = detail.participando,
                                onClick = { challengeOpen = challenge },
                            )
                        }
                    }
                }
            }
        }
    }

    val detail = state.data?.detail
    if (joining && detail != null) {
        JoinSheet(
            title = detail.titulo,
            needsPassword = detail.possuiSenha,
            sending = state.busy,
            onJoin = { viewModel.join(it) { joining = false } },
            onDismiss = { joining = false },
        )
    }
    if (leaving) {
        ConfirmDialog(
            title = "Sair da maratona?",
            message = "Seu progresso nos desafios desta maratona deixa de contar.",
            confirmLabel = "Sair",
            destructive = true,
            onConfirm = { leaving = false; viewModel.leave() },
            onDismiss = { leaving = false },
        )
    }
    challengeOpen?.let { challenge ->
        val current = state.data?.challenges?.firstOrNull { it.maratonaDesafioId == challenge.maratonaDesafioId } ?: challenge
        ChallengeSheet(
            challenge = current,
            participating = detail?.participando == true,
            sending = state.busy,
            onCheck = { viewModel.check(current) },
            onSaveLink = { viewModel.saveLink(current, it) { challengeOpen = null } },
            onAddBook = { linking = current; challengeOpen = null },
            onOpenBook = { id -> challengeOpen = null; onOpenBook(id) },
            onDismiss = { challengeOpen = null },
        )
    }
    linking?.let { challenge ->
        CatalogPickerSheet(
            title = "Vincular livro",
            subtitle = challenge.descricao,
            onPick = { viewModel.addBook(challenge, it.edicaoId) { linking = null } },
            onDismiss = { linking = null },
        )
    }
}

fun LazyListScope.eventHeader(detail: EventDetail, groupRead: Boolean, onOpenPerson: (String) -> Unit) {
    item {
        val palette = LocalMaratonaPalette.current
        val uri = LocalUriHandler.current
        Column(Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding), verticalArrangement = Arrangement.spacedBy(Dimens.space8)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space16), verticalAlignment = Alignment.CenterVertically) {
                val edition = detail.desafio?.edicao
                if (groupRead && edition != null) {
                    CoverImage(coverUrl = edition.cover, title = edition.titulo, modifier = Modifier.size(width = 84.dp, height = 126.dp))
                } else {
                    EventLogo(url = detail.logo, title = detail.titulo, size = 84.dp)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(detail.titulo, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                    if (groupRead && edition != null) {
                        Text("${edition.titulo} · ${edition.authorLine}", style = MaterialTheme.typography.bodySmall, color = palette.accent, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Text(DateText.range(detail.diaInicio, detail.diaFim), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        situationLabel(detail.situacao)?.let { SoftBadge(it, if (detail.situacao == "ativa") palette.success else palette.inkFaint) }
                        if (detail.participando) SoftBadge("Participando", palette.social)
                        detail.numParticipantes?.let { SoftBadge("$it pessoas", palette.inkFaint) }
                    }
                }
            }
            detail.descricao?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space8)) {
                detail.discussaoLink?.takeIf { it.isNotBlank() }?.let { link ->
                    MaratonaOutlinedButton(onClick = { runCatching { uri.openUri(link) } }) { Text("Discussão") }
                }
                detail.redeSocialLink?.takeIf { it.isNotBlank() }?.let { link ->
                    MaratonaOutlinedButton(onClick = { runCatching { uri.openUri(link) } }) { Text("Rede social") }
                }
            }
        }
    }
    detail.responsavel?.let { person ->
        item {
            PersonRow(person = person, detail = "Organização", onClick = { person.profileId?.let(onOpenPerson) })
        }
    }
}

@Composable
private fun ChallengeRow(challenge: ChallengeProgress, participating: Boolean, onClick: () -> Unit) {
    val palette = LocalMaratonaPalette.current
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = Dimens.screenPadding, vertical = Dimens.space8),
        horizontalArrangement = Arrangement.spacedBy(Dimens.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (participating) {
            Icon(
                if (challenge.concluido) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = if (challenge.concluido) "Concluído" else "Pendente",
                tint = if (challenge.concluido) palette.success else palette.inkFaint,
            )
        }
        Column(Modifier.weight(1f)) {
            Text(challenge.descricao.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            val linked = challenge.vinculados.mapNotNull { it.edicao?.titulo }
            if (linked.isNotEmpty()) {
                Text(linked.joinToString(", "), style = MaterialTheme.typography.labelMedium, color = palette.accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Text(
            when (challenge.tipo) {
                "check" -> "Marcar"
                "link" -> "Link"
                else -> "Livro"
            },
            style = MaterialTheme.typography.labelSmall,
            color = palette.inkFaint,
        )
    }
}

@Composable
private fun ChallengeSheet(
    challenge: ChallengeProgress,
    participating: Boolean,
    sending: Boolean,
    onCheck: () -> Unit,
    onSaveLink: (String) -> Unit,
    onAddBook: () -> Unit,
    onOpenBook: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalMaratonaPalette.current
    var link by remember { mutableStateOf(challenge.vinculados.firstOrNull()?.link.orEmpty()) }
    MaratonaSheet(title = challenge.categoria ?: "Desafio", subtitle = challenge.descricao, onDismiss = onDismiss) {
        if (!participating) {
            Text("Participe da maratona para registrar este desafio.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            return@MaratonaSheet
        }
        when (challenge.tipo) {
            "check" -> SendingButton(
                label = if (challenge.concluido) "Desmarcar" else "Marcar como concluído",
                sending = sending,
                onClick = onCheck,
            )
            "link" -> {
                OutlinedTextField(
                    value = link,
                    onValueChange = { link = it },
                    label = { Text("Link") },
                    singleLine = true,
                    colors = formFieldColors(palette.social),
                    modifier = Modifier.fillMaxWidth(),
                )
                SendingButton(label = "Salvar", sending = sending, onClick = { onSaveLink(link) })
            }
            else -> {
                challenge.vinculados.forEach { linked ->
                    val edition = linked.edicao
                    BookRow(
                        title = edition?.titulo ?: "Livro",
                        subtitle = edition?.authorLine,
                        coverUrl = edition?.cover,
                        detail = if (linked.completo) "Concluído" else null,
                        onClick = (linked.desafioId ?: linked.id)?.let { id -> { onOpenBook(id) } },
                    )
                }
                MaratonaButton(onClick = onAddBook, modifier = Modifier.fillMaxWidth()) {
                    Text(if (challenge.vinculados.isEmpty()) "Vincular livro" else "Vincular outro livro")
                }
                if (challenge.diario || challenge.vinculados.isEmpty()) {
                    MaratonaOutlinedButton(onClick = onCheck, modifier = Modifier.fillMaxWidth()) {
                        Text(if (challenge.concluido) "Desmarcar" else "Marcar como concluído")
                    }
                }
            }
        }
    }
}

@Composable
fun JoinSheet(title: String, needsPassword: Boolean, sending: Boolean, onJoin: (String?) -> Unit, onDismiss: () -> Unit) {
    val palette = LocalMaratonaPalette.current
    var password by remember { mutableStateOf("") }
    MaratonaSheet(title = "Participar", subtitle = title, onDismiss = onDismiss) {
        if (needsPassword) {
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Senha") },
                singleLine = true,
                colors = formFieldColors(palette.social),
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            Text("Sua participação aparece no feed de quem te segue.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        SendingButton(
            label = "Participar",
            sending = sending,
            enabled = !needsPassword || password.isNotBlank(),
            onClick = { onJoin(password.takeIf { needsPassword }) },
        )
    }
}

data class GroupReadData(val detail: EventDetail, val participants: List<Participant>, val participantCount: Int)

class GroupReadViewModel(
    private val slug: String,
    private val events: EventRepository,
    private val reading: ReadingRepository,
) : LoadViewModel<GroupReadData>() {
    init {
        load()
    }

    override suspend fun fetch(): GroupReadData = coroutineScope {
        val detail = events.groupRead(slug)
        val participants = async { runCatching { events.participants(detail.id) }.getOrNull() }
        val page = participants.await()
        GroupReadData(detail, page?.results.orEmpty(), page?.count ?: 0)
    }

    fun join(password: String?, onDone: () -> Unit) = act("Você entrou na leitura coletiva", onDone) { events.join(EventKind.GroupRead, slug, password) }

    fun leave() {
        val participation = state.value.data?.detail?.partipacao ?: return
        act("Você saiu da leitura coletiva") { events.leaveGroupRead(participation) }
    }

    fun progress(input: ProgressInput, onDone: () -> Unit) = act("Leitura registrada", onDone) { reading.updateProgress(input) }
}

@Composable
fun GroupReadScreen(slug: String, onBack: () -> Unit, onOpenBook: (String) -> Unit, onOpenPerson: (String) -> Unit, modifier: Modifier = Modifier) {
    val viewModel = maratonaViewModel(key = "lc-$slug") { GroupReadViewModel(slug, it.events, it.reading) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val palette = LocalMaratonaPalette.current
    var joining by remember { mutableStateOf(false) }
    var leaving by remember { mutableStateOf(false) }
    var progressFor by remember { mutableStateOf<Reading?>(null) }

    Column(modifier.fillMaxSize()) {
        MaratonaTopBar(title = state.data?.detail?.titulo ?: "Leitura coletiva", leading = { BackAction(onBack) })
        PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = viewModel::refresh, modifier = Modifier.weight(1f)) {
            LoadedContent(state, viewModel::refresh, viewModel::consumeNotice, placeholder = { EventDetailSkeleton(groupRead = true) }) { data ->
                val detail = data.detail
                val mine = detail.partipacao?.desafio
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Dimens.space32)) {
                    eventHeader(detail, groupRead = true, onOpenPerson = onOpenPerson)
                    item {
                        Box(Modifier.padding(horizontal = Dimens.screenPadding, vertical = Dimens.space8)) {
                            if (!detail.participando && (detail.situacao == "ativa" || detail.situacao == null)) {
                                MaratonaButton(onClick = { joining = true }, modifier = Modifier.fillMaxWidth()) { Text("Participar") }
                            }
                        }
                    }
                    if (mine != null) {
                        item { SectionHeader("Sua leitura") }
                        item {
                            MaratonaCard(modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding), onClick = { onOpenBook(mine.id) }) {
                                Text(mine.summary, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Spacer(Modifier.height(Dimens.space8))
                                ProgressTrack(mine.fraction, palette.accent, Modifier.fillMaxWidth())
                                Spacer(Modifier.height(Dimens.space12))
                                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space8)) {
                                    MaratonaButton(onClick = { progressFor = mine }, modifier = Modifier.weight(1f)) { Text("Registrar leitura") }
                                    MaratonaOutlinedButton(onClick = { leaving = true }) { Text("Sair") }
                                }
                                Spacer(Modifier.height(Dimens.space8))
                                Text(
                                    "Este registro é separado do livro da sua estante; o site mantém os dois.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.inkFaint,
                                )
                            }
                        }
                    }
                    if (data.participants.isNotEmpty()) {
                        item { SectionHeader("Participantes", trailing = data.participantCount.toString()) }
                        items(data.participants, key = { (it.participante?.profileId ?: "") + (it.livro?.id ?: "") }) { participant ->
                            PersonRow(
                                person = participant.participante,
                                detail = participant.livro?.summary,
                                onClick = { participant.participante?.profileId?.let(onOpenPerson) },
                                trailing = {
                                    participant.livro?.let {
                                        Text("${it.percent}%", style = MaterialTheme.typography.labelLarge, color = if (it.completo) palette.success else palette.accent)
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    val detail = state.data?.detail
    if (joining && detail != null) {
        JoinSheet(detail.titulo, detail.possuiSenha, state.busy, onJoin = { viewModel.join(it) { joining = false } }, onDismiss = { joining = false })
    }
    if (leaving) {
        ConfirmDialog(
            title = "Sair da leitura coletiva?",
            message = "Seu progresso nesta coletiva deixa de aparecer para o grupo.",
            confirmLabel = "Sair",
            destructive = true,
            onConfirm = { leaving = false; viewModel.leave() },
            onDismiss = { leaving = false },
        )
    }
    progressFor?.let { reading ->
        ProgressSheet(
            reading = reading.copy(edicao = reading.edicao ?: detail?.desafio?.edicao),
            sending = state.busy,
            onSubmit = { viewModel.progress(it) { progressFor = null } },
            onDismiss = { progressFor = null },
        )
    }
}

@Composable
internal fun EventDetailSkeleton(groupRead: Boolean) {
    val type = MaterialTheme.typography
    val palette = LocalMaratonaPalette.current
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding), verticalArrangement = Arrangement.spacedBy(Dimens.space8)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space16), verticalAlignment = Alignment.CenterVertically) {
                if (groupRead) {
                    Box(Modifier.size(width = 84.dp, height = 126.dp).shimmer(corner = Dimens.coverRadius))
                } else {
                    Box(Modifier.size(84.dp).shimmer(corner = 14.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SkeletonLabel("Nome do evento", type.titleLarge)
                    if (groupRead) SkeletonLabel("Livro · Autor", type.bodySmall)
                    SkeletonLabel("8 de nov – 10 de jan", type.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SoftBadge("Ativa", palette.success, Modifier.shimmer(corner = 12.dp))
                        SoftBadge("12 pessoas", palette.inkFaint, Modifier.shimmer(corner = 12.dp))
                    }
                }
            }
            Column {
                repeat(4) { index ->
                    SkeletonLabel("Uma linha de descrição com o tamanho de uma linha real", type.bodyMedium, Modifier.fillMaxWidth(if (index == 3) 0.55f else 1f))
                }
            }
            SkeletonButton(width = 112.dp)
        }
        PersonRowSkeleton()
        Spacer(Modifier.height(Dimens.space16))
        if (groupRead) {
            SectionHeader("Participantes")
            repeat(5) {
                PersonRowSkeleton(trailing = { SkeletonLabel("10%", type.labelLarge) })
            }
        } else {
            SectionHeader("Desafios")
            repeat(6) { index ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding, vertical = Dimens.space8),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.space12),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SkeletonLabel("Descrição do desafio da maratona", type.bodyMedium, Modifier.weight(1f, fill = false).fillMaxWidth(if (index % 2 == 0) 0.85f else 0.6f))
                    Spacer(Modifier.weight(1f))
                    SkeletonLabel("Livro", type.labelSmall)
                }
            }
        }
    }
}
