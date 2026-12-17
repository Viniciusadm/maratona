package com.archieapps.maratona.ui.feature.shelves

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.archieapps.maratona.core.data.CollectionInput
import com.archieapps.maratona.core.data.ShelfInput
import com.archieapps.maratona.core.model.Collection
import com.archieapps.maratona.core.model.Shelf
import com.archieapps.maratona.core.model.ShelfColors
import com.archieapps.maratona.core.model.Visibility
import com.archieapps.maratona.ui.component.FormToggle
import com.archieapps.maratona.ui.component.MaratonaSheet
import com.archieapps.maratona.ui.component.Segment
import com.archieapps.maratona.ui.component.SegmentedPicker
import com.archieapps.maratona.ui.component.SendingButton
import com.archieapps.maratona.ui.component.formFieldColors
import com.archieapps.maratona.ui.design.Dimens
import com.archieapps.maratona.ui.design.LocalMaratonaPalette

fun cssColor(raw: String?, fallback: Color = Color(0xFF543988)): Color {
    val text = raw?.trim().orEmpty()
    if (text.startsWith("#")) {
        val hex = text.drop(1)
        val full = when (hex.length) {
            3 -> hex.map { "$it$it" }.joinToString("")
            6, 8 -> hex
            else -> return fallback
        }
        val value = full.toLongOrNull(16) ?: return fallback
        return if (full.length == 6) Color(0xFF000000 or value) else Color(((value and 0xFF) shl 24) or (value ushr 8))
    }
    if (text.startsWith("rgb")) {
        val parts = text.substringAfter('(').substringBefore(')').split(',').map { it.trim() }
        val r = parts.getOrNull(0)?.toIntOrNull() ?: return fallback
        val g = parts.getOrNull(1)?.toIntOrNull() ?: return fallback
        val b = parts.getOrNull(2)?.toIntOrNull() ?: return fallback
        val a = parts.getOrNull(3)?.toFloatOrNull() ?: 1f
        return Color(r, g, b, (a * 255).toInt().coerceIn(0, 255))
    }
    return fallback
}

@Composable
fun VisibilityPicker(selected: Int, onSelect: (Int) -> Unit) {
    Text("Quem vê", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    SegmentedPicker(segments = Visibility.entries.map { Segment(it.label) }, selected = selected, onSelect = onSelect)
}

@Composable
fun ShelfEditSheet(
    shelf: Shelf?,
    sending: Boolean,
    onSubmit: (ShelfInput) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalMaratonaPalette.current
    var name by remember { mutableStateOf(shelf?.nome.orEmpty()) }
    var description by remember { mutableStateOf(shelf?.descricao.orEmpty()) }
    var color by remember { mutableStateOf(shelf?.corBorda ?: ShelfColors.first()) }
    var visibility by remember { mutableIntStateOf(Visibility.entries.indexOf(Visibility.of(shelf?.visibilidade))) }

    MaratonaSheet(title = if (shelf == null) "Nova estante" else "Editar estante", onDismiss = onDismiss) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(150) },
            label = { Text("Nome") },
            singleLine = true,
            colors = formFieldColors(palette.accent),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = description,
            onValueChange = { description = it.take(150) },
            label = { Text("Descrição (opcional)") },
            colors = formFieldColors(palette.accent),
            modifier = Modifier.fillMaxWidth(),
        )
        Text("Cor", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ShelfColors.forEach { option ->
                val active = option.equals(color, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(cssColor(option))
                        .border(if (active) 3.dp else 0.dp, if (active) Color.White else Color.Transparent, CircleShape)
                        .clickable { color = option },
                )
            }
        }
        VisibilityPicker(selected = visibility, onSelect = { visibility = it })
        SendingButton(
            label = "Salvar",
            sending = sending,
            enabled = name.isNotBlank(),
            onClick = {
                onSubmit(ShelfInput(shelf?.id, name, description, Visibility.entries[visibility].wire, color))
            },
        )
    }
}

@Composable
fun CollectionEditSheet(
    collection: Collection?,
    sending: Boolean,
    onSubmit: (CollectionInput) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalMaratonaPalette.current
    var name by remember { mutableStateOf(collection?.nome.orEmpty()) }
    var description by remember { mutableStateOf(collection?.descricao.orEmpty()) }
    var visibility by remember { mutableIntStateOf(Visibility.entries.indexOf(Visibility.of(collection?.visibilidade))) }
    var hideTab by remember { mutableStateOf(false) }
    var hideFilters by remember { mutableStateOf(false) }

    MaratonaSheet(title = if (collection == null) "Nova coleção" else "Editar coleção", onDismiss = onDismiss) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(150) },
            label = { Text("Nome") },
            singleLine = true,
            colors = formFieldColors(palette.accent),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = description,
            onValueChange = { description = it.take(150) },
            label = { Text("Descrição (opcional)") },
            colors = formFieldColors(palette.accent),
            modifier = Modifier.fillMaxWidth(),
        )
        VisibilityPicker(selected = visibility, onSelect = { visibility = it })
        FormToggle(
            label = "Esconder estantes na aba do perfil",
            checked = hideTab,
            accent = palette.accent,
            onToggle = { hideTab = !hideTab },
        )
        FormToggle(
            label = "Esconder estantes nos filtros",
            checked = hideFilters,
            accent = palette.accent,
            onToggle = { hideFilters = !hideFilters },
        )
        SendingButton(
            label = "Salvar",
            sending = sending,
            enabled = name.isNotBlank(),
            onClick = {
                onSubmit(CollectionInput(collection?.id, name, description, Visibility.entries[visibility].wire, hideTab, hideFilters))
            },
        )
    }
}
