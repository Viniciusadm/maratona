package com.archieapps.maratona.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.archieapps.maratona.ui.design.Dimens
import com.archieapps.maratona.ui.design.LocalMaratonaPalette

data class InfoFact(
    val label: String,
    val value: String,
    val icon: ImageVector? = null,
    val badge: String? = null,
    val stacked: Boolean = false,
)

@Composable
fun InfoGrid(
    facts: List<InfoFact>,
    modifier: Modifier = Modifier,
) {
    if (facts.isEmpty()) {
        return
    }

    val palette = LocalMaratonaPalette.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainer),
    ) {
        facts.forEachIndexed { index, fact ->
            if (index > 0) {
                HorizontalDivider(color = palette.hairline)
            }

            if (fact.stacked) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Dimens.space16, vertical = Dimens.space12),
                    verticalArrangement = Arrangement.spacedBy(Dimens.space4),
                ) {
                    FactLabel(fact = fact)
                    Text(
                        text = fact.value,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            } else {
                AdaptiveFactRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Dimens.space16, vertical = Dimens.space12),
                    label = { FactLabel(fact = fact) },
                    value = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(Dimens.space8),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = fact.value,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            fact.badge?.let {
                                SoftBadge(text = it, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun FactLabel(fact: InfoFact) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Dimens.space8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        fact.icon?.let { icon ->
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
        Text(
            text = fact.label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
