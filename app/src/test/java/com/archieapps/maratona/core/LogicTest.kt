package com.archieapps.maratona.core

import androidx.compose.ui.graphics.Color
import com.archieapps.maratona.core.data.AuthRepository
import com.archieapps.maratona.core.logic.DateText
import com.archieapps.maratona.core.model.HistoryEntry
import com.archieapps.maratona.core.model.Reading
import com.archieapps.maratona.core.model.maratonaCover
import com.archieapps.maratona.core.net.MaratonaException
import com.archieapps.maratona.core.net.SessionExpired
import com.archieapps.maratona.core.net.TrpcClient
import com.archieapps.maratona.core.net.input
import com.archieapps.maratona.core.net.inputWithNulls
import com.archieapps.maratona.ui.feature.book.progressDeltas
import com.archieapps.maratona.ui.feature.events.slugOf
import com.archieapps.maratona.ui.feature.reading.registeredAt
import com.archieapps.maratona.ui.feature.shelves.cssColor
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.time.LocalDate

class LogicTest {
    @Test
    fun parseUnwrapsSuperjson() = runTest {
        val result = TrpcClient.parse(200, """{"result":{"data":{"json":{"a":1}}}}""") {}
        assertEquals(JsonPrimitive(1), (result as JsonObject)["a"])
    }

    @Test
    fun parseUnwrapsBatchArray() = runTest {
        val result = TrpcClient.parse(200, """[{"result":{"data":{"json":true}}}]""") {}
        assertEquals(JsonPrimitive(true), result)
    }

    @Test
    fun unauthorizedClearsSession() = runTest {
        var cleared = false
        try {
            TrpcClient.parse(401, """{"error":{"json":{"message":"x","data":{"code":"UNAUTHORIZED","httpStatus":401}}}}""") { cleared = true }
            fail("expected SessionExpired")
        } catch (_: SessionExpired) {
        }
        assertTrue(cleared)
    }

    @Test
    fun errorsBecomeFriendlyMessages() = runTest {
        try {
            TrpcClient.parse(429, """{"error":{"json":{"message":"Entre em contato conosco","data":{"code":"TOO_MANY_REQUESTS","httpStatus":429}}}}""") {}
            fail("expected MaratonaException")
        } catch (error: MaratonaException) {
            assertEquals("TOO_MANY_REQUESTS", error.code)
            assertFalse(error.message.orEmpty().contains("Entre em contato"))
        }
    }

    @Test
    fun inputSkipsNullsUnlessAsked() {
        assertEquals(setOf("a"), input("a" to 1, "b" to null).keys)
        assertEquals(setOf("a", "b"), inputWithNulls("a" to 1, "b" to null).keys)
        val nested = input("lista" to listOf(mapOf("url" to "x")))
        assertEquals("""{"lista":[{"url":"x"}]}""", nested.toString())
    }

    @Test
    fun cookieNormalization() {
        val name = AuthRepository.SESSION_COOKIE
        assertEquals("$name=abc", AuthRepository.normalize("abc"))
        assertEquals("$name=abc", AuthRepository.normalize("foo=1; $name=abc; bar=2"))
        assertNull(AuthRepository.normalize("  "))
    }

    @Test
    fun coverHostsAreRewritten() {
        assertEquals("https://cdn.maratona.app/x.jpg", maratonaCover("https://edicoes.s3.sa-east-1.amazonaws.com/x.jpg"))
        assertEquals("https://assets.maratona.app/u.jpg", maratonaCover("https://maratona.s3.sa-east-1.amazonaws.com/u.jpg"))
        assertNull(maratonaCover(""))
    }

    @Test
    fun readingProgress() {
        val reading = Reading(lidas = 48.0, numPaginas = 480, modoLeitura = 0)
        assertEquals(10, reading.percent)
        assertEquals("48 de 480 páginas · 10%", reading.summary)
        assertEquals(1f, Reading(completo = true).fraction)
        assertEquals("25%", Reading(lidas = 25.0, modoLeitura = 1).summary.substringBefore(" ·"))
    }

    @Test
    fun dayOnlyDatesDoNotShiftTimezone() {
        assertEquals(LocalDate.of(2026, 12, 11), DateText.parse("2026-12-11T00:00:00.000Z"))
        assertEquals(LocalDate.of(2026, 12, 11), DateText.parse("2026-12-11"))
    }

    @Test
    fun registeredAtOnlyForPastDays() {
        assertNull(registeredAt(LocalDate.now().toString()))
        val past = registeredAt(LocalDate.now().minusDays(2).toString())
        assertTrue(past!!.endsWith("Z"))
    }

    @Test
    fun cssColors() {
        assertEquals(Color(84, 57, 136), cssColor("rgba(84,57,136,1)"))
        assertEquals(Color(0xFFF43F5E), cssColor("#f43f5e"))
        assertEquals(Color.Red, cssColor("nope", Color.Red))
    }

    @Test
    fun slugs() {
        assertEquals("clube-do-domingo", slugOf("Clube do Domingo!"))
        assertEquals("cafe-com-livros", slugOf("  Café com Livros "))
    }

    @Test
    fun progressDeltasCompareWithPreviousEntryOfSameMode() {
        val entries = listOf(
            HistoryEntry(id = "c", lidas = 48.0, numPaginas = 480),
            HistoryEntry(id = "r", tipo = "avaliacao", avaliacao = 1),
            HistoryEntry(id = "b", lidas = 28.0, numPaginas = 480),
            HistoryEntry(id = "a", lidas = 30.0, numPaginas = 480),
        )
        assertEquals(mapOf("c" to "+20 pág."), progressDeltas(entries))
        clock()
    }

    private fun clock() {
        assertEquals(null, DateText.clock("2026-12-16T00:00:00.000Z"))
        assertEquals(null, DateText.clock("2026-12-16"))
    }

    @Test
    fun weekStatsCountsPagesDaysAndStreak() {
        val today = java.time.LocalDate.of(2026, 12, 16)
        fun entry(id: String, day: String, pages: Double) = com.archieapps.maratona.core.model.HistoryEntry(
            id = id, registradoAt = "${day}T12:00:00.000Z", lidas = pages, numPaginas = 480, modoLeitura = 0, userDesafioId = "r1",
        )
        val week = com.archieapps.maratona.core.logic.WeekStats.of(
            listOf(entry("c", "2026-12-16", 48.0), entry("b", "2026-12-15", 28.0), entry("a", "2026-12-10", 10.0)),
            today,
        )
        assertEquals(38, week.pages)
        assertEquals(2, week.activeDays)
        assertEquals(2, week.streak)
        assertEquals(java.time.LocalDate.of(2026, 12, 14), week.days.first().date)
    }

    @Test
    fun editedAtKeepsOriginalTimeWhenDayIsUnchanged() {
        val original = "2026-12-10T15:30:00.000Z"
        val day = com.archieapps.maratona.core.logic.DateText.parse(original).toString()
        assertEquals(original, com.archieapps.maratona.ui.feature.reading.editedAt(original, day))
        val moved = com.archieapps.maratona.ui.feature.reading.editedAt(original, "2026-12-08")
        assertEquals(java.time.LocalDate.of(2026, 12, 8), com.archieapps.maratona.core.logic.DateText.parse(moved))
    }

    @Test
    fun progressMathConvertsBetweenPagesAndPercent() {
        val math = com.archieapps.maratona.core.logic.ProgressMath
        assertEquals(10, math.percentOf(48.0, 480))
        assertEquals(240, math.readOf(50.0, 480))
        assertEquals(100, math.percentOf(600.0, 480))
        assertEquals(43, math.percentOf(112.0, 256))
        (0..100).forEach { assertEquals(it, math.percentOf(math.readOf(it.toDouble(), 256)!!.toDouble(), 256)) }
        assertNull(math.percentOf(10.0, null))
        assertNull(math.readOf(10.0, 0))
    }
}
