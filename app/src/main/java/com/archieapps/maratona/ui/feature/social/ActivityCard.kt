package com.archieapps.maratona.ui.feature.social

import com.archieapps.maratona.ui.component.SkeletonLabel
import com.archieapps.maratona.ui.component.shimmer
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.archieapps.maratona.core.logic.DateText
import com.archieapps.maratona.core.model.Activity
import com.archieapps.maratona.core.model.Emotions
import com.archieapps.maratona.core.model.Ratings
import com.archieapps.maratona.ui.component.Avatar
import com.archieapps.maratona.ui.component.CoverThumb
import com.archieapps.maratona.ui.component.EventLogo
import com.archieapps.maratona.ui.component.MaratonaCard
import com.archieapps.maratona.ui.design.Dimens
import com.archieapps.maratona.ui.design.LocalMaratonaPalette
import com.archieapps.maratona.core.model.maratonaCover

@Composable
fun ActivityCard(
    activity: Activity,
    onOpen: (() -> Unit)?,
    onLove: () -> Unit,
    onOpenPerson: (String) -> Unit,
    onOpenEvent: (Activity) -> Unit,
    onRemove: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val palette = LocalMaratonaPalette.current
    var menu by remember { mutableStateOf(false) }
    val person = activity.responsavel

    MaratonaCard(
        modifier = modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding, vertical = 6.dp),
        onClick = onOpen,
        padding = androidx.compose.foundation.layout.PaddingValues(start = Dimens.space16, end = Dimens.space4, top = Dimens.space12, bottom = Dimens.space4),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.space12)) {
            Avatar(
                person = person,
                size = 36.dp,
                modifier = Modifier.clickable { person?.profileId?.let(onOpenPerson) },
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = person?.name ?: "Leitor",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${activity.headline} · ${DateText.ago(activity.createdAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (onRemove != null && activity.self) {
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, contentDescription = "Mais opções", tint = palette.inkFaint) }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text("Apagar atividade", color = MaterialTheme.colorScheme.error) },
                            onClick = { menu = false; onRemove() },
                        )
                    }
                }
            }
        }

        Column(Modifier.padding(end = Dimens.space12, top = Dimens.space12)) {
            ActivityBody(activity = activity, onOpenEvent = { onOpenEvent(activity) })
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onLove) {
                Icon(
                    imageVector = if (activity.amei) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (activity.amei) "Desfazer amei" else "Amei",
                    tint = if (activity.amei) Color(0xFFF43F5E) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            if (activity.totalAmei > 0) {
                Text(activity.totalAmei.toString(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (activity.podeVerComentarios && onOpen != null) {
                Spacer(Modifier.size(Dimens.space8))
                IconButton(onClick = onOpen) {
                    Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = "Comentários", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
                }
                activity.totalComentarios?.takeIf { it > 0 }?.let {
                    Text(it.toString(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun ActivityBody(activity: Activity, onOpenEvent: () -> Unit) {
    val palette = LocalMaratonaPalette.current
    val history = activity.historico
    val edition = activity.edicao ?: history?.userDesafio?.edicao
    val event = activity.maratona

    when {
        event != null -> Row(
            modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable(onClick = onOpenEvent),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.space12),
        ) {
            EventLogo(url = maratonaCover(event.logoUrl), title = event.titulo.orEmpty(), size = 44.dp)
            Text(event.titulo.orEmpty(), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        }

        edition != null -> Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space12)) {
            CoverThumb(coverUrl = edition.cover, title = edition.titulo, width = 44.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(edition.titulo, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(edition.authorLine, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                if (history != null) {
                    val rating = Ratings.of(history.avaliacao).takeIf { history.tipo == "avaliacao" }
                    Text(
                        text = rating?.let { "${it.emoji} ${it.label}" } ?: if (history.completo) "Terminou · ${history.amount}" else history.amount,
                        style = MaterialTheme.typography.labelLarge,
                        color = rating?.let { Color(it.color) } ?: palette.accent,
                    )
                }
            }
        }

        else -> activity.detail?.takeIf { it.isNotBlank() }?.let {
            Text(it, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        }
    }
    history?.comentario?.takeIf { it.isNotBlank() }?.let {
        Spacer(Modifier.height(Dimens.space8))
        Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
    if (history != null && history.emocoesId.isNotEmpty()) {
        Spacer(Modifier.height(Dimens.space4))
        Text(Emotions.names(history.emocoesId), style = MaterialTheme.typography.labelMedium, color = palette.inkFaint)
    }
}

@Composable
fun ActivityCardSkeleton(modifier: Modifier = Modifier) {
    val type = MaterialTheme.typography
    MaratonaCard(
        modifier = modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding, vertical = 6.dp),
        padding = androidx.compose.foundation.layout.PaddingValues(start = Dimens.space16, end = Dimens.space4, top = Dimens.space12, bottom = Dimens.space4),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.space12)) {
            Box(Modifier.size(36.dp).shimmer(corner = 18.dp))
            Column(Modifier.weight(1f)) {
                SkeletonLabel("Nome do leitor", type.titleSmall)
                SkeletonLabel("está lendo · há 2 h", type.bodySmall)
            }
            Spacer(Modifier.size(48.dp))
        }
        Column(Modifier.padding(end = Dimens.space12, top = Dimens.space12)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space12)) {
                Box(Modifier.size(width = 44.dp, height = 66.dp).shimmer(corner = 6.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SkeletonLabel("Título do livro", type.titleSmall)
                    SkeletonLabel("Autor", type.bodySmall)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) { Box(Modifier.size(20.dp).shimmer(corner = 10.dp)) }
            Spacer(Modifier.size(Dimens.space8))
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) { Box(Modifier.size(19.dp).shimmer(corner = 6.dp)) }
        }
    }
}
