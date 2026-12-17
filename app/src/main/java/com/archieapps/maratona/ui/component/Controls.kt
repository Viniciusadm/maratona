package com.archieapps.maratona.ui.component

import com.archieapps.maratona.ui.design.OnLilac
import com.archieapps.maratona.ui.design.Lilac
import com.archieapps.maratona.ui.design.VioletShelf
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.offset
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.archieapps.maratona.ui.design.CounterStyle
import com.archieapps.maratona.ui.design.Dimens
import com.archieapps.maratona.ui.design.LocalMaratonaPalette
import com.archieapps.maratona.ui.design.MetricNumberStyle

fun Modifier.clickableRow(onClick: () -> Unit): Modifier = this.clickable(onClick = onClick)

@Composable
fun ProgressTrack(
    fraction: Float,
    accent: Color,
    modifier: Modifier = Modifier,
    track: Color = LocalMaratonaPalette.current.elevatedTop,
) {
    val animated by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 600),
        label = "progress",
    )

    Box(
        modifier = modifier
            .height(Dimens.trackHeight)
            .clip(CircleShape)
            .background(track),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animated)
                .height(Dimens.trackHeight)
                .clip(CircleShape)
                .background(accent),
        )
    }
}

@Composable
fun MaratonaCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = MaterialTheme.colorScheme.surfaceContainer,
    padding: PaddingValues = PaddingValues(Dimens.space16),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(color)
            .border(Dimens.hairline, LocalMaratonaPalette.current.hairline, MaterialTheme.shapes.large)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        content = content,
    )
}

@Composable
fun AdvanceButton(
    accent: Color,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit = {},
) {
    val background = if (enabled) accent.copy(alpha = 0.16f) else LocalMaratonaPalette.current.elevatedHigh
    val content = if (enabled) accent else LocalMaratonaPalette.current.inkFaint

    Box(
        modifier = modifier
            .size(Dimens.advanceButton)
            .clip(CircleShape)
            .background(background)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = contentDescription,
            tint = content,
        )
    }
}

@Composable
fun StarRating(
    stars: Int,
    modifier: Modifier = Modifier,
    max: Int = 5,
    onRate: ((Int) -> Unit)? = null,
) {
    val palette = LocalMaratonaPalette.current

    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        (1..max).forEach { index ->
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = null,
                tint = if (index <= stars) palette.accent else palette.elevatedTop,
                modifier = Modifier
                    .size(18.dp)
                    .then(if (onRate != null) Modifier.clickable { onRate(index) } else Modifier),
            )
        }
    }
}

@Composable
fun MetricTile(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(Dimens.hairline, LocalMaratonaPalette.current.hairline, MaterialTheme.shapes.large)
            .padding(Dimens.space12),
        verticalArrangement = Arrangement.spacedBy(Dimens.space8),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
        }
        BasicText(
            text = value,
            style = MetricNumberStyle.copy(color = MaterialTheme.colorScheme.onSurface),
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(
                minFontSize = 14.sp,
                maxFontSize = MetricNumberStyle.fontSize,
                stepSize = 1.sp,
            ),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private val MaratonaButtonShape = RoundedCornerShape(10.dp)
private val MaratonaButtonPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
private val MaratonaTextButtonPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
private val MaratonaButtonMinHeight = 42.dp

@Composable
fun MaratonaButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    content: @Composable RowScope.() -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = MaratonaButtonMinHeight),
        enabled = enabled,
        shape = MaratonaButtonShape,
        colors = colors,
        contentPadding = MaratonaButtonPadding,
        content = content,
    )
}

@Composable
fun MaratonaOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.filledTonalButtonColors(
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ),
    content: @Composable RowScope.() -> Unit,
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier
            .defaultMinSize(minHeight = MaratonaButtonMinHeight)
            .border(Dimens.hairline, LocalMaratonaPalette.current.hairline, MaratonaButtonShape),
        enabled = enabled,
        shape = MaratonaButtonShape,
        colors = colors,
        contentPadding = MaratonaButtonPadding,
        content = content,
    )
}

@Composable
fun MaratonaTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.textButtonColors(),
    contentPadding: PaddingValues = MaratonaTextButtonPadding,
    content: @Composable RowScope.() -> Unit,
) {
    TextButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = MaratonaButtonShape,
        colors = colors,
        contentPadding = contentPadding,
        content = content,
    )
}

@Composable
fun SelectableChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.background)
            .border(
                width = Dimens.hairline,
                color = if (selected) MaterialTheme.colorScheme.primary else LocalMaratonaPalette.current.hairline,
                shape = CircleShape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
fun ShelfFrame(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = VioletShelf,
    padding: PaddingValues = PaddingValues(Dimens.space16),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = MaterialTheme.shapes.large
    Box(modifier = modifier.padding(end = 6.dp, bottom = 6.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 6.dp, y = 6.dp)
                .clip(shape)
                .background(color),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(MaterialTheme.colorScheme.background)
                .border(2.dp, color, shape)
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(padding),
            content = content,
        )
    }
}

@Composable
fun CountPill(text: String, modifier: Modifier = Modifier, color: Color = Lilac) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = OnLilac,
        maxLines = 1,
        modifier = modifier
            .clip(CircleShape)
            .background(color)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

@Composable
fun MetricTileSkeleton(label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(Dimens.hairline, LocalMaratonaPalette.current.hairline, MaterialTheme.shapes.large)
            .padding(Dimens.space12),
        verticalArrangement = Arrangement.spacedBy(Dimens.space8),
    ) {
        SkeletonLabel("12", MetricNumberStyle)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}
