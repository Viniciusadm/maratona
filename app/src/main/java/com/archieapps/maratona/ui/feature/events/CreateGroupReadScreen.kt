package com.archieapps.maratona.ui.feature.events

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.archieapps.maratona.core.data.EventRepository
import com.archieapps.maratona.core.data.GroupReadInput
import com.archieapps.maratona.core.model.CatalogItem
import com.archieapps.maratona.ui.component.BackAction
import com.archieapps.maratona.ui.component.BookRow
import com.archieapps.maratona.ui.component.DateField
import com.archieapps.maratona.ui.component.MaratonaOutlinedButton
import com.archieapps.maratona.ui.component.MaratonaTopBar
import com.archieapps.maratona.ui.component.NoticeEffect
import com.archieapps.maratona.ui.component.SendingButton
import com.archieapps.maratona.ui.component.formFieldColors
import com.archieapps.maratona.ui.component.friendly
import com.archieapps.maratona.ui.design.Dimens
import com.archieapps.maratona.ui.design.LocalMaratonaPalette
import com.archieapps.maratona.ui.feature.search.CatalogPickerSheet
import com.archieapps.maratona.ui.feature.search.catalogDetail
import com.archieapps.maratona.ui.maratonaViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.Normalizer
import java.time.LocalDate

private val SlugPattern = Regex("^[a-z0-9-]{5,50}$")

fun slugOf(title: String): String =
    Normalizer.normalize(title.lowercase(), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}"), "")
        .replace(Regex("[^a-z0-9]+"), "-")
        .trim('-')
        .take(50)

class CreateGroupReadViewModel(private val events: EventRepository) : ViewModel() {
    var slugAvailable by mutableStateOf<Boolean?>(null)
        private set
    var sending by mutableStateOf(false)
        private set
    var notice by mutableStateOf<String?>(null)
    var created by mutableStateOf<String?>(null)
        private set

    fun check(slug: String) {
        slugAvailable = null
        if (!SlugPattern.matches(slug)) return
        viewModelScope.launch {
            delay(400)
            slugAvailable = runCatching { events.slugAvailable(slug) }.getOrNull()
        }
    }

    fun create(input: GroupReadInput) {
        if (sending) return
        sending = true
        viewModelScope.launch {
            runCatching { events.saveGroupRead(input) }
                .onSuccess { created = input.slug }
                .onFailure { notice = it.friendly() }
            sending = false
        }
    }
}

@Composable
fun CreateGroupReadScreen(onBack: () -> Unit, onCreated: (String) -> Unit, modifier: Modifier = Modifier) {
    val viewModel = maratonaViewModel { CreateGroupReadViewModel(it.events) }
    val palette = LocalMaratonaPalette.current
    var title by remember { mutableStateOf("") }
    var slug by remember { mutableStateOf("") }
    var slugTouched by remember { mutableStateOf(false) }
    var description by remember { mutableStateOf("") }
    var book by remember { mutableStateOf<CatalogItem?>(null) }
    var start by remember { mutableStateOf(LocalDate.now().toString()) }
    var end by remember { mutableStateOf(LocalDate.now().plusMonths(1).toString()) }
    var password by remember { mutableStateOf("") }
    var discussion by remember { mutableStateOf("") }
    var picking by remember { mutableStateOf(false) }

    NoticeEffect(viewModel.notice) { viewModel.notice = null }
    LaunchedEffect(viewModel.created) { viewModel.created?.let(onCreated) }
    LaunchedEffect(slug) { viewModel.check(slug) }

    val valid = title.isNotBlank() && SlugPattern.matches(slug) && viewModel.slugAvailable != false && book != null &&
        description.isNotBlank() && start <= end

    Column(modifier.fillMaxSize().imePadding()) {
        MaratonaTopBar(title = "Nova leitura coletiva", leading = { BackAction(onBack) })
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Dimens.screenPadding),
            verticalArrangement = Arrangement.spacedBy(Dimens.space12),
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it.take(100)
                    if (!slugTouched) slug = slugOf(title)
                },
                label = { Text("Título") },
                singleLine = true,
                colors = formFieldColors(palette.social),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = slug,
                onValueChange = { slugTouched = true; slug = slugOf(it) },
                label = { Text("Endereço (maratona.app/lc/…)") },
                singleLine = true,
                isError = slug.isNotEmpty() && (!SlugPattern.matches(slug) || viewModel.slugAvailable == false),
                supportingText = {
                    Text(
                        when {
                            slug.isEmpty() -> "De 5 a 50 letras, números ou -"
                            !SlugPattern.matches(slug) -> "De 5 a 50 letras, números ou -"
                            viewModel.slugAvailable == false -> "Já está em uso"
                            viewModel.slugAvailable == true -> "Disponível"
                            else -> " "
                        },
                    )
                },
                colors = formFieldColors(palette.social),
                modifier = Modifier.fillMaxWidth(),
            )
            Text("Livro", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            val chosen = book
            if (chosen != null) {
                BookRow(
                    title = chosen.titulo,
                    subtitle = chosen.autor,
                    detail = catalogDetail(chosen),
                    coverUrl = chosen.cover,
                    onClick = { picking = true },
                    modifier = Modifier.padding(),
                )
            } else {
                MaratonaOutlinedButton(onClick = { picking = true }, modifier = Modifier.fillMaxWidth()) { Text("Escolher livro") }
            }
            OutlinedTextField(
                value = description,
                onValueChange = { description = it.take(1000) },
                label = { Text("Descrição") },
                minLines = 3,
                colors = formFieldColors(palette.social),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space8)) {
                DateField(label = "Início", value = start, onValue = { if (it.isNotBlank()) start = it }, clearable = false, modifier = Modifier.weight(1f))
                DateField(label = "Fim", value = end, onValue = { if (it.isNotBlank()) end = it }, clearable = false, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(
                value = discussion,
                onValueChange = { discussion = it },
                label = { Text("Link do grupo (opcional)") },
                singleLine = true,
                colors = formFieldColors(palette.social),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it.take(50) },
                label = { Text("Senha para participar (opcional)") },
                singleLine = true,
                colors = formFieldColors(palette.social),
                modifier = Modifier.fillMaxWidth(),
            )
            SendingButton(
                label = "Criar leitura coletiva",
                sending = viewModel.sending,
                enabled = valid,
                onClick = {
                    val edition = book ?: return@SendingButton
                    viewModel.create(
                        GroupReadInput(
                            id = null,
                            slug = slug,
                            title = title,
                            description = description,
                            editionId = edition.edicaoId,
                            start = "${start}T00:00:00.000Z",
                            end = "${end}T00:00:00.000Z",
                            discussion = discussion,
                            password = password,
                        ),
                    )
                },
            )
            Spacer(Modifier.height(Dimens.space24))
        }
    }

    if (picking) {
        CatalogPickerSheet(title = "Livro da coletiva", onPick = { book = it; picking = false }, onDismiss = { picking = false })
    }
}
