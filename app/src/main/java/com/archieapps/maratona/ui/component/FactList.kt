package com.archieapps.maratona.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import com.archieapps.maratona.ui.design.Dimens
import com.archieapps.maratona.ui.design.LocalMaratonaPalette

@Composable
fun AdaptiveFactRow(
    label: @Composable () -> Unit,
    value: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    gap: Dp = Dimens.space16,
    stackedGap: Dp = Dimens.space4,
) {
    Layout(
        contents = listOf(label, value),
        modifier = modifier,
    ) { (labelMeasurables, valueMeasurables), constraints ->
        val maxWidth = constraints.maxWidth
        val gapPx = gap.roundToPx()
        val loose = Constraints(maxWidth = maxWidth)
        val labelPlaceable = labelMeasurables.first().measure(loose)
        val valueMeasurable = valueMeasurables.first()
        val valueSingleLine = valueMeasurable.maxIntrinsicWidth(Constraints.Infinity)
        val fitsInline = labelPlaceable.width + gapPx + valueSingleLine <= maxWidth

        if (fitsInline) {
            val valuePlaceable = valueMeasurable.measure(loose)
            val height = maxOf(labelPlaceable.height, valuePlaceable.height)

            layout(maxWidth, height) {
                labelPlaceable.placeRelative(0, (height - labelPlaceable.height) / 2)
                valuePlaceable.placeRelative(
                    maxWidth - valuePlaceable.width,
                    (height - valuePlaceable.height) / 2,
                )
            }
        } else {
            val valuePlaceable = valueMeasurable.measure(loose)
            val spacing = stackedGap.roundToPx()

            layout(maxWidth, labelPlaceable.height + spacing + valuePlaceable.height) {
                labelPlaceable.placeRelative(0, 0)
                valuePlaceable.placeRelative(0, labelPlaceable.height + spacing)
            }
        }
    }
}

@Composable
fun FactList(
    facts: List<Pair<String, String>>,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
) {
    if (facts.isEmpty()) {
        return
    }

    val palette = LocalMaratonaPalette.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(Dimens.hairline, palette.hairline, MaterialTheme.shapes.large),
    ) {
        facts.forEachIndexed { index, fact ->
            if (index > 0) {
                HorizontalDivider(color = palette.hairline)
            }

            AdaptiveFactRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.space16, vertical = Dimens.space12),
                label = {
                    Text(
                        text = fact.first,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                value = {
                    Text(
                        text = fact.second,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = if (loading) 1 else Int.MAX_VALUE,
                        modifier = if (loading) Modifier.shimmer(text = true) else Modifier,
                    )
                },
            )
        }
    }
}
