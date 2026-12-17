package com.archieapps.maratona.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.archieapps.maratona.core.model.Person
import com.archieapps.maratona.core.model.Reading
import com.archieapps.maratona.core.model.maratonaCover
import com.archieapps.maratona.ui.design.CounterStyle
import com.archieapps.maratona.ui.design.CoverShape
import com.archieapps.maratona.ui.design.Dimens
import com.archieapps.maratona.ui.design.LocalMaratonaPalette

private val PosterShape = RoundedCornerShape(16.dp)

private val PosterScrim = Brush.verticalGradient(
    0.0f to Color.Black.copy(alpha = 0.25f),
    0.22f to Color.Transparent,
    0.58f to Color.Transparent,
    1f to Color.Black.copy(alpha = 0.82f),
)

fun initialsOf(text: String): String =
    text.split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1).uppercase() }.ifEmpty { "?" }

@Composable
fun CoverImage(
    coverUrl: String?,
    title: String,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = CoverShape,
) {
    val palette = LocalMaratonaPalette.current

    Box(
        modifier = modifier
            .clip(shape)
            .background(Brush.linearGradient(listOf(palette.accentWash, palette.accent.copy(alpha = 0.32f)))),
        contentAlignment = Alignment.Center,
    ) {
        if (coverUrl.isNullOrBlank()) {
            Text(
                text = initialsOf(title),
                style = MaterialTheme.typography.headlineSmall,
                color = palette.accentInk,
            )
        } else {
            AsyncImage(
                model = coverUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
fun CoverThumb(coverUrl: String?, title: String, modifier: Modifier = Modifier, width: Dp = 48.dp) {
    CoverImage(
        coverUrl = coverUrl,
        title = title,
        modifier = modifier.size(width = width, height = width * 3 / 2),
        shape = RoundedCornerShape(if (width < 48.dp) 6.dp else 10.dp),
    )
}

@Composable
fun Avatar(person: Person?, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    val palette = LocalMaratonaPalette.current
    val image = maratonaCover(person?.imagem)

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(palette.socialWash),
        contentAlignment = Alignment.Center,
    ) {
        if (image.isNullOrBlank()) {
            Text(
                text = person?.initials ?: "?",
                style = if (size >= 56.dp) MaterialTheme.typography.titleLarge else MaterialTheme.typography.labelLarge,
                color = palette.socialInk,
            )
        } else {
            AsyncImage(
                model = image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
fun BookPoster(
    reading: Reading,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    onAdvance: (() -> Unit)? = null,
) {
    val palette = LocalMaratonaPalette.current
    val edition = reading.edicao
    val title = edition?.titulo ?: "Livro"

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Dimens.space8)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(Dimens.coverAspect)
                .clip(PosterShape)
                .clickable(onClick = onClick),
        ) {
            CoverImage(
                coverUrl = edition?.cover,
                title = title,
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(0.dp),
            )
            Box(modifier = Modifier.fillMaxSize().background(PosterScrim))
            if (reading.completo) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Lido",
                    tint = palette.success,
                    modifier = Modifier.align(Alignment.TopEnd).padding(Dimens.space8).size(20.dp),
                )
            }
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(start = Dimens.space12, end = Dimens.space8, bottom = Dimens.space12),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (reading.completo) "Lido" else "${reading.percent}%",
                    style = CounterStyle,
                    color = Color.White,
                    modifier = Modifier.weight(1f),
                )
                if (onAdvance != null && !reading.completo) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable(onClick = onAdvance),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Registrar leitura",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            if (reading.fraction > 0f && !reading.completo) {
                ProgressTrack(
                    fraction = reading.fraction,
                    accent = palette.accent,
                    track = Color.White.copy(alpha = 0.18f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = Dimens.space12, vertical = Dimens.space4),
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = Dimens.space4),
        )
    }
}

@Composable
fun BookRow(
    title: String,
    subtitle: String?,
    coverUrl: String?,
    modifier: Modifier = Modifier,
    detail: String? = null,
    fraction: Float? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
) {
    val palette = LocalMaratonaPalette.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = Dimens.screenPadding, vertical = Dimens.space8),
        horizontalArrangement = Arrangement.spacedBy(Dimens.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CoverThumb(coverUrl = coverUrl, title = title)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!detail.isNullOrBlank()) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.inkFaint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (fraction != null) {
                ProgressTrack(
                    fraction = fraction,
                    accent = palette.accent,
                    modifier = Modifier.fillMaxWidth().padding(top = Dimens.space4),
                )
            }
        }
        trailing()
    }
}

@Composable
fun PersonRow(
    person: Person?,
    modifier: Modifier = Modifier,
    detail: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = Dimens.screenPadding, vertical = Dimens.space8),
        horizontalArrangement = Arrangement.spacedBy(Dimens.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(person = person)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = person?.name ?: "Leitor",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val line = detail ?: person?.handle?.let { "@$it" }
            if (!line.isNullOrBlank()) {
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing()
    }
}

@Composable
fun EventLogo(url: String?, title: String, modifier: Modifier = Modifier, size: Dp = 56.dp) {
    val palette = LocalMaratonaPalette.current
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(palette.socialWash),
        contentAlignment = Alignment.Center,
    ) {
        if (url.isNullOrBlank()) {
            Text(text = initialsOf(title), style = MaterialTheme.typography.titleMedium, color = palette.socialInk)
        } else {
            AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
fun Dot(color: Color, modifier: Modifier = Modifier, size: Dp = 8.dp) {
    Box(modifier = modifier.width(size).size(size).clip(CircleShape).background(color))
}

@Composable
fun BookPosterSkeleton(modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Dimens.space8)) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(Dimens.coverAspect).shimmer(corner = 16.dp))
        Text(
            text = "Título do livro\nsegunda linha",
            style = MaterialTheme.typography.titleSmall,
            maxLines = 2,
            minLines = 2,
            modifier = Modifier.padding(horizontal = Dimens.space4).fillMaxWidth(0.8f).shimmer(text = true),
        )
    }
}

@Composable
fun BookRowSkeleton(modifier: Modifier = Modifier, detail: Boolean = true, track: Boolean = true) {
    val type = MaterialTheme.typography
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding, vertical = Dimens.space8),
        horizontalArrangement = Arrangement.spacedBy(Dimens.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(width = 48.dp, height = 72.dp).shimmer(corner = 10.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SkeletonLabel("Título do livro", type.titleSmall)
            SkeletonLabel("Nome do autor", type.bodySmall)
            if (detail) SkeletonLabel("48 de 480 páginas · 10%", type.labelMedium)
            if (track) Box(Modifier.fillMaxWidth().padding(top = Dimens.space4).height(Dimens.trackHeight).shimmer(2.dp))
        }
    }
}

@Composable
fun PersonRowSkeleton(modifier: Modifier = Modifier, detail: Boolean = true, trailing: @Composable () -> Unit = {}) {
    val type = MaterialTheme.typography
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding, vertical = Dimens.space8),
        horizontalArrangement = Arrangement.spacedBy(Dimens.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).shimmer(corner = 20.dp))
        Column(modifier = Modifier.weight(1f)) {
            SkeletonLabel("Nome do leitor", type.titleSmall)
            if (detail) SkeletonLabel("@usuario", type.bodySmall)
        }
        trailing()
    }
}
