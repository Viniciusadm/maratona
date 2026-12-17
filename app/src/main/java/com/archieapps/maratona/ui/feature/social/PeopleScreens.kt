package com.archieapps.maratona.ui.feature.social

import com.archieapps.maratona.ui.component.PersonRowSkeleton
import com.archieapps.maratona.ui.component.SkeletonButton
import com.archieapps.maratona.ui.component.SkeletonLabel
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.archieapps.maratona.core.data.AuthRepository
import com.archieapps.maratona.core.data.SocialRepository
import com.archieapps.maratona.core.logic.DateText
import com.archieapps.maratona.core.model.Conversation
import com.archieapps.maratona.core.model.FollowEntry
import com.archieapps.maratona.core.model.Whisper
import com.archieapps.maratona.ui.LoadViewModel
import com.archieapps.maratona.ui.LoadedContent
import com.archieapps.maratona.ui.component.BackAction
import com.archieapps.maratona.ui.component.ConfirmDialog
import com.archieapps.maratona.ui.component.EmptyState
import com.archieapps.maratona.ui.component.ListSkeleton
import com.archieapps.maratona.ui.component.MaratonaOutlinedButton
import com.archieapps.maratona.ui.component.MaratonaTopBar
import com.archieapps.maratona.ui.component.PersonRow
import com.archieapps.maratona.ui.component.Segment
import com.archieapps.maratona.ui.component.SegmentedPicker
import com.archieapps.maratona.ui.component.formFieldColors
import com.archieapps.maratona.ui.design.Dimens
import com.archieapps.maratona.ui.design.LocalMaratonaPalette
import com.archieapps.maratona.ui.maratonaViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

data class ConnectionsData(val following: List<FollowEntry>, val followers: List<FollowEntry>)

class ConnectionsViewModel(private val social: SocialRepository, private val auth: AuthRepository) : LoadViewModel<ConnectionsData>() {
    var handle by mutableStateOf("")
    var found by mutableStateOf<String?>(null)
        private set

    init {
        load()
    }

    override suspend fun fetch(): ConnectionsData = coroutineScope {
        val id = auth.profileId()
        val following = async { runCatching { social.following(id).results }.getOrDefault(emptyList()) }
        val followers = async { runCatching { social.followers().results }.getOrDefault(emptyList()) }
        ConnectionsData(following.await(), followers.await())
    }

    fun find() {
        val text = handle.trim().removePrefix("@")
        if (text.isBlank()) return
        act {
            val lookup = social.profileByHandle(text)
            val id = lookup.perfil?.profileId
            if (id == null) notify("Ninguém com @$text") else found = id
        }
    }

    fun consumeFound() {
        found = null
    }

    fun unfollow(entry: FollowEntry) {
        val id = entry.perfil?.profileId ?: return
        act("Você deixou de seguir ${entry.perfil.name}") { social.unfollow(id) }
    }

    fun removeFollower(entry: FollowEntry) {
        val relation = entry.id ?: return
        act("Seguidor removido") { social.removeFollower(relation) }
    }
}

@Composable
fun ConnectionsScreen(onBack: () -> Unit, onOpenPerson: (String) -> Unit, modifier: Modifier = Modifier) {
    val viewModel = maratonaViewModel { ConnectionsViewModel(it.social, it.auth) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val palette = LocalMaratonaPalette.current
    var tab by remember { mutableIntStateOf(0) }
    var confirm by remember { mutableStateOf<Pair<FollowEntry, Boolean>?>(null) }

    LaunchedEffect(viewModel.found) {
        viewModel.found?.let {
            viewModel.consumeFound()
            onOpenPerson(it)
        }
    }

    Column(modifier.fillMaxSize()) {
        MaratonaTopBar(title = "Pessoas", leading = { BackAction(onBack) })
        Row(
            modifier = Modifier.padding(horizontal = Dimens.screenPadding, vertical = Dimens.space4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = viewModel.handle,
                onValueChange = { viewModel.handle = it.trim() },
                placeholder = { Text("Encontrar por @") },
                singleLine = true,
                colors = formFieldColors(palette.social),
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = viewModel::find, enabled = !state.busy) { Icon(Icons.Rounded.Search, contentDescription = "Procurar") }
        }
        SegmentedPicker(
            segments = listOf(Segment("Seguindo"), Segment("Seguidores")),
            selected = tab,
            onSelect = { tab = it },
            modifier = Modifier.padding(horizontal = Dimens.screenPadding, vertical = Dimens.space8),
        )
        PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = viewModel::refresh, modifier = Modifier.weight(1f)) {
            LoadedContent(state, viewModel::refresh, viewModel::consumeNotice, placeholder = { PeopleSkeleton(trailingButton = true) }) { data ->
                val list = if (tab == 0) data.following else data.followers
                if (list.isEmpty()) {
                    EmptyState(
                        title = if (tab == 0) "Você não segue ninguém" else "Nenhum seguidor ainda",
                        message = if (tab == 0) "Procure leitores pelo @ acima." else "Quando alguém te seguir, aparece aqui.",
                    )
                } else {
                    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Dimens.space32)) {
                        items(list, key = { (it.id ?: "") + (it.perfil?.profileId ?: "") }) { entry ->
                            PersonRow(
                                person = entry.perfil,
                                detail = if (entry.mutuo) "Mútuo" else entry.perfil?.handle?.let { "@$it" },
                                onClick = { entry.perfil?.profileId?.let(onOpenPerson) },
                                trailing = {
                                    MaratonaOutlinedButton(onClick = { confirm = entry to (tab == 0) }) {
                                        Text(if (tab == 0) "Seguindo" else "Remover")
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    confirm?.let { (entry, following) ->
        ConfirmDialog(
            title = if (following) "Deixar de seguir?" else "Remover seguidor?",
            message = entry.perfil?.name.orEmpty(),
            confirmLabel = if (following) "Deixar de seguir" else "Remover",
            destructive = true,
            onConfirm = {
                confirm = null
                if (following) viewModel.unfollow(entry) else viewModel.removeFollower(entry)
            },
            onDismiss = { confirm = null },
        )
    }
}

class ConversationsViewModel(private val social: SocialRepository) : LoadViewModel<List<Conversation>>() {
    init {
        load()
    }

    override suspend fun fetch(): List<Conversation> {
        val list = social.conversations().first
        runCatching { social.markWhispersRead() }
        return list
    }
}

@Composable
fun ConversationsScreen(onBack: () -> Unit, onOpen: (Conversation) -> Unit, modifier: Modifier = Modifier) {
    val viewModel = maratonaViewModel { ConversationsViewModel(it.social) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(modifier.fillMaxSize()) {
        MaratonaTopBar(title = "Sussurros", subtitle = "Conversas privadas sobre atividades", leading = { BackAction(onBack) })
        PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = viewModel::refresh, modifier = Modifier.weight(1f)) {
            LoadedContent(state, viewModel::refresh, viewModel::consumeNotice, placeholder = { PeopleSkeleton(trailingButton = false) }) { list ->
                if (list.isEmpty()) {
                    EmptyState(
                        title = "Nenhum sussurro",
                        message = "Abra uma atividade de alguém e toque em Sussurrar para começar uma conversa.",
                        icon = Icons.Rounded.Forum,
                    )
                } else {
                    LazyColumn(Modifier.fillMaxSize()) {
                        items(list, key = { it.id }) { conversation ->
                            PersonRow(
                                person = conversation.person,
                                detail = conversation.lastMessage ?: "Conversa",
                                onClick = { onOpen(conversation) },
                                trailing = {
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(DateText.ago(conversation.updatedAt), style = MaterialTheme.typography.labelSmall, color = LocalMaratonaPalette.current.inkFaint)
                                        if (conversation.unread > 0) {
                                            Text(conversation.unread.toString(), style = MaterialTheme.typography.labelMedium, color = LocalMaratonaPalette.current.social)
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

class ConversationViewModel(
    private val conversationId: String,
    private val social: SocialRepository,
    private val auth: AuthRepository,
) : LoadViewModel<List<Whisper>>() {
    var draft by mutableStateOf("")
    private var otherProfileId: String? = null

    init {
        load()
    }

    override suspend fun fetch(): List<Whisper> {
        val me = auth.profileId()
        if (otherProfileId == null) {
            otherProfileId = runCatching { social.conversations().first.firstOrNull { it.id == conversationId }?.person?.profileId }.getOrNull()
        }
        return social.whispers(conversationId, me).first.sortedBy { it.createdAt }
    }

    fun send() {
        val text = draft.trim()
        val activity = state.value.data?.lastOrNull { it.activityId != null }?.activityId
        val person = otherProfileId
        if (text.isEmpty()) return
        if (activity == null || person == null) {
            notify("Não encontrei a atividade desta conversa para responder.")
            return
        }
        act(onDone = { draft = ""; refresh() }) { social.whisper(activity, person, text) }
    }
}

@Composable
fun ConversationScreen(conversationId: String, name: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val viewModel = maratonaViewModel(key = "conversation-$conversationId") { ConversationViewModel(conversationId, it.social, it.auth) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val palette = LocalMaratonaPalette.current
    Column(modifier.fillMaxSize().imePadding()) {
        MaratonaTopBar(title = name.ifBlank { "Conversa" }, leading = { BackAction(onBack) })
        Box(Modifier.weight(1f)) {
            LoadedContent(state, viewModel::refresh, viewModel::consumeNotice, placeholder = { ConversationSkeleton() }) { list ->
                LazyColumn(
                    Modifier.fillMaxSize(),
                    reverseLayout = true,
                    contentPadding = PaddingValues(Dimens.screenPadding),
                    verticalArrangement = Arrangement.spacedBy(Dimens.space8),
                ) {
                    items(list.reversed(), key = { it.id }) { whisper ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = if (whisper.mine) Arrangement.End else Arrangement.Start) {
                            Column(
                                modifier = Modifier
                                    .widthIn(max = 300.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(if (whisper.mine) palette.socialWash else MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .padding(horizontal = Dimens.space12, vertical = Dimens.space8),
                            ) {
                                whisper.activityTitle?.let {
                                    Text("Sobre: $it", style = MaterialTheme.typography.labelSmall, color = palette.inkFaint)
                                }
                                Text(whisper.content, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text(DateText.ago(whisper.createdAt), style = MaterialTheme.typography.labelSmall, color = palette.inkFaint)
                            }
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(Dimens.space12), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = viewModel.draft,
                onValueChange = { viewModel.draft = it.take(1000) },
                placeholder = { Text("Sussurrar") },
                maxLines = 4,
                colors = formFieldColors(palette.social),
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = viewModel::send, enabled = !state.busy && viewModel.draft.isNotBlank()) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Enviar", tint = palette.social)
            }
        }
    }
}

@Composable
internal fun PeopleSkeleton(trailingButton: Boolean) {
    Column {
        repeat(8) {
            PersonRowSkeleton(
                trailing = {
                    if (trailingButton) {
                        SkeletonButton(width = 96.dp)
                    } else {
                        SkeletonLabel("há 2 h", MaterialTheme.typography.labelSmall)
                    }
                },
            )
        }
    }
}

@Composable
internal fun ConversationSkeleton() {
    val type = MaterialTheme.typography
    Column(
        modifier = Modifier.fillMaxSize().padding(Dimens.screenPadding),
        verticalArrangement = Arrangement.spacedBy(Dimens.space8, Alignment.Bottom),
    ) {
        listOf(false, true, false, true).forEach { mine ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 300.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(horizontal = Dimens.space12, vertical = Dimens.space8),
                ) {
                    SkeletonLabel(if (mine) "Uma resposta curta" else "Uma mensagem de exemplo mais longa", type.bodyMedium)
                    SkeletonLabel("há 2 h", type.labelSmall)
                }
            }
        }
    }
}
