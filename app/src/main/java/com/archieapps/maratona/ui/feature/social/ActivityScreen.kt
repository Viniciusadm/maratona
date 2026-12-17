package com.archieapps.maratona.ui.feature.social

import androidx.compose.foundation.layout.size
import com.archieapps.maratona.ui.component.SkeletonLabel
import com.archieapps.maratona.ui.component.shimmer
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.archieapps.maratona.core.data.SocialRepository
import com.archieapps.maratona.core.logic.DateText
import com.archieapps.maratona.core.model.Activity
import com.archieapps.maratona.core.model.Comment
import com.archieapps.maratona.ui.LoadViewModel
import com.archieapps.maratona.ui.LoadedContent
import com.archieapps.maratona.ui.component.Avatar
import com.archieapps.maratona.ui.component.BackAction
import com.archieapps.maratona.ui.component.ConfirmDialog
import com.archieapps.maratona.ui.component.ListSkeleton
import com.archieapps.maratona.ui.component.MaratonaSheet
import com.archieapps.maratona.ui.component.MaratonaTopBar
import com.archieapps.maratona.ui.component.SectionHeader
import com.archieapps.maratona.ui.component.SendingButton
import com.archieapps.maratona.ui.component.formFieldColors
import com.archieapps.maratona.ui.design.Dimens
import com.archieapps.maratona.ui.design.LocalMaratonaPalette
import com.archieapps.maratona.ui.maratonaViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

data class ActivityData(val activity: Activity, val comments: List<Comment>)

class ActivityViewModel(private val activityId: String, private val social: SocialRepository) : LoadViewModel<ActivityData>() {
    var draft by mutableStateOf("")
    var replyTo by mutableStateOf<Comment?>(null)
    var editing by mutableStateOf<Comment?>(null)
    var removed by mutableStateOf(false)
        private set

    init {
        load()
    }

    override suspend fun fetch(): ActivityData = coroutineScope {
        val activity = async { social.activity(activityId) }
        val comments = async { runCatching { social.comments(activityId) }.getOrDefault(emptyList()) }
        ActivityData(activity.await(), comments.await())
    }

    fun send() {
        val text = draft.trim()
        if (text.isEmpty()) return
        val editingComment = editing
        val reply = replyTo
        act(onDone = {
            draft = ""
            replyTo = null
            editing = null
            refresh()
        }) {
            if (editingComment != null) social.editComment(editingComment.id, text)
            else social.comment(activityId, text, reply?.id)
        }
    }

    fun startEdit(comment: Comment) {
        editing = comment
        replyTo = null
        draft = comment.conteudo.orEmpty()
    }

    fun cancelCompose() {
        editing = null
        replyTo = null
        draft = ""
    }

    fun removeComment(comment: Comment) = act("Comentário apagado", onDone = ::refresh) { social.removeComment(comment.id) }
    fun hideComment(comment: Comment) = act("Comentário ocultado", onDone = ::refresh) { social.hideComment(comment.id) }

    fun love() {
        val activity = state.value.data?.activity ?: return
        val loved = !activity.amei
        updateData { it.copy(activity = it.activity.copy(amei = loved, totalAmei = (it.activity.totalAmei + if (loved) 1 else -1).coerceAtLeast(0))) }
        act { social.love(activity.id, loved) }
    }

    fun whisper(text: String, onDone: () -> Unit) {
        val activity = state.value.data?.activity ?: return
        val person = activity.responsavel?.profileId ?: return
        act("Sussurro enviado", onDone) { social.whisper(activity.id, person, text) }
    }

    fun removeActivity() = act("Atividade apagada", onDone = { removed = true }) { social.removeActivity(activityId) }
}

@Composable
fun ActivityScreen(
    activityId: String,
    onBack: () -> Unit,
    onOpenPerson: (String) -> Unit,
    onOpenMarathon: (String) -> Unit,
    onOpenGroupRead: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = maratonaViewModel(key = "activity-$activityId") { ActivityViewModel(activityId, it.social) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val palette = LocalMaratonaPalette.current
    var removing by remember { mutableStateOf<Comment?>(null) }
    var whispering by remember { mutableStateOf(false) }
    var removingActivity by remember { mutableStateOf(false) }

    if (viewModel.removed) androidx.compose.runtime.LaunchedEffect(Unit) { onBack() }

    Column(modifier.fillMaxSize().imePadding()) {
        MaratonaTopBar(
            title = "Atividade",
            leading = { BackAction(onBack) },
            actions = {
                val activity = state.data?.activity
                if (activity != null && !activity.self && activity.responsavel?.profileId != null) {
                    androidx.compose.material3.TextButton(onClick = { whispering = true }) { Text("Sussurrar", color = palette.social) }
                }
            },
        )
        PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = viewModel::refresh, modifier = Modifier.weight(1f)) {
            LoadedContent(state, viewModel::refresh, viewModel::consumeNotice, placeholder = { ActivitySkeleton() }) { data ->
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Dimens.space16)) {
                    item {
                        ActivityCard(
                            activity = data.activity,
                            onOpen = null,
                            onLove = viewModel::love,
                            onOpenPerson = onOpenPerson,
                            onOpenEvent = { openEvent(it, onOpenMarathon, onOpenGroupRead) },
                            onRemove = { removingActivity = true },
                        )
                    }
                    item { SectionHeader("Comentários", trailing = data.comments.size.takeIf { it > 0 }?.toString()) }
                    if (!data.activity.podeVerComentarios) {
                        item { Hint("Os comentários desta atividade são privados.") }
                    } else if (data.comments.isEmpty()) {
                        item { Hint("Nenhum comentário ainda.") }
                    }
                    items(data.comments, key = { it.id }) { comment ->
                        CommentItem(
                            comment = comment,
                            canHide = data.activity.self,
                            onOpenPerson = onOpenPerson,
                            onReply = { viewModel.replyTo = it; viewModel.editing = null },
                            onEdit = viewModel::startEdit,
                            onRemove = { removing = it },
                            onHide = viewModel::hideComment,
                        )
                    }
                }
            }
        }
        val activity = state.data?.activity
        if (activity != null && activity.podeComentar) {
            Composer(viewModel = viewModel, sending = state.busy)
        }
    }

    removing?.let { comment ->
        ConfirmDialog(
            title = "Apagar comentário?",
            message = comment.conteudo.orEmpty().take(120),
            confirmLabel = "Apagar",
            destructive = true,
            onConfirm = { removing = null; viewModel.removeComment(comment) },
            onDismiss = { removing = null },
        )
    }
    if (removingActivity) {
        ConfirmDialog(
            title = "Apagar atividade?",
            message = "Ela some do feed de todo mundo, com os comentários.",
            confirmLabel = "Apagar",
            destructive = true,
            onConfirm = { removingActivity = false; viewModel.removeActivity() },
            onDismiss = { removingActivity = false },
        )
    }
    if (whispering) {
        WhisperSheet(
            name = state.data?.activity?.responsavel?.name.orEmpty(),
            sending = state.busy,
            onSend = { viewModel.whisper(it) { whispering = false } },
            onDismiss = { whispering = false },
        )
    }
}

@Composable
private fun Hint(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = Dimens.screenPadding),
    )
}

@Composable
private fun CommentItem(
    comment: Comment,
    canHide: Boolean,
    onOpenPerson: (String) -> Unit,
    onReply: (Comment) -> Unit,
    onEdit: (Comment) -> Unit,
    onRemove: (Comment) -> Unit,
    onHide: (Comment) -> Unit,
    depth: Int = 0,
) {
    val palette = LocalMaratonaPalette.current
    var menu by remember { mutableStateOf(false) }
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Dimens.screenPadding + (depth * 40).dp, end = Dimens.space4, top = Dimens.space8, bottom = Dimens.space4),
            horizontalArrangement = Arrangement.spacedBy(Dimens.space12),
        ) {
            Avatar(person = comment.autor, size = 32.dp, modifier = Modifier.clickable { comment.autor?.profileId?.let(onOpenPerson) })
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space8), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        comment.autor?.name ?: "Leitor",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Text(DateText.ago(comment.createdAt), style = MaterialTheme.typography.labelSmall, color = palette.inkFaint)
                }
                Text(comment.conteudo.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                if (depth == 0) {
                    Text(
                        "Responder",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.social,
                        modifier = Modifier.clickable { onReply(comment) }.padding(vertical = 2.dp),
                    )
                }
            }
            if (comment.self || canHide) {
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, contentDescription = "Opções do comentário", tint = palette.inkFaint) }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        if (comment.self) {
                            DropdownMenuItem(text = { Text("Editar") }, onClick = { menu = false; onEdit(comment) })
                            DropdownMenuItem(text = { Text("Apagar", color = MaterialTheme.colorScheme.error) }, onClick = { menu = false; onRemove(comment) })
                        } else {
                            DropdownMenuItem(text = { Text("Ocultar") }, onClick = { menu = false; onHide(comment) })
                        }
                    }
                }
            }
        }
        comment.respostas.forEach { reply ->
            CommentItem(reply, canHide, onOpenPerson, onReply, onEdit, onRemove, onHide, depth = 1)
        }
    }
}

@Composable
private fun Composer(viewModel: ActivityViewModel, sending: Boolean) {
    val palette = LocalMaratonaPalette.current
    Column(Modifier.fillMaxWidth().padding(horizontal = Dimens.space12, vertical = Dimens.space8)) {
        val context = viewModel.editing?.let { "Editando comentário" } ?: viewModel.replyTo?.let { "Respondendo ${it.autor?.name ?: ""}" }
        if (context != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(context, style = MaterialTheme.typography.labelMedium, color = palette.social, modifier = Modifier.weight(1f))
                IconButton(onClick = viewModel::cancelCompose) { Icon(Icons.Rounded.Close, contentDescription = "Cancelar") }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = viewModel.draft,
                onValueChange = { viewModel.draft = it.take(1000) },
                placeholder = { Text("Escreva um comentário") },
                maxLines = 4,
                colors = formFieldColors(palette.social),
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = viewModel::send, enabled = !sending && viewModel.draft.isNotBlank()) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Enviar", tint = palette.social)
            }
        }
    }
}

@Composable
fun WhisperSheet(name: String, sending: Boolean, onSend: (String) -> Unit, onDismiss: () -> Unit) {
    val palette = LocalMaratonaPalette.current
    var text by remember { mutableStateOf("") }
    MaratonaSheet(title = "Sussurrar para $name", subtitle = "Só vocês dois veem.", onDismiss = onDismiss) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it.take(1000) },
            placeholder = { Text("Mensagem") },
            minLines = 3,
            colors = formFieldColors(palette.social),
            modifier = Modifier.fillMaxWidth(),
        )
        SendingButton(label = "Enviar", sending = sending, enabled = text.isNotBlank(), onClick = { onSend(text) })
    }
}

@Composable
internal fun ActivitySkeleton() {
    val type = MaterialTheme.typography
    Column {
        ActivityCardSkeleton()
        SectionHeader("Comentários")
        repeat(2) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = Dimens.screenPadding, end = Dimens.screenPadding, top = Dimens.space8, bottom = Dimens.space4),
                horizontalArrangement = Arrangement.spacedBy(Dimens.space12),
            ) {
                Box(Modifier.size(32.dp).shimmer(corner = 16.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SkeletonLabel("Nome do leitor", type.titleSmall)
                    SkeletonLabel("Um comentário de exemplo", type.bodyMedium, Modifier.fillMaxWidth(0.85f))
                    SkeletonLabel("Responder", type.labelMedium, Modifier.padding(vertical = 2.dp))
                }
            }
        }
    }
}
