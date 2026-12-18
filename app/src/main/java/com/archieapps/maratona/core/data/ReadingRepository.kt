package com.archieapps.maratona.core.data

import com.archieapps.maratona.core.model.CatalogResult
import com.archieapps.maratona.core.model.Edition
import com.archieapps.maratona.core.model.HistoryEntry
import com.archieapps.maratona.core.model.HistorySummary
import com.archieapps.maratona.core.model.Me
import com.archieapps.maratona.core.model.Page
import com.archieapps.maratona.core.model.Reading
import com.archieapps.maratona.core.model.ReadingMode
import com.archieapps.maratona.core.model.ShelfMembership
import com.archieapps.maratona.core.net.MaratonaJson
import com.archieapps.maratona.core.net.TrpcClient
import com.archieapps.maratona.core.net.input
import com.archieapps.maratona.core.net.inputWithNulls
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

data class ProgressInput(
    val readingId: String,
    val read: Double,
    val mode: ReadingMode,
    val totalPages: Int?,
    val totalMinutes: Int?,
    val comment: String?,
    val emotions: List<Int>,
    val visibility: String?,
    val registeredAt: String?,
    val historyId: String? = null,
)

data class HistoryFilter(
    val kind: String = "",
    val progressMin: Int = 0,
    val progressMax: Int = 100,
    val after: String = "",
    val before: String = "",
    val ratings: List<Int> = emptyList(),
    val emotions: List<Int> = emptyList(),
    val book: String = "",
    val comment: String = "",
    val withGifs: Boolean = false,
    val visibility: String? = null,
) {
    val hasProgress: Boolean
        get() = progressMin > 0 || progressMax < 100

    val advancedCount: Int
        get() = listOf(hasProgress, after.isNotBlank(), before.isNotBlank(), ratings.isNotEmpty(), emotions.isNotEmpty(), comment.isNotBlank(), withGifs, visibility != null).count { it }

    val isDefault: Boolean
        get() = this == HistoryFilter()
}

data class RatingInput(
    val readingId: String,
    val rating: Int,
    val comment: String?,
    val emotions: List<Int>,
    val visibility: String?,
    val createHistory: Boolean,
    val historyId: String? = null,
    val registeredAt: String? = null,
)

class ReadingRepository(private val client: TrpcClient, private val changes: DataChanges) {
    suspend fun me(): Me? {
        val element = client.query("profile.me")
        if (element !is JsonObject) return null
        return MaratonaJson.decodeFromJsonElement(Me.serializer(), element)
    }

    suspend fun reading(id: String): Reading =
        client.query("estante.livro", input("desafioId" to id), Reading.serializer())

    suspend fun history(profileId: String, page: Int = 0, readingId: String? = null, kind: String = ""): Page<HistoryEntry> =
        client.query(
            "profile.historicos",
            input("perfilId" to profileId, "page" to page, "desafioId" to readingId, "tipo" to kind),
            Page.serializer(HistoryEntry.serializer()),
        )

    suspend fun filteredHistory(profileId: String, filter: HistoryFilter, newestFirst: Boolean, page: Int, limit: Int = 20): Page<HistoryEntry> =
        client.query(
            "profile.historicos",
            input(
                "perfilId" to profileId,
                "page" to page,
                "limit" to limit,
                "ordem" to if (newestFirst) "desc" else "asc",
                "tipo" to filter.kind,
                "progresso" to listOf(filter.progressMin, filter.progressMax).takeIf { filter.hasProgress },
                "progressoDepois" to filter.after.takeIf { it.isNotBlank() },
                "progressoAntes" to filter.before.takeIf { it.isNotBlank() },
                "avaliacoes" to filter.ratings.takeIf { it.isNotEmpty() },
                "emocoes" to filter.emotions.takeIf { it.isNotEmpty() },
                "livroPesquisa" to filter.book.trim().takeIf { it.isNotEmpty() },
                "pesquisa" to filter.comment.trim().takeIf { it.isNotEmpty() },
                "contemGifs" to true.takeIf { filter.withGifs },
                "visibilidade" to filter.visibility,
            ),
            Page.serializer(HistoryEntry.serializer()),
        )

    suspend fun readingHistory(readingId: String, page: Int = 0): Page<HistoryEntry> =
        client.query(
            "profile.historicos",
            input("desafioId" to readingId, "page" to page, "limit" to 50, "ordem" to "desc"),
            Page.serializer(HistoryEntry.serializer()),
        )

    suspend fun fullReadingHistory(readingId: String): List<HistoryEntry> {
        val entries = mutableListOf<HistoryEntry>()
        var page = 0
        do {
            val result = readingHistory(readingId, page)
            entries += result.results
            page++
        } while (result.hasNext && result.results.isNotEmpty() && page < 20)
        return entries
    }

    suspend fun historySummary(readingId: String): HistorySummary =
        client.query("profile.historicosResumo", input("desafioId" to readingId), HistorySummary.serializer())

    suspend fun edition(id: String): Edition =
        client.query("edicao.get", input("edicaoId" to id), Edition.serializer())

    suspend fun synopsis(id: String): String? {
        val element = client.query("edicao.sinopse", input("edicaoId" to id)) as? JsonObject ?: return null
        return (element["sinopse"] as? JsonPrimitive)?.contentOrNull
    }

    suspend fun shelvesContaining(editionId: String): List<ShelfMembership> =
        client.query(
            "estante.listagemContem",
            input("edicaoId" to editionId, "incluirMaratonas" to false),
            ListSerializer(ShelfMembership.serializer()),
        )

    suspend fun searchMine(query: String): List<Reading> {
        val element = client.query("desafio.pesquisarDesafios", input("q" to query.trim()))
        return (element as? kotlinx.serialization.json.JsonArray).orEmpty().mapNotNull { item ->
            val o = item as? JsonObject ?: return@mapNotNull null
            val id = (o["id"] as? JsonPrimitive)?.contentOrNull ?: return@mapNotNull null
            runCatching { reading(id) }.getOrNull()
        }
    }

    suspend fun catalog(query: String): CatalogResult =
        client.query("catalogo.pesquisar", input("q" to query.trim()), CatalogResult.serializer())

    suspend fun variations(editionId: String): List<Edition> =
        client.query(
            "catalogo.pesquisarVariacoes",
            input("edicaoId" to editionId, "pesquisa" to "", "exibirVinculos" to true, "size" to 50),
            ListSerializer(Edition.serializer()),
        )

    suspend fun updateProgress(progress: ProgressInput) {
        client.mutation(
            "desafio.atualizarLeitura",
            input(
                "desafioId" to progress.readingId,
                "historicoId" to progress.historyId,
                "lidas" to progress.read,
                "modoLeitura" to progress.mode.code,
                "numPaginas" to progress.totalPages,
                "tempoDuracao" to progress.totalMinutes,
                "comentario" to progress.comment?.takeIf { it.isNotBlank() },
                "emocoesId" to progress.emotions.takeIf { it.isNotEmpty() },
                "visibilidade" to progress.visibility,
                "registradoAt" to progress.registeredAt,
                "confirmado" to true,
            ),
            dates = listOf("registradoAt"),
        )
        changes.bump()
    }

    suspend fun rate(rating: RatingInput) {
        client.mutation(
            "desafio.avaliarLeitura",
            input(
                "desafioId" to rating.readingId,
                "avaliacaoTipo" to rating.rating,
                "avaliacaoComentario" to rating.comment?.takeIf { it.isNotBlank() },
                "emocoesId" to rating.emotions.takeIf { it.isNotEmpty() },
                "visibilidade" to rating.visibility,
                "criarHistorico" to rating.createHistory,
                "historicoId" to rating.historyId,
                "registradoAt" to rating.registeredAt,
            ),
            dates = listOf("registradoAt"),
        )
        changes.bump()
    }

    suspend fun fixTotal(readingId: String, mode: ReadingMode, pages: Int?, minutes: Int?) {
        client.mutation(
            "desafio.corrigirTotal",
            input("desafioId" to readingId, "modoLeitura" to mode.code, "numPaginas" to pages, "tempoDuracao" to minutes),
        )
        changes.bump()
    }

    suspend fun setCurrent(readingId: String?) {
        client.mutation("desafio.definirLeituraAtual", inputWithNulls("desafioId" to readingId))
        changes.bump()
    }

    suspend fun removeHistory(historyId: String) {
        client.mutation("desafio.removerHistorico", input("historicoId" to historyId))
        changes.bump()
    }

    suspend fun removePause(readingId: String) {
        client.mutation("desafio.removerPausa", input("desafioId" to readingId))
        changes.bump()
    }

    suspend fun switchEdition(readingId: String, editionId: String) {
        client.mutation("desafio.trocarEdicao", input("desafioId" to readingId, "novaEdicaoId" to editionId))
        changes.bump()
    }

    suspend fun requestGrouping(editionId: String, originalId: String, note: String?) {
        client.mutation(
            "edicao.solicitarAgrupamento",
            input("edicaoId" to editionId, "originalId" to originalId, "observacao" to note?.takeIf { it.isNotBlank() }),
        )
    }

}
