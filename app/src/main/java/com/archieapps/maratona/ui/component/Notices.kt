package com.archieapps.maratona.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.archieapps.maratona.ui.design.Dimens
import com.archieapps.maratona.ui.design.LocalMaratonaPalette
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf

val LocalMaratonaSnackbar = staticCompositionLocalOf { SnackbarHostState() }

@Composable
fun NoticeEffect(notice: String?, onConsume: () -> Unit) {
    val host = LocalMaratonaSnackbar.current

    LaunchedEffect(notice) {
        val message = notice ?: return@LaunchedEffect

        host.showSnackbar(message, duration = SnackbarDuration.Short)
        onConsume()
    }
}

@Composable
fun InlineBanner(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.CloudOff,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
) {
    val palette = LocalMaratonaPalette.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.screenPadding, vertical = Dimens.space4)
            .clip(MaterialTheme.shapes.medium)
            .background(palette.warnWash)
            .padding(start = Dimens.space12, end = Dimens.space8, top = Dimens.space8, bottom = Dimens.space8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.space8),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.warn,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (actionLabel != null) {
            MaratonaTextButton(onClick = onAction) {
                Text(text = actionLabel, color = palette.warn)
            }
        }
    }
}
