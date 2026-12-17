package com.archieapps.maratona.screens

import androidx.compose.foundation.layout.padding
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.archieapps.maratona.ui.design.MaratonaTheme
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w384dp-h832dp-450dpi")
class SkeletonGallery {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val outDir = File(System.getProperty("user.dir"), "build/skeletons").apply { mkdirs() }

    private fun render(name: String, content: @Composable () -> Unit) {
        assumeTrue(System.getenv("MARATONA_SKELETONS") != null)
        rule.setContent {
            MaratonaTheme {
                Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().verticalScroll(androidx.compose.foundation.rememberScrollState())) { content() }
            }
        }
        rule.mainClock.autoAdvance = false
        rule.mainClock.advanceTimeBy(700)
        rule.waitForIdle()
        var bitmap: Bitmap? = null
        rule.runOnUiThread {
            val view = rule.activity.window.decorView
            bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also { view.draw(android.graphics.Canvas(it)) }
        }
        val nodes = rule.onAllNodes(androidx.compose.ui.test.hasText("", substring = true).or(androidx.compose.ui.test.hasTestTag("sk")), useUnmergedTree = true).fetchSemanticsNodes()
        File(outDir, "$name.txt").writeText(nodes.joinToString("\n") { n ->
            val t = n.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.Text) { null }?.joinToString() ?: (n.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.TestTag) { null } ?: "")
            val b = n.boundsInRoot
            "%.1f-%.1f (%.1f) x=%.1f %s".format(b.top / 2.8125f, b.bottom / 2.8125f, b.height / 2.8125f, b.left / 2.8125f, t)
        })
        File(outDir, "$name.png").outputStream().use { bitmap!!.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Composable
    private fun Bar(title: String, back: Boolean = true, subtitle: String? = null, large: Boolean = false, actions: Int = 0) {
        com.archieapps.maratona.ui.component.MaratonaTopBar(
            title = title,
            subtitle = subtitle,
            large = large,
            leading = if (back) ({ com.archieapps.maratona.ui.component.BackAction({}) }) else null,
            actions = { repeat(actions) { com.archieapps.maratona.ui.component.BarAction(androidx.compose.material.icons.Icons.Rounded.Search, "", {}) } },
        )
    }

    @Composable
    private fun Tabs(vararg labels: String) {
        com.archieapps.maratona.ui.component.SegmentedPicker(
            segments = labels.map { com.archieapps.maratona.ui.component.Segment(it) },
            selected = 0,
            onSelect = {},
            modifier = androidx.compose.ui.Modifier.padding(horizontal = com.archieapps.maratona.ui.design.Dimens.screenPadding, vertical = com.archieapps.maratona.ui.design.Dimens.space8),
        )
    }

    @Test
    fun home() = render("01_inicio") {
        com.archieapps.maratona.ui.component.MaratonaTopBar(
            title = "Boa tarde, Helena",
            subtitle = "16 de dezembro",
            large = true,
            leading = { com.archieapps.maratona.ui.component.MascotBadge() },
            actions = {
                com.archieapps.maratona.ui.component.BarAction(androidx.compose.material.icons.Icons.Rounded.Search, "", {})
                com.archieapps.maratona.ui.component.BarAction(androidx.compose.material.icons.Icons.Rounded.Search, "", {})
            },
        )
        com.archieapps.maratona.ui.feature.home.HomeSkeleton(com.archieapps.maratona.ui.feature.home.HomeShape(1, 0, false, 0, 0))
    }

    @Test fun book() = render("02_livro") { Bar("Dom Casmurro", actions = 1); com.archieapps.maratona.ui.feature.book.BookSkeleton(peers = 4, notes = 0) }
    @Test fun diary() = render("03_diario") { Bar("Diário", subtitle = "Hoje · 16 de dezembro"); com.archieapps.maratona.ui.feature.diary.DiarySkeleton() }
    @Test fun shelves() = render("05_estantes") { Bar("Estantes", back = false, subtitle = "1 estantes · 1 livros", large = true, actions = 2); com.archieapps.maratona.ui.feature.shelves.ShelvesSkeleton() }
    @Test fun shelf() = render("06_estante") {
        Bar("Clássicos brasileiros", subtitle = "8 livros · 3 lidos", actions = 2); Tabs("Todos", "Não lidos", "Lidos")
        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.height(androidx.compose.ui.unit.Dp(700f))) {
            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                columns = androidx.compose.foundation.lazy.grid.GridCells.Adaptive(androidx.compose.ui.unit.Dp(108f)),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(start = com.archieapps.maratona.ui.design.Dimens.screenPadding, end = com.archieapps.maratona.ui.design.Dimens.screenPadding),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(com.archieapps.maratona.ui.design.Dimens.gutter),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(com.archieapps.maratona.ui.design.Dimens.space16),
            ) { items(6) { com.archieapps.maratona.ui.component.BookPosterSkeleton() } }
        }
    }
    @Test fun collections() = render("07_colecoes") { Bar("Coleções", subtitle = "Grupos de estantes"); com.archieapps.maratona.ui.feature.shelves.CollectionsSkeleton() }
    @Test fun feed() = render("08_social") { Bar("Social", back = false, large = true, actions = 2); Tabs("Todos", "Mútuos", "Eu"); repeat(4) { com.archieapps.maratona.ui.feature.social.ActivityCardSkeleton() } }
    @Test fun activity() = render("09_atividade") { Bar("Atividade"); com.archieapps.maratona.ui.feature.social.ActivitySkeleton() }
    @Test fun people() = render("10_pessoas") { Bar("Pessoas"); Tabs("Seguindo", "Seguidores"); com.archieapps.maratona.ui.feature.social.PeopleSkeleton(true) }
    @Test fun whispers() = render("11_sussurros") { Bar("Sussurros", subtitle = "Conversas privadas sobre atividades"); com.archieapps.maratona.ui.feature.social.PeopleSkeleton(false) }
    @Test fun events() = render("12_eventos") { Bar("Maratonas", back = false, subtitle = "Maratonas e leituras coletivas", large = true); Tabs("Minhas", "Maratonas", "Coletivas"); androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.height(com.archieapps.maratona.ui.design.Dimens.space4)); com.archieapps.maratona.ui.feature.events.EventsSkeleton(true) }
    @Test fun groupRead() = render("13_coletiva") { Bar("Clube do Domingo"); com.archieapps.maratona.ui.feature.events.EventDetailSkeleton(true) }
    @Test fun profile() = render("14_perfil") { Bar("Perfil", back = false, actions = 2); com.archieapps.maratona.ui.feature.profile.ProfileSkeleton(true) }
    @Test fun history() = render("15_historico") { Bar("Histórico", subtitle = "2 registros"); com.archieapps.maratona.ui.feature.profile.HistorySkeleton() }
    @Test fun pets() = render("16_bichinhos") { Bar("Bichinhos", subtitle = "Ganham experiência com suas leituras"); androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.height(androidx.compose.ui.unit.Dp(700f))) { com.archieapps.maratona.ui.feature.profile.PetsSkeleton() } }
    @Test fun editProfile() = render("17_editar_perfil") { Bar("Editar perfil"); com.archieapps.maratona.ui.feature.profile.EditProfileSkeleton() }
    @Test fun settings() = render("18_ajustes") { Bar("Ajustes"); com.archieapps.maratona.ui.feature.profile.SettingsSkeleton() }
}
