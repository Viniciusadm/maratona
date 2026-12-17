package com.archieapps.maratona.ui.feature.search

import com.archieapps.maratona.ui.component.BookRowSkeleton
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.archieapps.maratona.core.model.CatalogItem
import com.archieapps.maratona.ui.component.BookRow
import com.archieapps.maratona.ui.component.LoadingBox
import com.archieapps.maratona.ui.component.MaratonaSheet
import com.archieapps.maratona.ui.component.formFieldColors
import com.archieapps.maratona.ui.component.friendly
import com.archieapps.maratona.ui.container
import com.archieapps.maratona.ui.design.LocalMaratonaPalette
import kotlinx.coroutines.delay

@Composable
fun CatalogPickerSheet(
    title: String,
    onPick: (CatalogItem) -> Unit,
    onDismiss: () -> Unit,
    subtitle: String? = null,
) {
    val app = container()
    val palette = LocalMaratonaPalette.current
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf(emptyList<CatalogItem>()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(query) {
        val text = query.trim()
        if (text.length < 3) {
            results = emptyList()
            return@LaunchedEffect
        }
        delay(400)
        loading = true
        runCatching { app.reading.catalog(text) }
            .onSuccess { results = it.results; error = null }
            .onFailure { error = it.friendly() }
        loading = false
    }

    MaratonaSheet(title = title, subtitle = subtitle, onDismiss = onDismiss) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Título, autor ou ISBN") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            colors = formFieldColors(palette.accent),
            modifier = Modifier.fillMaxWidth(),
        )
        when {
            loading -> repeat(4) { BookRowSkeleton(track = false) }
            error != null -> Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
            else -> results.take(25).forEach { item ->
                BookRow(
                    title = item.titulo,
                    subtitle = item.autor,
                    detail = catalogDetail(item),
                    coverUrl = item.cover,
                    onClick = { onPick(item) },
                    modifier = Modifier.padding(),
                )
            }
        }
    }
}
