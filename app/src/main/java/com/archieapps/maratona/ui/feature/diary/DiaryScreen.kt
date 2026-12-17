package com.archieapps.maratona.ui.feature.diary

import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.CheckCircle
import com.archieapps.maratona.ui.component.shimmer
import com.archieapps.maratona.ui.component.SkeletonLabel
import com.archieapps.maratona.ui.component.ProgressTrack
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Check
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.archieapps.maratona.core.data.ProfileRepository
import com.archieapps.maratona.core.data.TaskInput
import com.archieapps.maratona.core.logic.DateText
import com.archieapps.maratona.core.model.Diary
import com.archieapps.maratona.core.model.DiaryTask
import com.archieapps.maratona.core.model.Emotions
import com.archieapps.maratona.core.model.TaskCategories
import com.archieapps.maratona.ui.LoadViewModel
import com.archieapps.maratona.ui.LoadedContent
import com.archieapps.maratona.ui.component.BackAction
import com.archieapps.maratona.ui.component.MaratonaCard
import com.archieapps.maratona.ui.component.MaratonaOutlinedButton
import com.archieapps.maratona.ui.component.MaratonaSheet
import com.archieapps.maratona.ui.component.MaratonaTopBar
import com.archieapps.maratona.ui.component.SectionHeader
import com.archieapps.maratona.ui.component.SelectableChip
import com.archieapps.maratona.ui.component.SendingButton
import com.archieapps.maratona.ui.component.formFieldColors
import com.archieapps.maratona.ui.design.Dimens
import com.archieapps.maratona.ui.design.LocalMaratonaPalette
import com.archieapps.maratona.ui.maratonaViewModel
import java.time.LocalDate

class DiaryViewModel(start: LocalDate, private val profiles: ProfileRepository) : LoadViewModel<Diary>() {
    var day by mutableStateOf(start)
        private set

    init {
        load()
    }

    override suspend fun fetch(): Diary = profiles.diary(day.toString())

    fun move(days: Long) = select(day.plusDays(days))

    fun select(date: LocalDate) {
        val limit = LocalDate.now().plusDays(FutureDays)
        val next = if (date.isAfter(limit)) limit else date
        if (next == day) return
        day = next
        load()
    }

    fun quickAdd(description: String) {
        val diary = state.value.data ?: return
        val text = description.trim()
        if (text.isEmpty()) return
        act {
            profiles.saveTask(TaskInput(null, diary.id, text, TaskCategories.READING, null, false))
        }
    }

    fun setEmotion(id: Int?) {
        val diary = state.value.data ?: return
        updateData { it.copy(emocaoId = id?.toString()) }
        act { profiles.saveDiary(diary.id, id, diary.comentario.orEmpty()) }
    }

    fun saveComment(text: String) {
        val diary = state.value.data ?: return
        act("Anotação salva") { profiles.saveDiary(diary.id, diary.emocaoId?.toIntOrNull(), text) }
    }

    fun toggle(task: DiaryTask) {
        updateData { d -> d.copy(tarefas = d.tarefas.map { if (it.id == task.id) it.copy(concluido = !it.concluido) else it }) }
        act { profiles.updateTask(task.id, done = !task.concluido) }
    }

    fun saveTask(task: DiaryTask?, description: String, categoryId: String, onDone: () -> Unit) {
        val diary = state.value.data ?: return
        act(if (task == null) "Tarefa criada" else "Tarefa salva", onDone) {
            profiles.saveTask(TaskInput(task?.id, diary.id, description, categoryId, task?.leituraId, task?.progresso ?: false))
        }
    }

    fun removeTask(task: DiaryTask) {
        updateData { d -> d.copy(tarefas = d.tarefas.filterNot { it.id == task.id }) }
        act("Tarefa removida") { profiles.removeTask(task.id) }
    }

    fun copyFromYesterday() {
        val diary = state.value.data ?: return
        act("Tarefas copiadas de ontem") {
            val yesterday = profiles.diary(day.minusDays(1).toString())
            profiles.copyTasks(diary.id, yesterday.id)
        }
    }
}

@Composable
fun DiaryScreen(start: String?, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val initial = start?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: LocalDate.now()
    val viewModel = maratonaViewModel(key = "diary") { DiaryViewModel(initial, it.profiles) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<DiaryTask?>(null) }
    var pickingMood by remember { mutableStateOf(false) }

    Column(modifier.fillMaxSize().imePadding()) {
        MaratonaTopBar(
            title = "Diário",
            subtitle = DateText.short(viewModel.day.toString()).replaceFirstChar(Char::uppercase) + " · " + DateText.long(viewModel.day.toString()),
            leading = { BackAction(onBack) },
            actions = {
                if (viewModel.day != LocalDate.now()) {
                    MaratonaOutlinedButton(onClick = { viewModel.select(LocalDate.now()) }) { Text("Hoje") }
                }
            },
        )
        WeekStrip(day = viewModel.day, onSelect = viewModel::select)
        LoadedContent(state, viewModel::refresh, viewModel::consumeNotice, placeholder = { DiarySkeleton() }) { diary ->
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = Dimens.space32),
            ) {
                SectionHeader("Humor")
                MoodCard(emotionId = diary.emocaoId?.toIntOrNull(), onClick = { pickingMood = true })
                val tasks = diary.tarefas.sortedBy { it.indice ?: 0 }
                val done = tasks.count { it.concluido }
                SectionHeader("Tarefas", trailing = if (tasks.isEmpty()) null else "$done/${tasks.size}")
                TasksCard(
                    tasks = tasks,
                    onToggle = viewModel::toggle,
                    onEdit = { editing = it },
                    onAdd = viewModel::quickAdd,
                    onCopyYesterday = viewModel::copyFromYesterday,
                    busy = state.busy,
                )
                SectionHeader("Anotação")
                NoteField(
                    key = diary.id,
                    saved = diary.comentario.orEmpty(),
                    sending = state.busy,
                    onSave = viewModel::saveComment,
                )
            }
        }
    }

    if (pickingMood) {
        MoodSheet(
            selected = state.data?.emocaoId?.toIntOrNull(),
            onPick = { id -> viewModel.setEmotion(id); pickingMood = false },
            onDismiss = { pickingMood = false },
        )
    }
    editing?.let { task ->
        TaskSheet(
            task = task,
            sending = state.busy,
            onSave = { description, category -> viewModel.saveTask(task, description, category) { editing = null } },
            onRemove = { viewModel.removeTask(task); editing = null },
            onDismiss = { editing = null },
        )
    }
}

private val weekdayNames = listOf("seg", "ter", "qua", "qui", "sex", "sáb", "dom")
private const val PastDays = 60L
private const val FutureDays = 7L

@Composable
private fun WeekStrip(day: LocalDate, onSelect: (LocalDate) -> Unit) {
    val palette = LocalMaratonaPalette.current
    val today = LocalDate.now()
    val first = today.minusDays(PastDays)
    val days = remember(today) { (0..PastDays + FutureDays).map { first.plusDays(it) } }
    val index = days.indexOf(day).coerceAtLeast(0)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (index - 3).coerceAtLeast(0))
    LaunchedEffect(day) {
        val visible = listState.layoutInfo.visibleItemsInfo
        if (visible.none { it.index == index && it.offset >= 0 && it.offset + it.size <= listState.layoutInfo.viewportEndOffset }) {
            listState.animateScrollToItem((index - 3).coerceAtLeast(0))
        }
    }
    LazyRow(
        state = listState,
        contentPadding = PaddingValues(horizontal = Dimens.screenPadding, vertical = Dimens.space8),
        horizontalArrangement = Arrangement.spacedBy(Dimens.space8),
        modifier = Modifier.fillMaxWidth(),
    ) {
        items(days, key = { it.toEpochDay() }) { date ->
            val selected = date == day
            val shape = RoundedCornerShape(14.dp)
            Column(
                modifier = Modifier
                    .width(52.dp)
                    .clip(shape)
                    .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer)
                    .border(Dimens.hairline, if (selected) Color.Transparent else palette.hairline, shape)
                    .clickable { onSelect(date) }
                    .padding(vertical = Dimens.space8),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    weekdayNames[date.dayOfWeek.value - 1],
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) MaterialTheme.colorScheme.onPrimary else palette.inkFaint,
                    maxLines = 1,
                )
                Text(
                    date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = when {
                        selected -> MaterialTheme.colorScheme.onPrimary
                        date.isAfter(today) -> palette.inkFaint
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                )
                Box(
                    Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(if (date == today) (if (selected) MaterialTheme.colorScheme.onPrimary else palette.accent) else Color.Transparent),
                )
            }
        }
    }
}

@Composable
private fun MoodCard(emotionId: Int?, onClick: () -> Unit) {
    val palette = LocalMaratonaPalette.current
    val emotion = emotionId?.let { Emotions.of(it) }
    MaratonaCard(modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.space12)) {
            val color = emotion?.let { Color(it.color) } ?: palette.inkFaint
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(color.copy(alpha = 0.16f)).border(1.5.dp, color.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(if (emotion == null) Icons.Rounded.Add else Icons.Rounded.Favorite, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    emotion?.name?.replaceFirstChar(Char::uppercase) ?: "Como você se sentiu?",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    if (emotion == null) "Toque para escolher" else "Toque para trocar",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = palette.inkFaint)
        }
    }
}

private val moodGroups = listOf(
    "verde" to "Em paz",
    "amarelo" to "Feliz",
    "roxo" to "Com energia",
    "laranja" to "Inquieto",
    "vermelho" to "Abalado",
    "azul" to "Pra baixo",
    "marrom" to "Chocado ou indiferente",
)

@Composable
private fun MoodSheet(selected: Int?, onPick: (Int?) -> Unit, onDismiss: () -> Unit) {
    MaratonaSheet(title = "Como você se sentiu?", onDismiss = onDismiss) {
        moodGroups.forEach { (group, label) ->
            val emotions = Emotions.all.filter { it.group == group }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(label, style = MaterialTheme.typography.labelLarge, color = Color(emotions.first().color))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    emotions.forEach { emotion ->
                        SelectableChip(
                            label = emotion.name,
                            selected = selected == emotion.id,
                            accent = Color(emotion.color),
                            onClick = { onPick(if (selected == emotion.id) null else emotion.id) },
                        )
                    }
                }
            }
        }
        if (selected != null) {
            MaratonaOutlinedButton(onClick = { onPick(null) }, modifier = Modifier.fillMaxWidth()) { Text("Limpar humor") }
        }
    }
}

@Composable
private fun TasksCard(
    tasks: List<DiaryTask>,
    onToggle: (DiaryTask) -> Unit,
    onEdit: (DiaryTask) -> Unit,
    onAdd: (String) -> Unit,
    onCopyYesterday: () -> Unit,
    busy: Boolean,
) {
    val palette = LocalMaratonaPalette.current
    var draft by remember { mutableStateOf("") }
    MaratonaCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding),
        padding = PaddingValues(start = Dimens.space16, end = Dimens.space4, top = Dimens.space8, bottom = Dimens.space8),
    ) {
        if (tasks.isNotEmpty()) {
            val done = tasks.count { it.concluido }
            ProgressTrack(
                fraction = done / tasks.size.toFloat(),
                accent = palette.success,
                modifier = Modifier.fillMaxWidth().padding(end = Dimens.space12, top = Dimens.space8, bottom = Dimens.space4),
            )
        }
        tasks.forEach { task ->
            TaskLine(
                task = task,
                onToggle = { onToggle(task) },
                trailing = {
                    IconButton(onClick = { onEdit(task) }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Editar tarefa", tint = palette.inkFaint, modifier = Modifier.size(18.dp))
                    }
                },
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.space12)) {
            Icon(Icons.Rounded.Add, contentDescription = null, tint = palette.accent, modifier = Modifier.size(22.dp))
            BasicTextField(
                value = draft,
                onValueChange = { draft = it.take(200) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(palette.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onAdd(draft); draft = "" }),
                decorationBox = { inner ->
                    Box(Modifier.padding(vertical = 14.dp)) {
                        if (draft.isEmpty()) Text("Adicionar tarefa", style = MaterialTheme.typography.bodyMedium, color = palette.inkFaint)
                        inner()
                    }
                },
                modifier = Modifier.weight(1f),
            )
            if (draft.isNotBlank()) {
                IconButton(onClick = { onAdd(draft); draft = "" }, enabled = !busy) {
                    Icon(Icons.Rounded.Check, contentDescription = "Salvar tarefa", tint = palette.accent)
                }
            }
        }
        if (tasks.isEmpty()) {
            Text(
                "Copiar tarefas de ontem",
                style = MaterialTheme.typography.labelLarge,
                color = palette.accent,
                modifier = Modifier.clip(MaterialTheme.shapes.small).clickable(onClick = onCopyYesterday).padding(vertical = Dimens.space8),
            )
        }
    }
}

@Composable
private fun NoteField(key: String, saved: String, sending: Boolean, onSave: (String) -> Unit) {
    val palette = LocalMaratonaPalette.current
    var text by remember(key) { mutableStateOf(saved) }
    val changed = text != saved
    OutlinedTextField(
        value = text,
        onValueChange = { text = it.take(5000) },
        placeholder = { Text("Como foi o dia?") },
        minLines = 3,
        colors = formFieldColors(palette.accent),
        supportingText = if (changed) ({ Text("Alterações não salvas") }) else null,
        trailingIcon = if (changed) ({
            IconButton(onClick = { onSave(text) }, enabled = !sending) {
                Icon(Icons.Rounded.Check, contentDescription = "Salvar anotação", tint = palette.accent)
            }
        }) else null,
        modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding),
    )
}

@Composable
internal fun DiarySkeleton() {
    val type = MaterialTheme.typography
    Column(Modifier.fillMaxSize()) {
        SectionHeader("Humor")
        MaratonaCard(modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.space12)) {
                Box(Modifier.size(40.dp).shimmer(corner = 20.dp))
                Column(Modifier.weight(1f)) {
                    SkeletonLabel("Como você se sentiu?", type.titleMedium)
                    SkeletonLabel("Toque para escolher", type.bodySmall)
                }
                Spacer(Modifier.size(24.dp))
            }
        }
        SectionHeader("Tarefas")
        MaratonaCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding),
            padding = PaddingValues(start = Dimens.space16, end = Dimens.space4, top = Dimens.space8, bottom = Dimens.space8),
        ) {
            repeat(2) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.space12),
                ) {
                    Box(Modifier.size(22.dp).shimmer(corner = 11.dp))
                    Column(Modifier.weight(1f)) {
                        SkeletonLabel("Descrição da tarefa", type.bodyMedium)
                        SkeletonLabel("Leitura", type.labelSmall)
                    }
                    Spacer(Modifier.size(48.dp))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.space12)) {
                Box(Modifier.size(22.dp).shimmer(corner = 11.dp))
                SkeletonLabel("Adicionar tarefa", type.bodyMedium, Modifier.padding(vertical = 14.dp))
            }
        }
        SectionHeader("Anotação")
        OutlinedTextField(
            value = "",
            onValueChange = {},
            minLines = 3,
            modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding).shimmer(corner = 6.dp),
        )
    }
}

@Composable
private fun TaskSheet(
    task: DiaryTask?,
    sending: Boolean,
    onSave: (String, String) -> Unit,
    onRemove: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    val palette = LocalMaratonaPalette.current
    var description by remember { mutableStateOf(task?.descricao.orEmpty()) }
    var category by remember { mutableStateOf(task?.categoriaId ?: TaskCategories.READING) }
    MaratonaSheet(title = if (task == null) "Nova tarefa" else "Editar tarefa", onDismiss = onDismiss) {
        OutlinedTextField(
            value = description,
            onValueChange = { description = it.take(200) },
            label = { Text("Descrição") },
            colors = formFieldColors(palette.accent),
            modifier = Modifier.fillMaxWidth(),
        )
        Text("Categoria", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.space8), verticalArrangement = Arrangement.spacedBy(Dimens.space8)) {
            TaskCategories.all.forEach { option ->
                Row(
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.medium)
                        .background(if (category == option.id) Color(option.color).copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh)
                        .clickable { category = option.id }
                        .padding(horizontal = Dimens.space12, vertical = Dimens.space8),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(Color(option.color)))
                    Text(option.name, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
        SendingButton(label = "Salvar", sending = sending, enabled = description.isNotBlank(), onClick = { onSave(description, category) })
        if (onRemove != null) {
            MaratonaOutlinedButton(onClick = onRemove, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Remover tarefa", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun TaskLine(task: DiaryTask, onToggle: () -> Unit, modifier: Modifier = Modifier, trailing: @Composable () -> Unit = {}) {
    val palette = LocalMaratonaPalette.current
    val category = TaskCategories.of(task.categoriaId)
    Row(
        modifier = modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable(onClick = onToggle).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.space12),
    ) {
        Icon(
            imageVector = if (task.concluido) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = if (task.concluido) "Feita" else "Por fazer",
            tint = if (task.concluido) palette.success else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                task.descricao,
                style = MaterialTheme.typography.bodyMedium,
                color = if (task.concluido) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(Color(category.color)))
                Text(category.name, style = MaterialTheme.typography.labelSmall, color = palette.inkFaint)
                task.porcentagem?.takeIf { task.progresso }?.let {
                    Text("· $it%", style = MaterialTheme.typography.labelSmall, color = palette.inkFaint)
                }
            }
        }
        trailing()
    }
}
