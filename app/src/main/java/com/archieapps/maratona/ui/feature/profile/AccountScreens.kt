package com.archieapps.maratona.ui.feature.profile

import com.archieapps.maratona.ui.component.SkeletonButton
import com.archieapps.maratona.ui.component.SkeletonLabel
import com.archieapps.maratona.ui.component.shimmer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.archieapps.maratona.core.data.AuthRepository
import com.archieapps.maratona.core.data.Integration
import com.archieapps.maratona.core.data.PrivacySummary
import com.archieapps.maratona.core.data.ProfileInput
import com.archieapps.maratona.core.data.ProfileRepository
import com.archieapps.maratona.core.model.PetAlbum
import com.archieapps.maratona.core.model.PetState
import com.archieapps.maratona.core.model.Profile
import com.archieapps.maratona.ui.LoadViewModel
import com.archieapps.maratona.ui.LoadedContent
import com.archieapps.maratona.ui.component.BackAction
import com.archieapps.maratona.ui.component.ConfirmDialog
import com.archieapps.maratona.ui.component.FactList
import com.archieapps.maratona.ui.component.FormSection
import com.archieapps.maratona.ui.component.ListSkeleton
import com.archieapps.maratona.ui.component.MaratonaCard
import com.archieapps.maratona.ui.component.MaratonaOutlinedButton
import com.archieapps.maratona.ui.component.MaratonaTopBar
import com.archieapps.maratona.ui.component.ProgressTrack
import com.archieapps.maratona.ui.component.SectionHeader
import com.archieapps.maratona.ui.component.SendingButton
import com.archieapps.maratona.ui.component.formFieldColors
import com.archieapps.maratona.ui.design.Dimens
import com.archieapps.maratona.ui.design.LocalMaratonaPalette
import com.archieapps.maratona.ui.maratonaViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

class EditProfileViewModel(private val profiles: ProfileRepository, private val auth: AuthRepository) : LoadViewModel<Profile>() {
    var handleAvailable by mutableStateOf<Boolean?>(null)
        private set
    var saved by mutableStateOf(false)
        private set

    init {
        load()
    }

    override suspend fun fetch(): Profile = profiles.complete(auth.profileId())

    fun checkHandle(handle: String) {
        val text = handle.trim().removePrefix("@")
        val current = state.value.data?.handle
        if (text.length < 4 || text == current) {
            handleAvailable = null
            return
        }
        act { handleAvailable = profiles.handleAvailable(text) }
    }

    fun save(input: ProfileInput) = act("Perfil salvo", onDone = { saved = true }) { profiles.save(input) }
}

private val HandlePattern = Regex("^[A-Za-z0-9_-]{4,40}$")

@Composable
fun EditProfileScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val viewModel = maratonaViewModel { EditProfileViewModel(it.profiles, it.auth) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val palette = LocalMaratonaPalette.current

    LaunchedEffect(viewModel.saved) { if (viewModel.saved) onBack() }

    Column(modifier.fillMaxSize().imePadding()) {
        MaratonaTopBar(title = "Editar perfil", leading = { BackAction(onBack) })
        LoadedContent(state, viewModel::refresh, viewModel::consumeNotice, placeholder = { EditProfileSkeleton() }) { profile ->
            var name by remember { mutableStateOf(profile.nomePublico.orEmpty()) }
            var handle by remember { mutableStateOf(profile.handle.orEmpty()) }
            var pronouns by remember { mutableStateOf(profile.pronome.orEmpty()) }
            var about by remember { mutableStateOf(profile.sobre.orEmpty()) }
            var links by remember { mutableStateOf(profile.links.joinToString("\n")) }
            val handleValid = HandlePattern.matches(handle.removePrefix("@"))

            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Dimens.screenPadding),
                verticalArrangement = Arrangement.spacedBy(Dimens.space12),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(30) },
                    label = { Text("Nome") },
                    singleLine = true,
                    colors = formFieldColors(palette.accent),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = handle,
                    onValueChange = { handle = it.trim().take(40); viewModel.checkHandle(handle) },
                    label = { Text("@ usuário") },
                    singleLine = true,
                    isError = handle.isNotBlank() && (!handleValid || viewModel.handleAvailable == false),
                    supportingText = {
                        Text(
                            when {
                                handle.isBlank() -> "Opcional. Permite que te encontrem."
                                !handleValid -> "De 4 a 40 letras, números, _ ou -"
                                viewModel.handleAvailable == false -> "Já está em uso"
                                viewModel.handleAvailable == true -> "Disponível"
                                else -> " "
                            },
                        )
                    },
                    colors = formFieldColors(palette.accent),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = pronouns,
                    onValueChange = { pronouns = it.take(30) },
                    label = { Text("Pronomes (ex.: ele/dele)") },
                    singleLine = true,
                    colors = formFieldColors(palette.accent),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = about,
                    onValueChange = { about = it.take(150) },
                    label = { Text("Sobre") },
                    supportingText = { Text("${about.length}/150") },
                    minLines = 2,
                    colors = formFieldColors(palette.accent),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = links,
                    onValueChange = { links = it },
                    label = { Text("Links (um por linha, até 8)") },
                    minLines = 2,
                    colors = formFieldColors(palette.accent),
                    modifier = Modifier.fillMaxWidth(),
                )
                SendingButton(
                    label = "Salvar",
                    sending = state.busy,
                    enabled = name.trim().length >= 2 && (handle.isBlank() || handleValid),
                    onClick = {
                        viewModel.save(
                            ProfileInput(
                                displayName = name,
                                handle = handle,
                                pronouns = pronouns.split('/', ',').map { it.trim() }.filter { it.isNotBlank() },
                                about = about,
                                links = links.lines().map { it.trim() }.filter { it.isNotBlank() }.take(8),
                                color = profile.corDestaque.orEmpty(),
                            ),
                        )
                    },
                )
                Spacer(Modifier.height(Dimens.space24))
            }
        }
    }
}

class PetsViewModel(private val profiles: ProfileRepository) : LoadViewModel<PetAlbum>() {
    init {
        load()
    }

    override suspend fun fetch(): PetAlbum = profiles.pets()

    fun select(pet: PetState) {
        val slug = pet.bichinho?.identificador ?: return
        act("${pet.bichinho.nome} agora te acompanha") { profiles.selectPet(slug) }
    }
}

@Composable
fun PetsScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val viewModel = maratonaViewModel { PetsViewModel(it.profiles) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val palette = LocalMaratonaPalette.current
    Column(modifier.fillMaxSize()) {
        MaratonaTopBar(title = "Bichinhos", subtitle = "Ganham experiência com suas leituras", leading = { BackAction(onBack) })
        LoadedContent(state, viewModel::refresh, viewModel::consumeNotice, placeholder = { PetsSkeleton() }) { album ->
            LazyVerticalGrid(
                columns = GridCells.Adaptive(150.dp),
                contentPadding = PaddingValues(Dimens.screenPadding),
                horizontalArrangement = Arrangement.spacedBy(Dimens.gutter),
                verticalArrangement = Arrangement.spacedBy(Dimens.gutter),
                modifier = Modifier.fillMaxSize(),
            ) {
                album.groups.forEach { (title, pets) ->
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(top = Dimens.space8))
                    }
                    items(pets, key = { it.id }) { pet ->
                        val shape = RoundedCornerShape(16.dp)
                        Column(
                            modifier = Modifier
                                .clip(shape)
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                .border(if (pet.selecionado) 2.dp else 1.dp, if (pet.selecionado) palette.accent else palette.hairline, shape)
                                .clickable(enabled = !pet.selecionado) { viewModel.select(pet) }
                                .padding(Dimens.space12),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(pet.bichinho?.nome ?: "Bichinho", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text("Nível ${pet.nivel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            ProgressTrack(fraction = pet.porcentagem / 100f, accent = palette.accent, modifier = Modifier.fillMaxWidth())
                            Text(
                                if (pet.selecionado) "Acompanhando você" else "${pet.atual}/${pet.meta} XP",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (pet.selecionado) palette.accent else palette.inkFaint,
                            )
                        }
                    }
                }
            }
        }
    }
}

data class SettingsData(val email: String?, val name: String?, val providers: List<String>, val privacy: PrivacySummary?, val integrations: List<Integration>)

class SettingsViewModel(
    private val profiles: ProfileRepository,
    private val reading: com.archieapps.maratona.core.data.ReadingRepository,
) : LoadViewModel<SettingsData>() {
    init {
        load()
    }

    override suspend fun fetch(): SettingsData = coroutineScope {
        val me = async { reading.me() }
        val privacy = async { runCatching { profiles.privacy() }.getOrNull() }
        val integrations = async { runCatching { profiles.integrations() }.getOrDefault(emptyList()) }
        val account = me.await()
        SettingsData(account?.email, account?.perfil?.nomePublico ?: account?.nomePublico, account?.connectedProviders.orEmpty(), privacy.await(), integrations.await())
    }

    fun removeIntegration(integration: Integration) = act("Integração removida") { profiles.removeIntegration(integration.escopo) }
}

@Composable
fun SettingsScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val viewModel = maratonaViewModel { SettingsViewModel(it.profiles, it.reading) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val app = com.archieapps.maratona.ui.container()
    val scope = rememberCoroutineScope()
    var signingOut by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf<Integration?>(null) }

    Column(modifier.fillMaxSize()) {
        MaratonaTopBar(title = "Ajustes", leading = { BackAction(onBack) })
        LoadedContent(state, viewModel::refresh, viewModel::consumeNotice, placeholder = { SettingsSkeleton() }) { data ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                SectionHeader("Conta")
                FactList(
                    facts = listOfNotNull(
                        data.name?.let { "Nome" to it },
                        data.email?.let { "E-mail" to it },
                        data.providers.takeIf { it.isNotEmpty() }?.let { "Login com" to it.joinToString(", ") { p -> p.replaceFirstChar(Char::uppercase) } },
                    ),
                    modifier = Modifier.padding(horizontal = Dimens.screenPadding),
                )
                data.privacy?.let { privacy ->
                    SectionHeader("Privacidade")
                    FactList(
                        facts = listOf(
                            "Estantes" to privacy.totalEstantes.toString(),
                            "Coleções" to privacy.totalColecoes.toString(),
                            "Registros de leitura" to privacy.totalHistoricos.toString(),
                        ),
                        modifier = Modifier.padding(horizontal = Dimens.screenPadding),
                    )
                }
                SectionHeader("Integrações")
                if (data.integrations.isEmpty()) {
                    Text(
                        "Nenhuma integração conectada.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = Dimens.screenPadding),
                    )
                }
                data.integrations.forEach { integration ->
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding, vertical = Dimens.space4),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(integration.nome ?: integration.escopo, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        MaratonaOutlinedButton(onClick = { removing = integration }) { Text("Desconectar") }
                    }
                }
                SectionHeader("Sobre")
                Text(
                    "Cliente próprio do maratona.app. Os dados são os mesmos do site: tudo que você muda aqui aparece lá.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Dimens.screenPadding),
                )
                Box(Modifier.padding(Dimens.screenPadding)) {
                    MaratonaOutlinedButton(onClick = { signingOut = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Sair", color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }

    if (signingOut) {
        ConfirmDialog(
            title = "Sair do Maratona?",
            message = "A sessão deste aparelho é apagada. Seus dados continuam no site.",
            confirmLabel = "Sair",
            destructive = true,
            onConfirm = {
                signingOut = false
                scope.launch {
                    android.webkit.CookieManager.getInstance().removeAllCookies(null)
                    app.auth.signOut()
                }
            },
            onDismiss = { signingOut = false },
        )
    }
    removing?.let { integration ->
        ConfirmDialog(
            title = "Desconectar integração?",
            message = integration.nome ?: integration.escopo,
            confirmLabel = "Desconectar",
            destructive = true,
            onConfirm = { removing = null; viewModel.removeIntegration(integration) },
            onDismiss = { removing = null },
        )
    }
}

@Composable
internal fun EditProfileSkeleton() {
    val palette = LocalMaratonaPalette.current
    val field = Modifier.fillMaxWidth()
    val colors = formFieldColors(palette.accent)
    Column(
        Modifier.fillMaxSize().padding(horizontal = Dimens.screenPadding),
        verticalArrangement = Arrangement.spacedBy(Dimens.space12),
    ) {
        OutlinedTextField(
            value = "",
            onValueChange = {},
            readOnly = true,
            label = { Text("Nome") },
            placeholder = { Text("Nome do leitor", modifier = Modifier.shimmer(text = true)) },
            singleLine = true,
            colors = colors,
            modifier = field,
        )
        OutlinedTextField(value = "", onValueChange = {}, readOnly = true, label = { Text("@ usuário") }, singleLine = true, supportingText = { Text("Opcional. Permite que te encontrem.") }, colors = colors, modifier = field)
        OutlinedTextField(value = "", onValueChange = {}, readOnly = true, label = { Text("Pronomes (ex.: ele/dele)") }, singleLine = true, colors = colors, modifier = field)
        OutlinedTextField(value = "", onValueChange = {}, readOnly = true, label = { Text("Sobre") }, supportingText = { Text("0/150") }, minLines = 2, colors = colors, modifier = field)
        OutlinedTextField(value = "", onValueChange = {}, readOnly = true, label = { Text("Links (um por linha, até 8)") }, minLines = 2, colors = colors, modifier = field)
        SkeletonButton(Modifier.fillMaxWidth())
    }
}

@Composable
internal fun PetsSkeleton() {
    val type = MaterialTheme.typography
    val palette = LocalMaratonaPalette.current
    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        contentPadding = PaddingValues(Dimens.screenPadding),
        horizontalArrangement = Arrangement.spacedBy(Dimens.gutter),
        verticalArrangement = Arrangement.spacedBy(Dimens.gutter),
        userScrollEnabled = false,
        modifier = Modifier.fillMaxSize(),
    ) {
        listOf(3, 4).forEach { count ->
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box { SkeletonLabel("Ovinhos", type.titleMedium, Modifier.padding(top = Dimens.space8)) }
            }
            items(count) {
                val shape = RoundedCornerShape(16.dp)
                Column(
                    modifier = Modifier
                        .clip(shape)
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .border(1.dp, palette.hairline, shape)
                        .padding(Dimens.space12),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SkeletonLabel("Bichinho", type.titleSmall)
                    SkeletonLabel("Nível 1", type.bodySmall)
                    Box(Modifier.fillMaxWidth().height(Dimens.trackHeight).shimmer(2.dp))
                    SkeletonLabel("0/52 XP", type.labelSmall)
                }
            }
        }
    }
}

@Composable
internal fun SettingsSkeleton() {
    val type = MaterialTheme.typography
    Column(Modifier.fillMaxSize()) {
        SectionHeader("Conta")
        FactList(
            facts = listOf("Nome" to "Nome do leitor", "E-mail" to "email@exemplo.com", "Login com" to "Google"),
            modifier = Modifier.padding(horizontal = Dimens.screenPadding),
            loading = true,
        )
        SectionHeader("Privacidade")
        FactList(
            facts = listOf("Estantes" to "1", "Coleções" to "0", "Registros de leitura" to "2"),
            modifier = Modifier.padding(horizontal = Dimens.screenPadding),
            loading = true,
        )
        SectionHeader("Integrações")
        SkeletonLabel("Nenhuma integração conectada.", type.bodyMedium, Modifier.padding(horizontal = Dimens.screenPadding))
    }
}
