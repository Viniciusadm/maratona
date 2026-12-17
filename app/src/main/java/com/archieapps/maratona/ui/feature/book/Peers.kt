package com.archieapps.maratona.ui.feature.book

import androidx.compose.foundation.layout.size
import com.archieapps.maratona.ui.component.SkeletonLabel
import com.archieapps.maratona.ui.component.shimmer
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.archieapps.maratona.core.logic.DateText
import com.archieapps.maratona.core.model.Emotions
import com.archieapps.maratona.core.model.HistoryEntry
import com.archieapps.maratona.core.model.Person
import com.archieapps.maratona.core.model.Ratings
import com.archieapps.maratona.core.model.Reading
import com.archieapps.maratona.ui.component.Avatar
import com.archieapps.maratona.ui.component.MaratonaCard
import com.archieapps.maratona.ui.component.MaratonaSheet
import com.archieapps.maratona.ui.component.ProgressTrack
import com.archieapps.maratona.ui.component.SectionHeader
import com.archieapps.maratona.ui.design.Dimens
import com.archieapps.maratona.ui.design.LocalMaratonaPalette

data class Peer(val person: Person?, val reading: Reading, val self: Boolean)

data class PeerNote(val peer: Peer, val entry: HistoryEntry)

data class PeerGroup(
    val title: String,
    val slug: String,
    val peers: List<Peer>,
    val notes: List<PeerNote>,
)

private const val VisiblePeers = 5
private const val VisibleNotes = 3

private fun Peer.fraction(): Float = if (reading.completo) 1f else reading.fraction

private fun PeerNote.isAhead(mine: Float): Boolean = (entry.fraction ?: peer.fraction()) > mine + 0.005f

@Composable
fun PeersSection(
    group: PeerGroup,
    notes: List<PeerNote>?,
    notesHint: Int,
    myFraction: Float,
    onOpenGroup: () -> Unit,
    onOpenPeer: (Peer) -> Unit,
    onShowAllNotes: () -> Unit,
) {
    val palette = LocalMaratonaPalette.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    val sorted = group.peers.sortedByDescending { it.fraction() }
    val shown = if (expanded) sorted else sorted.take(VisiblePeers)

    SectionHeader("Lendo junto", trailing = group.title, onTrailing = onOpenGroup)
    MaratonaCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding),
        padding = PaddingValues(vertical = Dimens.space4),
    ) {
        shown.forEach { peer -> PeerRow(peer, onClick = { onOpenPeer(peer) }) }
        if (sorted.size > VisiblePeers) {
            HorizontalDivider(color = palette.hairline)
            Text(
                if (expanded) "Mostrar menos" else "Ver todos (${sorted.size})",
                style = MaterialTheme.typography.labelLarge,
                color = palette.accent,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = Dimens.space16, vertical = Dimens.space12),
            )
        }
    }

    when {
        notes == null && notesHint > 0 -> PeerNotesSkeleton(notesHint)
        !notes.isNullOrEmpty() -> {
            SectionHeader(
                "Comentários dos colegas",
                trailing = if (notes.size > VisibleNotes) "Ver todos" else null,
                onTrailing = onShowAllNotes,
            )
            Column(
                modifier = Modifier.padding(horizontal = Dimens.screenPadding),
                verticalArrangement = Arrangement.spacedBy(Dimens.space8),
            ) {
                notes.take(VisibleNotes).forEach { note -> PeerNoteCard(note, myFraction) }
            }
        }
    }
}

@Composable
private fun PeerRow(peer: Peer, onClick: () -> Unit) {
    val palette = LocalMaratonaPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = Dimens.space16, vertical = Dimens.space8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.space12),
    ) {
        Avatar(person = peer.person, size = 32.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (peer.self) "Você" else peer.person?.nomePublico ?: "Leitor",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = if (peer.self) FontWeight.ExtraBold else FontWeight.Bold),
                    color = if (peer.self) palette.accent else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    if (peer.reading.completo) "Lido" else "${peer.reading.percent}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (peer.reading.completo) palette.success else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
            ProgressTrack(
                fraction = peer.fraction(),
                accent = when {
                    peer.reading.completo -> palette.success
                    peer.self -> palette.accent
                    else -> palette.inkFaint
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun PeerNoteCard(note: PeerNote, myFraction: Float) {
    val palette = LocalMaratonaPalette.current
    val entry = note.entry
    var revealed by remember(entry.id) { mutableStateOf(!note.isAhead(myFraction)) }
    val rating = Ratings.of(entry.avaliacao).takeIf { entry.tipo == "avaliacao" }
    MaratonaCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.space8)) {
            Avatar(person = note.peer.person, size = 28.dp)
            Text(
                note.peer.person?.nomePublico ?: "Leitor",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Text(
                listOfNotNull(
                    rating?.let { "${it.emoji} ${it.label}" } ?: entry.fraction?.let { "em ${(it * 100).toInt()}%" },
                    DateText.ago(entry.registradoAt),
                ).joinToString(" · "),
                style = MaterialTheme.typography.labelSmall,
                color = palette.inkFaint,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(Dimens.space8))
        if (revealed) {
            Text(entry.comentario.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            val emotions = entry.emocoesId.mapNotNull { Emotions.of(it) }
            if (emotions.isNotEmpty()) {
                Spacer(Modifier.height(Dimens.space8))
                Text(
                    emotions.joinToString(" · ") { it.name },
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable { revealed = true }
                    .padding(horizontal = Dimens.space12, vertical = Dimens.space12),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.space8),
            ) {
                Icon(Icons.Rounded.VisibilityOff, contentDescription = null, tint = palette.inkFaint)
                Text(
                    "Escrito mais à frente de onde você está. Toque para ver.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun PeerNotesSheet(group: PeerGroup, notes: List<PeerNote>, myFraction: Float, onDismiss: () -> Unit) {
    MaratonaSheet(title = "Comentários dos colegas", subtitle = group.title, onDismiss = onDismiss) {
        notes.forEach { note -> PeerNoteCard(note, myFraction) }
    }
}

@Composable
fun PeerHistorySheet(peer: Peer, entries: List<HistoryEntry>?, onDismiss: () -> Unit) {
    val palette = LocalMaratonaPalette.current
    MaratonaSheet(
        title = if (peer.self) "Você" else peer.person?.nomePublico ?: "Leitor",
        subtitle = peer.reading.summary,
        onDismiss = onDismiss,
    ) {
        when {
            entries == null -> repeat(3) {
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space12)) {
                    Box(Modifier.width(44.dp).height(44.dp).clip(RoundedCornerShape(22.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.fillMaxWidth(0.5f).height(14.dp).clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh))
                        Box(Modifier.fillMaxWidth(0.35f).height(12.dp).clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh))
                    }
                }
            }
            entries.isEmpty() -> Text("Nenhum registro ainda.", style = MaterialTheme.typography.bodyMedium, color = palette.inkFaint)
            else -> Column {
                val deltas = progressDeltas(entries)
                entries.forEachIndexed { index, entry ->
                    HistoryRow(entry = entry, onRemove = null, isLast = index == entries.lastIndex, delta = deltas[entry.id], inset = 0.dp)
                }
            }
        }
    }
}

@Composable
fun PeersSkeleton(peers: Int, notes: Int) {
    val type = MaterialTheme.typography
    val palette = LocalMaratonaPalette.current
    SectionHeader("Lendo junto", trailing = "Leitura coletiva", onTrailing = {}, trailingLoading = true)
    MaratonaCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding),
        padding = PaddingValues(vertical = Dimens.space4),
    ) {
        repeat(peers.coerceAtMost(VisiblePeers)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.space16, vertical = Dimens.space8),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.space12),
            ) {
                Box(Modifier.size(32.dp).shimmer(corner = 16.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) { SkeletonLabel("Nome do leitor", type.titleSmall) }
                        SkeletonLabel("10%", type.labelLarge)
                    }
                    Box(Modifier.fillMaxWidth().height(Dimens.trackHeight).clip(RoundedCornerShape(50)).background(palette.hairline))
                }
            }
        }
        if (peers > VisiblePeers) {
            HorizontalDivider(color = palette.hairline)
            Text(
                "Ver todos ($peers)",
                style = type.labelLarge,
                color = palette.accent,
                modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.space16, vertical = Dimens.space12),
            )
        }
    }
    if (notes > 0) PeerNotesSkeleton(notes)
}

@Composable
private fun PeerNotesSkeleton(count: Int) {
    val type = MaterialTheme.typography
    SectionHeader("Comentários dos colegas")
    Column(
        modifier = Modifier.padding(horizontal = Dimens.screenPadding),
        verticalArrangement = Arrangement.spacedBy(Dimens.space8),
    ) {
        repeat(count.coerceAtMost(VisibleNotes)) {
            MaratonaCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.space8)) {
                    Box(Modifier.size(28.dp).shimmer(corner = 14.dp))
                    SkeletonLabel("Nome do leitor", type.titleSmall)
                    SkeletonLabel("em 10% · há 2 h", type.labelSmall)
                }
                Spacer(Modifier.height(Dimens.space8))
                SkeletonLabel("Um comentário de exemplo com algumas palavras", type.bodyMedium, Modifier.fillMaxWidth(0.9f))
            }
        }
    }
}
