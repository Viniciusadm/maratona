package com.archieapps.maratona.screens

import android.graphics.Bitmap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.archieapps.maratona.MainActivity
import com.archieapps.maratona.MaratonaApplication
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w384dp-h832dp-450dpi", application = DemoApplication::class)
class ScreenTour {

    companion object {
        @BeforeClass
        @JvmStatic
        fun requireOptIn() {
            assumeTrue(System.getenv("MARATONA_TOUR") != null)
        }
    }

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val outDir = File(System.getProperty("user.dir"), "build/screens").apply { mkdirs() }

    private fun shot(name: String) {
        rule.waitForIdle()
        var bitmap: Bitmap? = null
        rule.runOnUiThread {
            val main = rule.activity.window.decorView
            val result = Bitmap.createBitmap(main.width, main.height, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(result)
            val global = Class.forName("android.view.WindowManagerGlobal")
            val instance = global.getMethod("getInstance").invoke(null)
            val field = global.getDeclaredField("mViews").apply { isAccessible = true }
            @Suppress("UNCHECKED_CAST")
            val views = (field.get(instance) as List<android.view.View>).filter { it.isShown && it.width > 0 }
            views.forEach { view ->
                val location = IntArray(2)
                view.getLocationOnScreen(location)
                canvas.save()
                canvas.translate(location[0].toFloat(), location[1].toFloat())
                view.draw(canvas)
                canvas.restore()
            }
            bitmap = result
        }
        File(outDir, "$name.png").outputStream().use { bitmap!!.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val scale = rule.activity.resources.displayMetrics.density
        val nodes = rule.onAllNodes(hasText("", substring = true), useUnmergedTree = true).fetchSemanticsNodes()
        File(outDir, "$name.txt").writeText(nodes.joinToString("\n") { n ->
            val t = n.config.getOrElseNullable(SemanticsProperties.Text) { null }?.joinToString().orEmpty()
            val b = n.boundsInRoot
            "%.1f-%.1f (%.1f) x=%.1f w=%.1f %s".format(b.top / scale, b.bottom / scale, b.height / scale, b.left / scale, b.width / scale, t)
        })
    }

    private fun settle(rounds: Int = 12) {
        repeat(rounds) {
            rule.runOnUiThread { org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(250)) }
            rule.mainClock.advanceTimeBy(250)
            Thread.sleep(40)
        }
    }

    private fun tab(label: String) {
        rule.onAllNodesWithText(label).onFirst().performClick()
        settle()
    }

    private fun back() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        settle()
    }

    private fun open(text: String): Boolean {
        val nodes = rule.onAllNodesWithText(text, substring = true)
        if (nodes.fetchSemanticsNodes().isEmpty()) return false
        nodes.onFirst().performClick()
        settle()
        return true
    }

    private fun action(description: String): Boolean {
        val nodes = rule.onAllNodes(hasContentDescription(description))
        if (nodes.fetchSemanticsNodes().isEmpty()) return false
        nodes.onFirst().performClick()
        settle()
        return true
    }

    private fun scrollTo(text: String) {
        rule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText(text))
        settle(6)
        rule.onAllNodes(hasScrollAction()).onFirst().performTouchInput { swipeUp() }
        settle(6)
    }

    @Test
    fun tour() {
        val app = ApplicationProvider.getApplicationContext<MaratonaApplication>()
        val ok = runBlocking { app.container.auth.signInWithCookie("demo") }
        check(ok)
        settle()
        shot("01_inicio")
        if (open("Registrar leitura")) { shot("01b_registrar"); back() }
        if (open("Dom Casmurro")) {
            shot("02_livro")
            scrollTo("Histórico")
            shot("02b_livro_historico")
            back()
        }
        if (action("Diário")) { shot("03_diario"); back() }
        if (action("Buscar livros")) {
            rule.onAllNodes(hasSetTextAction()).onFirst().performTextInput("Machado")
            settle()
            shot("04_busca")
            back()
        }
        tab("Estantes"); shot("05_estantes")
        if (open("Clássicos brasileiros")) { shot("06_estante"); back() }
        if (action("Coleções")) { shot("07_colecoes"); back() }
        tab("Social"); shot("08_social")
        if (open("atualizou")) { shot("09_atividade"); back() }
        if (action("Pessoas")) { shot("10_pessoas"); back() }
        if (action("Sussurros")) { shot("11_sussurros"); back() }
        tab("Maratonas"); shot("12_eventos")
        if (open("Clube do Domingo")) { shot("13_coletiva"); back() }
        if (open("Coletivas")) { shot("12b_coletivas") }
        tab("Perfil"); shot("14_perfil")
        if (open("Histórico e estatísticas")) { shot("15_historico"); back() }
        if (open("Bichinhos")) { shot("16_bichinhos"); back() }
        if (action("Editar perfil")) { shot("17_editar_perfil"); back() }
        if (action("Ajustes")) { shot("18_ajustes"); back() }
    }
}
