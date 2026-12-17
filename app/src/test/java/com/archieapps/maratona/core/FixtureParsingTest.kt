package com.archieapps.maratona.core

import com.archieapps.maratona.core.data.MyGroupRead
import com.archieapps.maratona.core.data.PrivacySummary
import com.archieapps.maratona.core.data.ShelfFacets
import com.archieapps.maratona.core.model.Activity
import com.archieapps.maratona.core.model.CatalogResult
import com.archieapps.maratona.core.model.ChallengeProgress
import com.archieapps.maratona.core.model.CommentPage
import com.archieapps.maratona.core.model.CursorPage
import com.archieapps.maratona.core.model.Diary
import com.archieapps.maratona.core.model.Edition
import com.archieapps.maratona.core.model.EventDetail
import com.archieapps.maratona.core.model.EventListItem
import com.archieapps.maratona.core.model.FollowEntry
import com.archieapps.maratona.core.model.HistoryEntry
import com.archieapps.maratona.core.model.HistorySummary
import com.archieapps.maratona.core.model.Me
import com.archieapps.maratona.core.model.Page
import com.archieapps.maratona.core.model.Participant
import com.archieapps.maratona.core.model.PetAlbum
import com.archieapps.maratona.core.model.Profile
import com.archieapps.maratona.core.model.ProfileLookup
import com.archieapps.maratona.core.model.ProfileStats
import com.archieapps.maratona.core.model.Reading
import com.archieapps.maratona.core.model.ReadingMode
import com.archieapps.maratona.core.model.Shelf
import com.archieapps.maratona.core.model.ShelfMembership
import com.archieapps.maratona.core.model.parseConversations
import com.archieapps.maratona.core.net.MaratonaJson
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonElement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FixtureParsingTest {
    private fun raw(name: String): JsonElement {
        val text = requireNotNull(javaClass.getResource("/fixtures/$name.json")) { "fixture $name" }.readText()
        return MaratonaJson.parseToJsonElement(text)
    }

    private fun <T> decode(name: String, strategy: DeserializationStrategy<T>): T =
        MaratonaJson.decodeFromJsonElement(strategy, raw(name))

    @Test
    fun meHasProfileWithCurrentReading() {
        val me = decode("profile.me", Me.serializer())
        val profile = assertNotNull(me.perfil).let { me.perfil!! }
        assertEquals("c5cf690a3e7d2860c1f07fba2", profile.perfilId)
        val reading = profile.leitura!!
        assertEquals(ReadingMode.Pages, reading.mode)
        assertEquals(256, reading.total)
        assertTrue(reading.title.isNotBlank())
        assertTrue(reading.edicao!!.cover!!.startsWith("https://cdn.maratona.app/"))
    }

    @Test
    fun completeProfileHasPets() {
        val profile = decode("profile.perfilCompleto", Profile.serializer())
        assertEquals("Helena Duarte", profile.person.name)
        assertEquals("HD", profile.person.initials)
        assertNotNull(profile.bichinho?.bichinho?.nome)
        assertNotNull(profile.ovinho)
    }

    @Test
    fun shelvesAndBooks() {
        val shelves = decode("estante.listagem", ListSerializer(Shelf.serializer()))
        assertTrue(shelves.isNotEmpty())
        assertTrue(shelves.all { it.id.isNotBlank() && it.nome.isNotBlank() })
        val books = decode("estante.livros", Page.serializer(Reading.serializer()))
        assertTrue(books.results.isNotEmpty())
        assertTrue(books.results.all { it.edicao != null })
        val shelf = decode("estante.get", Shelf.serializer())
        assertTrue(shelf.nome.isNotBlank())
        val single = decode("estante.livro", Reading.serializer())
        assertEquals("c2f52c0e7549d254706276882", single.id)
        assertTrue(single.fraction in 0f..1f)
    }

    @Test
    fun membershipsAndFacets() {
        val memberships = decode("estante.listagemContem", ListSerializer(ShelfMembership.serializer()))
        val first = memberships.first()
        assertTrue(first.contem)
        assertEquals("c2f52c0e7549d254706276882", first.desafioId)
        assertFalse(first.event)
        val facets = decode("estante.filtros", ShelfFacets.serializer())
        assertTrue(facets.formatos.isNotEmpty())
    }

    @Test
    fun historyEntriesHaveKinds() {
        val page = decode("profile.historicos", Page.serializer(HistoryEntry.serializer()))
        assertTrue(page.results.isNotEmpty())
        val entry = page.results.first()
        assertEquals("Progresso", entry.kindLabel)
        assertTrue(entry.amount.contains("páginas"))
        decode("profile.historicosResumo", HistorySummary.serializer())
    }

    @Test
    fun editionAndCatalog() {
        val edition = decode("edicao.get", Edition.serializer())
        assertTrue(edition.titulo.isNotBlank())
        assertEquals("Físico", edition.formatLabel)
        val catalog = decode("catalogo.pesquisar", CatalogResult.serializer())
        assertTrue(catalog.total > 0)
        val item = catalog.results.first()
        assertTrue(item.edicaoId.isNotBlank())
        assertTrue(item.cover.orEmpty().startsWith("https://cdn.maratona.app/"))
    }

    @Test
    fun feedActivities() {
        val feed = decode("social.feed", CursorPage.serializer(Activity.serializer()))
        assertTrue(feed.results.isNotEmpty())
        val current = feed.results.first { it.tipo == "leitura_atual" }
        assertEquals("está lendo", current.headline)
        assertNotNull(current.edicao)
        val lc = feed.results.first { it.tipo == "participar_lc" }
        assertEquals("clube-do-domingo", lc.maratona?.identificador)
        assertEquals("Clube do Domingo", lc.detail)
        assertNull(feed.nextCursor)
    }

    @Test
    fun socialLookups() {
        val lookup = decode("social.perfilPorHandle", ProfileLookup.serializer())
        assertNotNull(lookup.perfil?.profileId)
        decode("social.comentarios", CommentPage.serializer())
        decode("social.seguindoListagem", Page.serializer(FollowEntry.serializer()))
        val (conversations, cursor) = parseConversations(raw("social.conversas"))
        assertTrue(conversations.isEmpty())
        assertNull(cursor)
    }

    @Test
    fun marathonsAndGroupReads() {
        val marathons = decode("maratona.listagem", Page.serializer(EventListItem.serializer()))
        assertTrue(marathons.count > 0)
        assertTrue(marathons.results.all { it.identificador.isNotBlank() })
        val detail = decode("maratona.get", EventDetail.serializer())
        assertTrue(detail.desafios.isNotEmpty())
        assertTrue(detail.categorias.isNotEmpty())
        assertTrue(detail.logo.orEmpty().startsWith("https://assets.maratona.app/"))
        val challenges = decode("maratona.desafios", ListSerializer(ChallengeProgress.serializer()))
        assertTrue(challenges.all { it.maratonaDesafioId.isNotBlank() })
        val lc = decode("leituraColetiva.get", EventDetail.serializer())
        assertEquals("clube-do-domingo", lc.identificador)
        assertNotNull(lc.partipacao?.desafio)
        assertNotNull(lc.desafio?.edicao)
        val participants = decode("leituraColetiva.participantes", Page.serializer(Participant.serializer()))
        assertTrue(participants.results.all { it.participante != null })
        val mine = decode("profile.lcs", Page.serializer(MyGroupRead.serializer()))
        assertEquals("clube-do-domingo", mine.results.first().lc?.identificador)
    }

    @Test
    fun diaryPetsAndStats() {
        val diary = decode("diario.get", Diary.serializer())
        assertTrue(diary.id.isNotBlank())
        val pets = decode("bichinho.listagem", PetAlbum.serializer())
        assertTrue(pets.groups.any { it.first == "Ovinhos" })
        decode("profile.stats", ProfileStats.serializer())
        decode("profile.privacidadeResumo", PrivacySummary.serializer())
    }
}
