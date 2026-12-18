package com.archieapps.maratona.ui.feature.book

import androidx.compose.material.icons.rounded.Edit
import androidx.compose.ui.unit.Dp
import com.archieapps.maratona.ui.component.shimmer
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.archieapps.maratona.core.logic.DateText
import com.archieapps.maratona.core.model.Emotions
import com.archieapps.maratona.core.model.HistoryEntry
import com.archieapps.maratona.core.model.Ratings
import com.archieapps.maratona.ui.design.Dimens
import com.archieapps.maratona.ui.component.CoverThumb
import com.archieapps.maratona.ui.design.Ember
import com.archieapps.maratona.ui.design.Lilac
import com.archieapps.maratona.ui.design.LocalMaratonaPalette

@Composable
fun DayDivider(label: String, modifier: Modifier = Modifier) {
    val palette = LocalMaratonaPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = Dimens.screenPadding, end = Dimens.screenPadding, top = Dimens.space20, bottom = Dimens.space12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.space12),
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = palette.accent, maxLines = 1)
        Box(Modifier.weight(1f).height(Dimens.hairline).background(palette.hairline))
    }
}

@Composable
fun HistoryRow(
    entry: HistoryEntry,
    onRemove: (() -> Unit)?,
    title: String? = null,
    onClick: (() -> Unit)? = null,
    isLast: Boolean = false,
    delta: String? = null,
    inset: Dp = Dimens.screenPadding,
    onEdit: (() -> Unit)? = null,
    coverUrl: String? = null,
) {
    val palette = LocalMaratonaPalette.current
    val rating = Ratings.of(entry.avaliacao).takeIf { entry.tipo == "avaliacao" }
    val tint = when {
        rating != null -> Ember
        entry.tipo == "pausa" -> palette.warn
        entry.completo -> palette.success
        else -> Lilac
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(start = inset, end = if (inset == 0.dp) 0.dp else Dimens.space8),
    ) {
        Column(modifier = Modifier.width(44.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            EntryMarker(entry = entry, emoji = rating?.emoji, tint = tint)
            if (!isLast) {
                Box(
                    Modifier
                        .padding(vertical = 4.dp)
                        .width(2.dp)
                        .weight(1f)
                        .clip(CircleShape)
                        .background(palette.hairline),
                )
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = Dimens.space12, bottom = if (isLast) Dimens.space8 else Dimens.space20),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (title != null && coverUrl != null) {
                    CoverThumb(coverUrl = coverUrl, title = title, width = 34.dp, modifier = Modifier.padding(end = Dimens.space12))
                }
                Column(modifier = Modifier.weight(1f)) {
                    if (title != null) {
                        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            rating?.label ?: entry.kindLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (rating != null || entry.completo || entry.tipo == "pausa") tint else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                        DateText.clock(entry.registradoAt)?.let {
                            Text("· $it", style = MaterialTheme.typography.labelMedium, color = palette.inkFaint, maxLines = 1)
                        }
                    }
                    if (rating == null && entry.tipo != "pausa") {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(entry.amount, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            delta?.let {
                                Text(it, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.accent, maxLines = 1)
                            }
                        }
                    }
                }
                if (onEdit != null && entry.self && entry.tipo != "pausa") {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onEdit),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Editar registro", tint = palette.inkFaint, modifier = Modifier.size(18.dp))
                    }
                }
                if (onRemove != null && entry.self) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onRemove),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Apagar registro", tint = palette.inkFaint, modifier = Modifier.size(18.dp))
                    }
                }
            }
            entry.comentario?.takeIf { it.isNotBlank() }?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 12.dp, bottomStart = 12.dp, bottomEnd = 12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .border(Dimens.hairline, palette.hairline, RoundedCornerShape(topStart = 4.dp, topEnd = 12.dp, bottomStart = 12.dp, bottomEnd = 12.dp))
                        .padding(horizontal = Dimens.space12, vertical = 10.dp),
                )
            }
            val emotions = entry.emocoesId.mapNotNull { Emotions.of(it) }
            if (emotions.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    emotions.forEach { emotion ->
                        val color = Color(emotion.color)
                        Text(
                            emotion.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = color,
                            maxLines = 1,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(color.copy(alpha = 0.12f))
                                .border(Dimens.hairline, color.copy(alpha = 0.4f), CircleShape)
                                .padding(horizontal = 9.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EntryMarker(entry: HistoryEntry, emoji: String?, tint: Color) {
    val palette = LocalMaratonaPalette.current
    val fraction = if (emoji == null && entry.tipo != "pausa") entry.fraction else null
    Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
        val track = palette.hairline
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 3.dp.toPx()
            val inset = stroke / 2
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawCircle(color = Color.Black, radius = size.minDimension / 2 - stroke)
            drawArc(color = track, startAngle = 0f, sweepAngle = 360f, useCenter = false, topLeft = Offset(inset, inset), size = arcSize, style = Stroke(stroke))
            val sweep = 360f * (fraction ?: if (emoji != null || entry.tipo == "pausa") 1f else 0f)
            if (sweep > 0f) {
                drawArc(color = tint, startAngle = -90f, sweepAngle = sweep, useCenter = false, topLeft = Offset(inset, inset), size = arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            }
        }
        when {
            emoji != null -> Text(emoji, fontSize = 18.sp)
            entry.tipo == "pausa" -> Icon(Icons.Rounded.Pause, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            entry.completo -> Icon(Icons.Rounded.Check, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            fraction != null -> Text(
                "${(fraction * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, letterSpacing = 0.sp),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            else -> Text(entry.amount.substringBefore(' '), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
        }
    }
}

fun progressDeltas(entries: List<HistoryEntry>): Map<String, String> {
    val progress = entries.filter { it.tipo != "avaliacao" && it.tipo != "pausa" }
    return progress.zipWithNext().mapNotNull { (newer, older) ->
        if (newer.mode != older.mode) return@mapNotNull null
        val diff = newer.lidas - older.lidas
        if (diff <= 0) return@mapNotNull null
        val text = when (newer.mode) {
            com.archieapps.maratona.core.model.ReadingMode.Pages -> "+${diff.toLong()} pág."
            com.archieapps.maratona.core.model.ReadingMode.Percent -> "+${diff.toLong()}%"
            com.archieapps.maratona.core.model.ReadingMode.Duration -> "+${diff.toLong()} min"
        }
        newer.id to text
    }.toMap()
}

@Composable
fun HistoryTimelineSkeleton(rows: Int = 3, withTitle: Boolean = false) {
    val type = MaterialTheme.typography
    val palette = LocalMaratonaPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Dimens.screenPadding, end = Dimens.screenPadding, top = Dimens.space20, bottom = Dimens.space12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.space12),
    ) {
        Text("hoje", style = type.titleMedium.copy(fontWeight = FontWeight.ExtraBold), maxLines = 1, modifier = Modifier.shimmer(text = true))
        Box(Modifier.weight(1f).height(Dimens.hairline).background(palette.hairline))
    }
    repeat(rows) { index ->
        val last = index == rows - 1
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(start = Dimens.screenPadding, end = Dimens.space8),
        ) {
            Column(modifier = Modifier.width(44.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(44.dp).shimmer(corner = 22.dp))
                if (!last) Box(Modifier.padding(vertical = 4.dp).width(2.dp).weight(1f).clip(CircleShape).background(palette.hairline))
            }
            Column(
                modifier = Modifier.weight(1f).padding(start = Dimens.space12, bottom = if (last) Dimens.space8 else Dimens.space20),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        if (withTitle) Text("Título do livro", style = type.titleSmall, maxLines = 1, modifier = Modifier.shimmer(text = true))
                        Text("Progresso · 13:46", style = type.labelLarge.copy(fontWeight = FontWeight.ExtraBold), maxLines = 1, modifier = Modifier.shimmer(text = true))
                        Text("48 de 480 páginas", style = type.bodySmall, maxLines = 1, modifier = Modifier.shimmer(text = true))
                    }
                    Spacer(Modifier.size(32.dp))
                }
            }
        }
    }
}
