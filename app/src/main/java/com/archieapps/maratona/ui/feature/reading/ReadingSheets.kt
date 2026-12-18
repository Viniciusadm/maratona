package com.archieapps.maratona.ui.feature.reading

import androidx.compose.runtime.LaunchedEffect
import com.archieapps.maratona.core.logic.ProgressMath
import com.archieapps.maratona.ui.component.TimeField
import com.archieapps.maratona.core.logic.DateText
import com.archieapps.maratona.core.model.HistoryEntry
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.archieapps.maratona.core.data.ProgressInput
import com.archieapps.maratona.core.data.RatingInput
import com.archieapps.maratona.core.model.Emotions
import com.archieapps.maratona.core.model.Rating
import com.archieapps.maratona.core.model.Ratings
import com.archieapps.maratona.core.model.Reading
import com.archieapps.maratona.core.model.ReadingMode
import com.archieapps.maratona.core.model.Visibility
import com.archieapps.maratona.ui.component.DateField
import com.archieapps.maratona.ui.component.MaratonaSheet
import com.archieapps.maratona.ui.component.Segment
import com.archieapps.maratona.ui.component.SegmentedPicker
import com.archieapps.maratona.ui.component.SelectableChip
import com.archieapps.maratona.ui.component.SendingButton
import com.archieapps.maratona.ui.component.formFieldColors
import com.archieapps.maratona.ui.design.Dimens
import com.archieapps.maratona.ui.design.LocalMaratonaPalette
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

fun localTimeOf(raw: String?): LocalTime? {
    val text = raw?.trim().orEmpty()
    if (text.length <= 10 || text[10] != 'T') return null
    return runCatching { java.time.Instant.parse(text).atZone(ZoneId.systemDefault()).toLocalTime().withSecond(0).withNano(0) }.getOrNull()
}

private fun at(day: LocalDate, time: LocalTime): String =
    day.atTime(time).atZone(ZoneId.systemDefault()).toInstant().toString()

fun editedAt(original: String?, day: String, time: LocalTime? = null): String? {
    val chosen = runCatching { LocalDate.parse(day) }.getOrNull() ?: return original
    val originalTime = localTimeOf(original)
    val sameDay = DateText.parse(original) == chosen
    val sameTime = time == null || time == originalTime
    if (original != null && sameDay && sameTime) return original
    return at(chosen, time ?: originalTime ?: LocalTime.NOON)
}

fun registeredAt(day: String, time: LocalTime? = null): String? {
    val date = runCatching { LocalDate.parse(day) }.getOrNull() ?: return null
    if (time == null) {
        if (date == LocalDate.now()) return null
        return at(date, LocalTime.NOON)
    }
    return at(date, time)
}

private fun Double.plain(): String = if (this % 1.0 == 0.0) toLong().toString() else toString()

@Composable
fun ProgressSheet(
    reading: Reading,
    sending: Boolean,
    onSubmit: (ProgressInput) -> Unit,
    onDismiss: () -> Unit,
    editing: HistoryEntry? = null,
) {
    val palette = LocalMaratonaPalette.current
    var mode by remember { mutableStateOf(editing?.mode ?: reading.mode) }
    var amount by remember { mutableStateOf((editing?.lidas ?: reading.lidas).plain()) }
    var total by remember {
        mutableStateOf(
            when {
                editing == null -> reading.total?.toString().orEmpty()
                editing.mode == ReadingMode.Pages -> (editing.numPaginas ?: reading.total)?.toString().orEmpty()
                editing.mode == ReadingMode.Duration -> (editing.tempoDuracao ?: reading.total)?.toString().orEmpty()
                else -> ""
            },
        )
    }
    var comment by remember { mutableStateOf(editing?.comentario.orEmpty()) }
    var emotions by remember { mutableStateOf(editing?.emocoesId.orEmpty()) }
    var visibility by remember { mutableIntStateOf(Visibility.entries.indexOf(editing?.let { Visibility.of(it.visibilidade) } ?: Visibility.Public)) }
    var day by remember { mutableStateOf((DateText.parse(editing?.registradoAt) ?: LocalDate.now()).toString()) }
    val initialTime = remember { localTimeOf(editing?.registradoAt) ?: LocalTime.now().withSecond(0).withNano(0) }
    var time by remember { mutableStateOf(initialTime) }
    var showEmotions by remember { mutableStateOf(editing?.emocoesId?.isNotEmpty() == true) }

    val totalNumber = total.toIntOrNull()
    val value = amount.replace(',', '.').toDoubleOrNull()
    val pageTotal = reading.numPaginas ?: reading.edicao?.numeroPaginas
    val linkedTotal = if (mode == ReadingMode.Percent) pageTotal else totalNumber
    var linked by remember(mode) { mutableStateOf("") }
    fun linkedFrom(text: String): String {
        val number = text.replace(',', '.').toDoubleOrNull() ?: return ""
        return if (mode == ReadingMode.Percent) ProgressMath.readOf(number, linkedTotal)?.toString().orEmpty()
        else ProgressMath.percentOf(number, linkedTotal)?.toString().orEmpty()
    }
    fun updateAmount(text: String) {
        amount = text
        linked = linkedFrom(text)
    }
    LaunchedEffect(mode, linkedTotal) { linked = linkedFrom(amount) }
    val unit = when (mode) {
        ReadingMode.Pages -> "Página atual"
        ReadingMode.Percent -> "Porcentagem"
        ReadingMode.Duration -> "Minutos ouvidos"
    }
    val max = when (mode) {
        ReadingMode.Percent -> 100.0
        else -> totalNumber?.toDouble()
    }

    MaratonaSheet(title = if (editing == null) "Registrar leitura" else "Editar registro", subtitle = reading.title, onDismiss = onDismiss) {
        SegmentedPicker(
            segments = ReadingMode.entries.map { Segment(it.label) },
            selected = mode.ordinal,
            onSelect = { index ->
                val next = ReadingMode.entries[index]
                if (next != mode) {
                    mode = next
                    amount = ""
                    total = when (next) {
                        ReadingMode.Pages -> (reading.numPaginas ?: reading.edicao?.numeroPaginas)?.toString().orEmpty()
                        ReadingMode.Duration -> (reading.tempoDuracao ?: reading.edicao?.tempoDuracao)?.takeIf { it > 0 }?.toString().orEmpty()
                        ReadingMode.Percent -> ""
                    }
                }
            },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space8)) {
            OutlinedTextField(
                value = amount,
                onValueChange = { updateAmount(it.filter { c -> c.isDigit() || c == ',' || c == '.' }) },
                label = { Text(unit) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = formFieldColors(palette.accent),
                modifier = Modifier.weight(1f),
            )
            if (linkedTotal != null && linkedTotal > 0) {
                OutlinedTextField(
                    value = linked,
                    onValueChange = { text ->
                        val clean = text.filter { c -> c.isDigit() || c == ',' || c == '.' }
                        linked = clean
                        val number = clean.replace(',', '.').toDoubleOrNull()
                        amount = when {
                            number == null -> ""
                            mode == ReadingMode.Percent -> ProgressMath.percentOf(number, linkedTotal)?.toString().orEmpty()
                            else -> ProgressMath.readOf(number, linkedTotal)?.toString().orEmpty()
                        }
                    },
                    label = { Text(if (mode == ReadingMode.Percent) "Página" else "%") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = formFieldColors(palette.accent),
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (mode != ReadingMode.Percent) {
            Row {
                OutlinedTextField(
                    value = total,
                    onValueChange = { total = it.filter(Char::isDigit) },
                    label = { Text(if (mode == ReadingMode.Pages) "Total de páginas" else "Total (min)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = formFieldColors(palette.accent),
                    modifier = Modifier.weight(1f),
                )
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.space8), verticalArrangement = Arrangement.spacedBy(Dimens.space8)) {
            val steps = when (mode) {
                ReadingMode.Pages -> listOf(10, 25, 50)
                ReadingMode.Percent -> listOf(5, 10, 25)
                ReadingMode.Duration -> listOf(15, 30, 60)
            }
            steps.forEach { step ->
                SelectableChip(
                    label = "+$step",
                    selected = false,
                    accent = palette.accent,
                    onClick = {
                        val next = (value ?: reading.lidas) + step
                        updateAmount((max?.let { next.coerceAtMost(it) } ?: next).plain())
                    },
                )
            }
            if (max != null) {
                SelectableChip(label = "Terminei", selected = value == max, accent = palette.success, onClick = { updateAmount(max.plain()) })
            }
        }
        OutlinedTextField(
            value = comment,
            onValueChange = { comment = it.take(9999) },
            label = { Text("Comentário (opcional)") },
            minLines = 2,
            colors = formFieldColors(palette.accent),
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = if (emotions.isEmpty()) "Adicionar emoções" else "Emoções: ${Emotions.names(emotions)}",
            style = MaterialTheme.typography.labelLarge,
            color = palette.accent,
            modifier = Modifier.clickable { showEmotions = !showEmotions }.padding(vertical = Dimens.space4),
        )
        if (showEmotions) {
            EmotionPicker(selected = emotions, onChange = { emotions = it })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space8)) {
            DateField(label = "Data", value = day, onValue = { day = it.ifBlank { LocalDate.now().toString() } }, clearable = false, modifier = Modifier.weight(1.4f))
            TimeField(label = "Hora", value = time, onValue = { time = it }, modifier = Modifier.weight(1f))
        }
        Text("Quem vê", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        SegmentedPicker(
            segments = Visibility.entries.map { Segment(it.label) },
            selected = visibility,
            onSelect = { visibility = it },
        )
        SendingButton(
            label = "Salvar",
            sending = sending,
            enabled = value != null && (max == null || value <= max),
            onClick = {
                onSubmit(
                    ProgressInput(
                        readingId = reading.id,
                        read = value ?: 0.0,
                        mode = mode,
                        totalPages = if (mode == ReadingMode.Pages) totalNumber else null,
                        totalMinutes = if (mode == ReadingMode.Duration) totalNumber else null,
                        comment = comment,
                        emotions = emotions,
                        visibility = Visibility.entries[visibility].wire,
                        registeredAt = when {
                            editing != null -> editedAt(editing.registradoAt, day, time)
                            time == initialTime -> registeredAt(day)
                            else -> registeredAt(day, time)
                        },
                        historyId = editing?.id,
                    ),
                )
            },
        )
    }
}

@Composable
fun EmotionPicker(selected: List<Int>, onChange: (List<Int>) -> Unit, limit: Int = 6) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Emotions.all.forEach { emotion ->
            val active = emotion.id in selected
            SelectableChip(
                label = emotion.name,
                selected = active,
                accent = Color(emotion.color),
                onClick = {
                    onChange(
                        when {
                            active -> selected - emotion.id
                            selected.size >= limit -> selected
                            else -> selected + emotion.id
                        },
                    )
                },
            )
        }
    }
}

@Composable
fun RatingSheet(
    reading: Reading,
    sending: Boolean,
    onSubmit: (RatingInput) -> Unit,
    onDismiss: () -> Unit,
    editing: HistoryEntry? = null,
) {
    val palette = LocalMaratonaPalette.current
    var rating by remember { mutableStateOf(Ratings.of(editing?.avaliacao ?: reading.avaliacaoTipo)) }
    var comment by remember { mutableStateOf(if (editing != null) editing.comentario.orEmpty() else reading.avaliacaoComentario.orEmpty()) }
    var emotions by remember { mutableStateOf(editing?.emocoesId.orEmpty()) }
    var visibility by remember { mutableIntStateOf(Visibility.entries.indexOf(editing?.let { Visibility.of(it.visibilidade) } ?: Visibility.Public)) }
    var day by remember { mutableStateOf((DateText.parse(editing?.registradoAt) ?: LocalDate.now()).toString()) }
    val initialTime = remember { localTimeOf(editing?.registradoAt) ?: LocalTime.now().withSecond(0).withNano(0) }
    var time by remember { mutableStateOf(initialTime) }
    var showEmotions by remember { mutableStateOf(editing?.emocoesId?.isNotEmpty() == true) }

    MaratonaSheet(title = if (editing == null) "Avaliar" else "Editar avaliação", subtitle = reading.title, onDismiss = onDismiss) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.space8), verticalArrangement = Arrangement.spacedBy(Dimens.space8)) {
            Ratings.all.forEach { option ->
                RatingOption(option = option, selected = rating == option, onClick = { rating = option })
            }
        }
        OutlinedTextField(
            value = comment,
            onValueChange = { comment = it.take(9999) },
            label = { Text("Resenha (opcional)") },
            minLines = 3,
            colors = formFieldColors(palette.accent),
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = if (emotions.isEmpty()) "Adicionar emoções" else "Emoções: ${Emotions.names(emotions)}",
            style = MaterialTheme.typography.labelLarge,
            color = palette.accent,
            modifier = Modifier.clickable { showEmotions = !showEmotions }.padding(vertical = Dimens.space4),
        )
        if (showEmotions) EmotionPicker(selected = emotions, onChange = { emotions = it })
        if (editing != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space8)) {
                DateField(label = "Data", value = day, onValue = { day = it.ifBlank { LocalDate.now().toString() } }, clearable = false, modifier = Modifier.weight(1.4f))
                TimeField(label = "Hora", value = time, onValue = { time = it }, modifier = Modifier.weight(1f))
            }
        }
        Text("Quem vê", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        SegmentedPicker(
            segments = Visibility.entries.map { Segment(it.label) },
            selected = visibility,
            onSelect = { visibility = it },
        )
        SendingButton(
            label = "Salvar avaliação",
            sending = sending,
            enabled = rating != null,
            onClick = {
                val chosen = rating ?: return@SendingButton
                onSubmit(
                    RatingInput(
                        readingId = reading.id,
                        rating = chosen.code,
                        comment = comment,
                        emotions = emotions,
                        visibility = Visibility.entries[visibility].wire,
                        createHistory = editing == null,
                        historyId = editing?.id,
                        registeredAt = editing?.let { editedAt(it.registradoAt, day, time) },
                    ),
                )
            },
        )
    }
}

@Composable
private fun RatingOption(option: Rating, selected: Boolean, onClick: () -> Unit) {
    val color = Color(option.color)
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) color.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(1.dp, if (selected) color else LocalMaratonaPalette.current.hairline, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = Dimens.space12, vertical = Dimens.space8),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(option.emoji, style = MaterialTheme.typography.titleLarge)
        Text(option.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun ShelfPickerSheet(
    title: String,
    shelves: List<Pair<String, String>>,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
    subtitle: String? = null,
    checked: Set<String> = emptySet(),
) {
    MaratonaSheet(title = title, subtitle = subtitle, onDismiss = onDismiss) {
        if (shelves.isEmpty()) {
            Text("Você ainda não tem estantes.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        shelves.forEach { (id, name) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable { onPick(id) }
                    .padding(horizontal = Dimens.space16, vertical = Dimens.space12),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface)
                if (id in checked) Text("✓", color = LocalMaratonaPalette.current.success)
            }
        }
    }
}
