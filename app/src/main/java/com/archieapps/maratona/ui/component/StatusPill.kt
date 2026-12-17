package com.archieapps.maratona.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.archieapps.maratona.ui.design.StatusActive
import com.archieapps.maratona.ui.design.StatusCasual
import com.archieapps.maratona.ui.design.StatusDone
import com.archieapps.maratona.ui.design.StatusDropped
import com.archieapps.maratona.ui.design.StatusPaused
import com.archieapps.maratona.ui.design.StatusQueued
import com.archieapps.maratona.ui.design.StatusWaiting

data class StatusVisual(val label: String, val color: Color, val icon: ImageVector)

fun statusVisual(wire: String?): StatusVisual? = when (wire) {
    "assistindo" -> StatusVisual("Assistindo", StatusActive, Icons.Rounded.PlayArrow)
    "reading" -> StatusVisual("Lendo", StatusActive, Icons.Rounded.PlayArrow)
    "playing" -> StatusVisual("Jogando", StatusActive, Icons.Rounded.PlayArrow)
    "para_assistir" -> StatusVisual("Para assistir", StatusQueued, Icons.Rounded.Bookmark)
    "backlog" -> StatusVisual("Fila", StatusQueued, Icons.Rounded.Bookmark)
    "casual" -> StatusVisual("Casual", StatusCasual, Icons.Rounded.AllInclusive)
    "espera" -> StatusVisual("Em espera", StatusWaiting, Icons.Rounded.HourglassTop)
    "pausado", "paused" -> StatusVisual("Pausado", StatusPaused, Icons.Rounded.Pause)
    "completo", "completed" -> StatusVisual("Completo", StatusDone, Icons.Rounded.DoneAll)
    "desistido", "dropped" -> StatusVisual("Abandonado", StatusDropped, Icons.Rounded.Close)
    else -> null
}

@Composable
fun StatusPill(
    wire: String?,
    modifier: Modifier = Modifier,
) {
    val visual = statusVisual(wire) ?: return

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(visual.color.copy(alpha = 0.14f))
            .padding(start = 8.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = visual.icon,
            contentDescription = null,
            tint = visual.color,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = visual.label,
            style = MaterialTheme.typography.labelMedium,
            color = visual.color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun StatusDot(
    wire: String?,
    modifier: Modifier = Modifier,
) {
    val visual = statusVisual(wire) ?: return

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.62f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(visual.color),
        )
        Text(
            text = visual.label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
