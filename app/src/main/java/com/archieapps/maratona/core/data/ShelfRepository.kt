package com.archieapps.maratona.core.data

import com.archieapps.maratona.core.model.Classification
import com.archieapps.maratona.core.model.Collection
import com.archieapps.maratona.core.model.Page
import com.archieapps.maratona.core.model.Reading
import com.archieapps.maratona.core.model.Shelf
import com.archieapps.maratona.core.net.TrpcClient
import com.archieapps.maratona.core.net.input
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer

enum class ShelfFilter(val wire: String, val label: String) {
    All("todos", "Todos"),
    Unread("naoLidos", "Não lidos"),
    Read("lidos", "Lidos"),
}

enum class ShelfOrder(val wire: String, val label: String) {
    Kept("preservar", "Ordem da estante"),
    Title("titulo", "Título"),
    Authors("autores", "Autoria"),
    AddedFirst("adicionado_comeco", "Adicionados por último"),
    AddedLast("adicionado_fim", "Adicionados primeiro"),
    Updated("atualizado_comeco", "Atualizados recentemente"),
    ReadFirst("lidos_comeco", "Lidos primeiro"),
    ReadLast("lidos_final", "Lidos por último"),
    Ratings("avaliacoes", "Avaliações"),
    PagesAsc("num_paginas_crescente", "Menos páginas"),
    PagesDesc("num_paginas_decrescente", "Mais páginas"),
    Newest("publicado_recente", "Publicados recentemente"),
    Oldest("publicado_antigo", "Publicados há mais tempo"),
    Series("serie_volume", "Série e volume"),
    ProgressAsc("porcentagem_menor", "Menor progresso"),
    ProgressDesc("porcentagem_maior", "Maior progresso"),
    Random("aleatorio", "Aleatória"),
}

@Serializable
data class FacetCount(val nome: String = "", val quantidade: Int = 0, val label: String? = null)

@Serializable
data class ShelfFacets(
    val classificacoes: List<Classification> = emptyList(),
    val formatos: List<FacetCount> = emptyList(),
    val idiomas: List<FacetCount> = emptyList(),
)

data class ShelfInput(
    val id: String?,
    val name: String,
    val description: String,
    val visibility: String,
    val color: String,
)

data class CollectionInput(
    val id: String?,
    val name: String,
    val description: String,
    val visibility: String,
    val hideShelvesTab: Boolean,
    val hideShelvesFilters: Boolean,
)

class ShelfRepository(private val client: TrpcClient, private val changes: DataChanges) {
    suspend fun shelves(profileId: String): List<Shelf> =
        client.query("estante.listagem", input("perfilId" to profileId), ListSerializer(Shelf.serializer()))

    suspend fun shelf(id: String): Shelf = client.query("estante.get", input("id" to id), Shelf.serializer())

    suspend fun books(
        shelfId: String,
        filter: ShelfFilter,
        page: Int,
        search: String? = null,
        limit: Int = 30,
    ): Page<Reading> =
        client.query(
            "estante.livros",
            input(
                "estanteId" to shelfId,
                "leituraSituacao" to filter.wire,
                "limit" to limit,
                "page" to page,
                "livroPesquisa" to search?.takeIf { it.isNotBlank() },
            ),
            Page.serializer(Reading.serializer()),
        )

    suspend fun facets(profileId: String, shelfId: String): ShelfFacets =
        client.query("estante.filtros", input("perfilId" to profileId, "estanteIds" to listOf(shelfId)), ShelfFacets.serializer())

    suspend fun save(shelf: ShelfInput) {
        client.mutation(
            "estante.save",
            input(
                "id" to shelf.id,
                "nome" to shelf.name.trim(),
                "descricao" to shelf.description.trim(),
                "visibilidade" to shelf.visibility,
                "corBorda" to shelf.color,
            ),
        )
        changes.bump()
    }

    suspend fun remove(shelfId: String) {
        client.mutation("estante.removerEstante", input("estanteId" to shelfId))
        changes.bump()
    }

    suspend fun pin(shelfId: String) {
        client.mutation("estante.fixar", input("estanteId" to shelfId))
        changes.bump()
    }

    suspend fun duplicate(shelfId: String) {
        client.mutation("estante.duplicarEstante", input("estanteId" to shelfId))
        changes.bump()
    }

    suspend fun removeDuplicates(shelfId: String) {
        client.mutation("estante.removerLivrosDuplicados", input("estanteId" to shelfId))
        changes.bump()
    }

    suspend fun order(shelfId: String, order: ShelfOrder) {
        client.mutation("estante.ordenarEstante", input("estanteId" to shelfId, "tipo" to order.wire))
        changes.bump()
    }

    suspend fun addBook(shelfId: String, editionId: String) {
        client.mutation("estante.adicionarLivro", input("estanteId" to shelfId, "edicaoId" to editionId, "indice" to 0))
        changes.bump()
    }

    suspend fun removeBook(readingId: String) {
        client.mutation("estante.removerLivro", input("desafioId" to readingId))
        changes.bump()
    }

    suspend fun moveBook(readingId: String, shelfId: String) {
        client.mutation("estante.moverLivro", input("desafioId" to readingId, "estanteId" to shelfId, "indice" to 0))
        changes.bump()
    }

    suspend fun randomBook(shelfId: String, unreadOnly: Boolean): Reading? {
        val element = client.mutation("estante.sorteiaLivro", input("estanteId" to shelfId, "apenasNaoLidos" to unreadOnly))
        return runCatching {
            com.archieapps.maratona.core.net.MaratonaJson.decodeFromJsonElement(Reading.serializer(), element)
        }.getOrNull()
    }

    suspend fun collections(profileId: String): List<Collection> =
        client.query("profile.colecoes", input("perfilId" to profileId), ListSerializer(Collection.serializer()))

    suspend fun collection(id: String): Collection = client.query("colecao.get", input("id" to id), Collection.serializer())

    suspend fun collectionShelves(id: String): List<Shelf> =
        client.query("colecao.estantes", input("id" to id), ListSerializer(Shelf.serializer()))

    suspend fun collectionsOfShelf(shelfId: String): List<Collection> =
        client.query("colecao.listagemContem", input("estanteId" to shelfId), ListSerializer(Collection.serializer()))

    suspend fun shelvesOfCollection(collectionId: String): List<com.archieapps.maratona.core.model.ShelfMembership> =
        client.query(
            "colecao.estantesContem",
            input("colecaoId" to collectionId),
            ListSerializer(com.archieapps.maratona.core.model.ShelfMembership.serializer()),
        )

    suspend fun saveCollection(collection: CollectionInput) {
        client.mutation(
            "colecao.salvar",
            input(
                "id" to collection.id,
                "nome" to collection.name.trim(),
                "descricao" to collection.description.trim(),
                "visibilidade" to collection.visibility,
                "ocultaEstantesAba" to collection.hideShelvesTab,
                "ocultaEstantesFiltros" to collection.hideShelvesFilters,
            ),
        )
        changes.bump()
    }

    suspend fun removeCollection(id: String) {
        client.mutation("colecao.remover", input("id" to id))
        changes.bump()
    }

    suspend fun linkShelves(collectionId: String, shelfIds: List<String>) {
        client.mutation("colecao.vincularEstantes", input("colecaoId" to collectionId, "estanteIds" to shelfIds))
        changes.bump()
    }
}
