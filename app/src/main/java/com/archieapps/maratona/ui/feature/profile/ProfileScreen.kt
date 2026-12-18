package com.archieapps.maratona.ui.feature.profile

import com.archieapps.maratona.ui.feature.shelves.ShelfPreviewLoader
import com.archieapps.maratona.core.model.Reading
import kotlinx.coroutines.flow.StateFlow
import androidx.lifecycle.viewModelScope
import com.archieapps.maratona.ui.component.MetricTileSkeleton
import com.archieapps.maratona.ui.component.BookRowSkeleton
import com.archieapps.maratona.ui.component.SkeletonButton
import com.archieapps.maratona.ui.component.SkeletonLabel
import com.archieapps.maratona.ui.component.shimmer
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import com.archieapps.maratona.core.data.AuthRepository
import com.archieapps.maratona.core.data.ProfileRepository
import com.archieapps.maratona.core.data.ShelfRepository
import com.archieapps.maratona.core.data.SocialRepository
import com.archieapps.maratona.core.model.FollowStatus
import com.archieapps.maratona.core.model.Profile
import com.archieapps.maratona.core.model.ProfileStats
import com.archieapps.maratona.core.model.Shelf
import com.archieapps.maratona.core.model.maratonaCover
import com.archieapps.maratona.ui.LoadViewModel
import com.archieapps.maratona.ui.LoadedContent
import com.archieapps.maratona.ui.component.Avatar
import com.archieapps.maratona.ui.component.BackAction
import com.archieapps.maratona.ui.component.BarAction
import com.archieapps.maratona.ui.component.BookRow
import com.archieapps.maratona.ui.component.DetailHeroSkeleton
import com.archieapps.maratona.ui.component.MaratonaButton
import com.archieapps.maratona.ui.component.MaratonaCard
import com.archieapps.maratona.ui.component.MaratonaOutlinedButton
import com.archieapps.maratona.ui.component.MaratonaTopBar
import com.archieapps.maratona.ui.component.MetricTile
import com.archieapps.maratona.ui.component.SectionHeader
import com.archieapps.maratona.ui.component.SoftBadge
import com.archieapps.maratona.ui.design.Dimens
import com.archieapps.maratona.ui.design.LocalMaratonaPalette
import com.archieapps.maratona.ui.feature.shelves.ShelfCard
import com.archieapps.maratona.ui.maratonaViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

data class ProfileData(
    val profile: Profile,
    val stats: ProfileStats?,
    val follow: FollowStatus?,
    val shelves: List<Shelf>,
    val self: Boolean,
)

class ProfileViewModel(
    private val requestedId: String?,
    private val profiles: ProfileRepository,
    private val shelves: ShelfRepository,
    private val social: SocialRepository,
    private val auth: AuthRepository,
) : LoadViewModel<ProfileData>() {
    private val loader = ShelfPreviewLoader(shelves, viewModelScope)
    val previews: StateFlow<Map<String, List<Reading>>> = loader.previews

    init {
        load()
    }

    override suspend fun fetch(): ProfileData = coroutineScope {
        val me = auth.profileId()
        val id = requestedId ?: me
        val self = id == me
        val profile = async { profiles.complete(id) }
        val stats = async { runCatching { profiles.stats(id) }.getOrNull() }
        val follow = async { if (self) null else runCatching { social.followStatus(id) }.getOrNull() }
        val shelfList = async { runCatching { shelves.shelves(id) }.getOrDefault(emptyList()) }
        val shelfData = shelfList.await().filter { it.maratonaId == null }.sortedWith(compareByDescending<Shelf> { it.fixado }.thenBy { it.indice ?: 0 })
        loader.load(shelfData)
        ProfileData(
            profile = profile.await(),
            stats = stats.await(),
            follow = follow.await(),
            shelves = shelfData,
            self = self,
        )
    }

    fun toggleFollow() {
        val data = state.value.data ?: return
        val id = data.profile.person.profileId ?: return
        val following = data.follow?.seguindo == true
        act(if (following) "Você deixou de seguir" else "Seguindo ${data.profile.person.name}") {
            if (following) social.unfollow(id) else social.follow(id)
        }
    }
}

@Composable
fun ProfileScreen(
    profileId: String?,
    onBack: (() -> Unit)?,
    onOpenShelf: (String) -> Unit,
    onOpenBook: (String) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenEdit: () -> Unit,
    onOpenPets: () -> Unit,
    onOpenDiary: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCollections: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = maratonaViewModel(key = "profile-${profileId ?: "me"}") {
        ProfileViewModel(profileId, it.profiles, it.shelves, it.social, it.auth)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val previews by viewModel.previews.collectAsStateWithLifecycle()
    val palette = LocalMaratonaPalette.current

    Column(modifier.fillMaxSize()) {
        val data = state.data
        MaratonaTopBar(
            title = if (onBack == null) "Perfil" else data?.profile?.person?.name ?: "Perfil",
            large = onBack == null,
            leading = onBack?.let { { BackAction(it) } },
            actions = {
                if (data?.self == true) {
                    BarAction(Icons.Rounded.Edit, "Editar perfil", onOpenEdit)
                    BarAction(Icons.Rounded.Settings, "Ajustes", onOpenSettings)
                }
            },
        )
        PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = viewModel::refresh, modifier = Modifier.weight(1f)) {
            LoadedContent(state, viewModel::refresh, viewModel::consumeNotice, placeholder = { ProfileSkeleton(self = onBack == null) }) { info ->
                val person = info.profile.person
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Dimens.space32)) {
                    item {
                        Column(Modifier.fillMaxWidth()) {
                            val banner = maratonaCover(info.profile.banner)
                            if (!banner.isNullOrBlank()) {
                                AsyncImage(
                                    model = banner,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth().height(110.dp).padding(horizontal = Dimens.screenPadding)
                                        .background(palette.socialWash, MaterialTheme.shapes.large),
                                )
                            }
                            Row(
                                modifier = Modifier.padding(horizontal = Dimens.screenPadding, vertical = Dimens.space12),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Dimens.space16),
                            ) {
                                Avatar(person = person, size = 72.dp)
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(person.name, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
                                    val handleLine = listOfNotNull(person.handle?.let { "@$it" }, person.pronome?.takeIf { it.isNotBlank() }).joinToString(" · ")
                                    if (handleLine.isNotBlank()) {
                                        Text(handleLine, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    val follow = info.follow
                                    if (follow != null) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (follow.mutuo) SoftBadge("Mútuo", palette.social) else if (follow.seguido) SoftBadge("Segue você", palette.social)
                                        }
                                    }
                                }
                            }
                            person.sobre?.takeIf { it.isNotBlank() }?.let {
                                Text(
                                    it,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = Dimens.screenPadding),
                                )
                            }
                            if (!info.self && info.follow != null) {
                                val following = info.follow.seguindo
                                Box(Modifier.padding(horizontal = Dimens.screenPadding, vertical = Dimens.space12)) {
                                    if (following) {
                                        MaratonaOutlinedButton(onClick = viewModel::toggleFollow, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) { Text("Seguindo") }
                                    } else {
                                        MaratonaButton(onClick = viewModel::toggleFollow, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) { Text("Seguir") }
                                    }
                                }
                            }
                        }
                    }
                    info.stats?.let { stats ->
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding, vertical = Dimens.space8),
                                horizontalArrangement = Arrangement.spacedBy(Dimens.space8),
                            ) {
                                MetricTile(stats.estantes.toString(), "Estantes", palette.accent, Modifier.weight(1f))
                                MetricTile(stats.historicos.toString(), "Registros", palette.success, Modifier.weight(1f))
                                MetricTile((stats.maratonas + stats.lcs).toString(), "Eventos", palette.social, Modifier.weight(1f))
                            }
                        }
                    }
                    info.profile.leitura?.let { reading ->
                        item { SectionHeader("Lendo agora") }
                        item {
                            BookRow(
                                title = reading.title,
                                subtitle = reading.edicao?.authorLine,
                                detail = reading.summary,
                                coverUrl = reading.edicao?.cover,
                                fraction = reading.fraction,
                                onClick = if (info.self) ({ onOpenBook(reading.id) }) else null,
                            )
                        }
                    }
                    if (info.self) {
                        item { SectionHeader("Seu espaço") }
                        item {
                            MaratonaCard(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding),
                                padding = PaddingValues(vertical = Dimens.space4),
                            ) {
                                LinkRow(Icons.Rounded.History, "Histórico e estatísticas", onOpenHistory)
                                LinkRow(Icons.Rounded.EditCalendar, "Diário", onOpenDiary)
                                LinkRow(Icons.Rounded.AutoStories, "Coleções", onOpenCollections)
                                val pet = info.profile.bichinho ?: info.profile.ovinho
                                LinkRow(Icons.Rounded.Pets, "Bichinhos", onOpenPets, detail = pet?.bichinho?.nome?.let { "$it · nível ${pet.nivel}" })
                            }
                        }
                    } else {
                        (info.profile.bichinho ?: info.profile.ovinho)?.let { pet ->
                            item { SectionHeader("Bichinho") }
                            item {
                                Text(
                                    "${pet.bichinho?.nome ?: "Bichinho"} · nível ${pet.nivel}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = Dimens.screenPadding),
                                )
                            }
                        }
                    }
                    if (info.shelves.isNotEmpty()) {
                        item { SectionHeader("Estantes", trailing = info.shelves.size.toString()) }
                        items(info.shelves, key = { it.id }) { shelf -> ShelfCard(shelf = shelf, preview = previews[shelf.id], onClick = { onOpenShelf(shelf.id) }) }
                    }
                }
            }
        }
    }
}

@Composable
private fun LinkRow(icon: ImageVector, label: String, onClick: () -> Unit, detail: String? = null, detailLoading: Boolean = false) {
    val palette = LocalMaratonaPalette.current
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = Dimens.space16, vertical = Dimens.space12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.space12),
    ) {
        Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            detail?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (detailLoading) Modifier.shimmer(text = true) else Modifier,
                )
            }
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = palette.inkFaint)
    }
}

@Composable
internal fun ProfileSkeleton(self: Boolean) {
    val type = MaterialTheme.typography
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(horizontal = Dimens.screenPadding, vertical = Dimens.space12),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.space16),
        ) {
            Box(Modifier.size(72.dp).shimmer(corner = 36.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SkeletonLabel("Nome do leitor", type.headlineSmall)
                if (!self) SkeletonLabel("@usuario", type.bodyMedium)
            }
        }
        if (!self) {
            Box(Modifier.padding(horizontal = Dimens.screenPadding, vertical = Dimens.space12)) { SkeletonButton(Modifier.fillMaxWidth()) }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding, vertical = Dimens.space8),
            horizontalArrangement = Arrangement.spacedBy(Dimens.space8),
        ) {
            MetricTileSkeleton("Estantes", Modifier.weight(1f))
            MetricTileSkeleton("Registros", Modifier.weight(1f))
            MetricTileSkeleton("Eventos", Modifier.weight(1f))
        }
        SectionHeader("Lendo agora")
        BookRowSkeleton()
        if (self) {
            SectionHeader("Seu espaço")
            MaratonaCard(
                modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.screenPadding),
                padding = PaddingValues(vertical = Dimens.space4),
            ) {
                LinkRow(Icons.Rounded.History, "Histórico e estatísticas", {})
                LinkRow(Icons.Rounded.EditCalendar, "Diário", {})
                LinkRow(Icons.Rounded.AutoStories, "Coleções", {})
                LinkRow(Icons.Rounded.Pets, "Bichinhos", {}, detail = "Bichinho · nível 1", detailLoading = true)
            }
        }
    }
}
