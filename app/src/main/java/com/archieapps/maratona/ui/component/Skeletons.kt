package com.archieapps.maratona.ui.component

import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.composed
import androidx.compose.ui.platform.testTag
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.remember
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.archieapps.maratona.ui.design.Dimens
import com.archieapps.maratona.ui.design.LocalMaratonaPalette

@Composable
fun SkeletonBlock(
    modifier: Modifier = Modifier,
    corner: Dp = 8.dp,
) {
    val palette = LocalMaratonaPalette.current
    val transition = rememberInfiniteTransition(label = "skeleton")
    val shift = transition.animateFloat(
        initialValue = -600f,
        targetValue = 600f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shift",
    )
    val colors = listOf(palette.elevatedHigh, palette.elevatedTop, palette.elevatedHigh)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(corner))
            .drawBehind {
                val offset = shift.value

                drawRect(
                    Brush.linearGradient(
                        colors = colors,
                        start = Offset(offset, 0f),
                        end = Offset(offset + 300f, 0f),
                    ),
                )
            },
    )
}

@Composable
fun SkeletonLine(
    height: Dp,
    modifier: Modifier = Modifier,
    widthFraction: Float = 1f,
) {
    SkeletonBlock(
        modifier = modifier
            .fillMaxWidth(widthFraction)
            .height(height),
        corner = 4.dp,
    )
}

@Composable
fun SkeletonPill(
    width: Dp,
    modifier: Modifier = Modifier,
    height: Dp = 26.dp,
    corner: Dp = 8.dp,
) {
    SkeletonBlock(
        modifier = modifier
            .width(width)
            .height(height),
        corner = corner,
    )
}

@Composable
fun SkeletonCircle(
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val palette = LocalMaratonaPalette.current

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(palette.elevatedHigh),
    )
}

@Composable
fun SkeletonSectionHeader(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.screenPadding, vertical = Dimens.space8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SkeletonLine(height = 14.dp, widthFraction = 0.32f, modifier = Modifier.weight(1f))
        SkeletonPill(width = 48.dp, height = 14.dp, corner = 4.dp)
    }
}

@Composable
fun SkeletonCard(
    modifier: Modifier = Modifier,
    corner: Dp = 14.dp,
    padding: Dp = Dimens.space12,
    spacing: Dp = Dimens.space8,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(corner))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(padding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing),
    ) {
        content()
    }
}

@Composable
fun SkeletonInfoGrid(
    rows: Int,
    modifier: Modifier = Modifier,
) {
    val palette = LocalMaratonaPalette.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer),
    ) {
        repeat(rows) { index ->
            if (index > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(Dimens.hairline)
                        .background(palette.hairline),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .padding(horizontal = Dimens.space12),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.space8),
            ) {
                SkeletonLine(height = 14.dp, widthFraction = 0.34f, modifier = Modifier.weight(1f))
                SkeletonPill(width = 72.dp, height = 14.dp, corner = 4.dp)
            }
        }
    }
}

@Composable
fun SkeletonButtonRow(
    widths: List<Dp>,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimens.space8),
    ) {
        widths.forEach { width ->
            SkeletonPill(width = width, height = 40.dp, corner = 10.dp)
        }
    }
}

@Composable
fun SkeletonChipRow(
    widths: List<Dp>,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimens.space8),
    ) {
        widths.forEach { width ->
            SkeletonPill(width = width, height = 32.dp, corner = 8.dp)
        }
    }
}

@Composable
fun PosterGridSkeleton(
    modifier: Modifier = Modifier,
    cells: Int = 6,
    withEditButton: Boolean = false,
    withAdvance: Boolean = false,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 140.dp),
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = Dimens.screenPadding,
            end = Dimens.screenPadding,
            top = Dimens.space8,
            bottom = Dimens.listBottom,
        ),
        horizontalArrangement = Arrangement.spacedBy(Dimens.gutter),
        verticalArrangement = Arrangement.spacedBy(Dimens.space20),
        userScrollEnabled = false,
    ) {
        items(cells) {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.space8)) {
                SkeletonBlock(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(Dimens.coverAspect),
                    corner = 16.dp,
                )
                Column(
                    modifier = Modifier.padding(horizontal = Dimens.space4),
                    verticalArrangement = Arrangement.spacedBy(Dimens.space4),
                ) {
                    SkeletonLine(height = 16.dp)
                    SkeletonLine(height = 16.dp, widthFraction = 0.6f)
                }

                if (withEditButton) {
                    SkeletonBlock(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp),
                        corner = 14.dp,
                    )
                }
            }
        }
    }
}

@Composable
fun DetailHeroSkeleton(
    modifier: Modifier = Modifier,
    withFavorite: Boolean = false,
    withSubtitle: Boolean = false,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.screenPadding),
        horizontalArrangement = Arrangement.spacedBy(Dimens.space16),
    ) {
        SkeletonBlock(
            modifier = Modifier
                .width(128.dp)
                .height(192.dp),
            corner = Dimens.coverRadius,
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Dimens.space8),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.space8),
            ) {
                SkeletonLine(height = 22.dp, modifier = Modifier.weight(1f))
                if (withFavorite) {
                    SkeletonCircle(size = 28.dp)
                }
            }

            if (withSubtitle) {
                SkeletonLine(height = 19.dp, widthFraction = 0.7f)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space4)) {
                SkeletonPill(width = 72.dp)
                SkeletonPill(width = 56.dp)
            }

            Column(verticalArrangement = Arrangement.spacedBy(Dimens.space4)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.space8),
                ) {
                    SkeletonLine(
                        height = 16.dp,
                        widthFraction = 0.55f,
                        modifier = Modifier.weight(1f),
                    )
                    SkeletonPill(width = 32.dp, height = 14.dp, corner = 4.dp)
                }
                SkeletonBlock(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(Dimens.trackHeight),
                    corner = Dimens.trackHeight,
                )
            }
        }
    }
}

@Composable
fun SkeletonMetricTileRow(
    modifier: Modifier = Modifier,
    vertical: Dp = Dimens.space8,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.screenPadding, vertical = vertical),
        horizontalArrangement = Arrangement.spacedBy(Dimens.gutter),
    ) {
        repeat(3) {
            SkeletonBlock(
                modifier = Modifier
                    .weight(1f)
                    .height(108.dp),
                corner = 14.dp,
            )
        }
    }
}

@Composable
fun SkeletonField(
    modifier: Modifier = Modifier,
    height: Dp = 56.dp,
) {
    SkeletonBlock(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        corner = 6.dp,
    )
}

@Composable
fun SkeletonFieldPair(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimens.space8),
    ) {
        SkeletonField(modifier = Modifier.weight(1f))
        SkeletonField(modifier = Modifier.weight(1f))
    }
}

@Composable
fun SkeletonChipGroup(
    rows: List<List<Dp>>,
    modifier: Modifier = Modifier,
    labelFraction: Float = 0.3f,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.space8),
    ) {
        SkeletonLine(height = 14.dp, widthFraction = labelFraction)
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.space4)) {
            rows.forEach { row -> SkeletonChipRow(widths = row) }
        }
    }
}

@Composable
fun SkeletonToggle(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimens.space8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SkeletonLine(height = 22.dp, widthFraction = 0.5f, modifier = Modifier.weight(1f))
        SkeletonBlock(
            modifier = Modifier
                .width(52.dp)
                .height(32.dp),
            corner = 16.dp,
        )
    }
}

@Composable
fun SkeletonSaveButton(modifier: Modifier = Modifier) {
    SkeletonBlock(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = Dimens.space24)
            .height(40.dp),
        corner = 10.dp,
    )
}

@Composable
fun SkeletonText(
    style: TextStyle,
    modifier: Modifier = Modifier,
    widthFraction: Float = 1f,
    width: Dp? = null,
    lines: Int = 1,
) {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val merged = LocalTextStyle.current.merge(style).copy(lineHeight = androidx.compose.ui.unit.TextUnit.Unspecified)
    val total = remember(merged, lines, density) {
        measurer.measure(List(lines) { "Ag" }.joinToString("\n"), merged).size.height
    }
    val lineHeight = with(density) { (total / lines).toDp() }
    val barHeight = with(density) { style.fontSize.toDp() } * 0.78f
    Column(modifier = modifier.testTag("sk")) {
        repeat(lines) { index ->
            val last = lines > 1 && index == lines - 1
            Box(
                modifier = Modifier
                    .then(if (width != null) Modifier.width(width) else Modifier.fillMaxWidth(if (last) widthFraction * 0.6f else widthFraction))
                    .height(lineHeight),
                contentAlignment = Alignment.CenterStart,
            ) {
                SkeletonBlock(modifier = Modifier.fillMaxWidth().height(barHeight), corner = 4.dp)
            }
        }
    }
}

@Composable
fun SkeletonButton(modifier: Modifier = Modifier, width: Dp? = null) {
    SkeletonBlock(
        modifier = modifier
            .padding(vertical = 3.dp)
            .then(if (width != null) Modifier.width(width) else Modifier)
            .height(42.dp),
        corner = 10.dp,
    )
}

fun Modifier.shimmer(corner: Dp = 4.dp, text: Boolean = false): Modifier = composed {
    val palette = LocalMaratonaPalette.current
    val transition = rememberInfiniteTransition(label = "shimmer")
    val shift = transition.animateFloat(
        initialValue = -600f,
        targetValue = 600f,
        animationSpec = infiniteRepeatable(animation = tween(durationMillis = 1400), repeatMode = RepeatMode.Restart),
        label = "shift",
    )
    val colors = listOf(palette.elevatedHigh, palette.elevatedTop, palette.elevatedHigh)
    this
        .clearAndSetSemantics { testTag = "sk" }
        .drawWithContent {
            val inset = if (text) size.height * 0.16f else 0f
            val radius = corner.toPx()
            drawRoundRect(
                brush = Brush.linearGradient(colors, start = Offset(shift.value, 0f), end = Offset(shift.value + 300f, 0f)),
                topLeft = Offset(0f, inset),
                size = androidx.compose.ui.geometry.Size(size.width, size.height - inset * 2),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius),
            )
        }
}

@Composable
fun SkeletonLabel(text: String, style: TextStyle, modifier: Modifier = Modifier) {
    androidx.compose.material3.Text(text, style = style, maxLines = 1, modifier = modifier.shimmer(text = true))
}
