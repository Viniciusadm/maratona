package com.archieapps.maratona.core.data

import com.archieapps.maratona.core.model.ChallengeProgress
import com.archieapps.maratona.core.model.EventDetail
import com.archieapps.maratona.core.model.EventListItem
import com.archieapps.maratona.core.model.Page
import com.archieapps.maratona.core.model.Participant
import com.archieapps.maratona.core.model.Participation
import com.archieapps.maratona.core.model.Reading
import com.archieapps.maratona.core.net.TrpcClient
import com.archieapps.maratona.core.net.input
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer

enum class EventKind { Marathon, GroupRead }

@Serializable
data class MyMarathon(
    val id: String? = null,
    val situacao: String? = null,
    val maratona: EventListItem? = null,
)

@Serializable
data class MyGroupRead(
    val id: String? = null,
    val situacao: String? = null,
    val desafio: Reading? = null,
    val lc: EventListItem? = null,
)

data class GroupReadInput(
    val id: String?,
    val slug: String,
    val title: String,
    val description: String,
    val editionId: String,
    val start: String,
    val end: String,
    val discussion: String?,
    val password: String?,
)

class EventRepository(private val client: TrpcClient, private val changes: DataChanges) {
    suspend fun marathons(page: Int, title: String? = null, finished: Boolean = false): Page<EventListItem> =
        client.query(
            "maratona.listagem",
            input("page" to page, "titulo" to title?.takeIf { it.isNotBlank() }, "incluiFinalizadas" to finished.takeIf { it }),
            Page.serializer(EventListItem.serializer()),
        )

    suspend fun groupReads(page: Int, title: String? = null, finished: Boolean = false): Page<EventListItem> =
        client.query(
            "leituraColetiva.listagem",
            input(
                "page" to page,
                "titulo" to title?.takeIf { it.isNotBlank() },
                "incluiFinalizadas" to finished.takeIf { it },
                "apenasGrupoConfiavel" to if (title.isNullOrBlank()) null else false,
            ),
            Page.serializer(EventListItem.serializer()),
        )

    suspend fun myMarathons(profileId: String, page: Int = 0): Page<MyMarathon> =
        client.query("profile.maratonas", input("perfilId" to profileId, "page" to page), Page.serializer(MyMarathon.serializer()))

    suspend fun myGroupReads(profileId: String, page: Int = 0): Page<MyGroupRead> =
        client.query("profile.lcs", input("perfilId" to profileId, "page" to page), Page.serializer(MyGroupRead.serializer()))

    suspend fun marathon(slug: String): EventDetail =
        client.query("maratona.get", input("identificador" to slug), EventDetail.serializer())

    suspend fun groupRead(slug: String): EventDetail =
        client.query("leituraColetiva.get", input("identificador" to slug), EventDetail.serializer())

    suspend fun challenges(marathonId: String): List<ChallengeProgress> =
        client.query("maratona.desafios", input("maratonaId" to marathonId), ListSerializer(ChallengeProgress.serializer()))

    suspend fun participants(groupReadId: String, page: Int = 0): Page<Participant> =
        client.query(
            "leituraColetiva.participantes",
            input("lcId" to groupReadId, "apenasConcluidos" to false, "page" to page, "limit" to 10),
            Page.serializer(Participant.serializer()),
        )

    suspend fun join(kind: EventKind, slug: String, password: String?) {
        val procedure = if (kind == EventKind.Marathon) "maratona.participar" else "leituraColetiva.participar"
        client.mutation(
            procedure,
            input("identificador" to slug, "situacao" to "participando", "senha" to password?.takeIf { it.isNotBlank() }),
        )
        changes.bump()
    }

    suspend fun leaveMarathon(slug: String) {
        client.mutation("maratona.participar", input("identificador" to slug, "situacao" to "saiu"))
        changes.bump()
    }

    suspend fun leaveGroupRead(participation: Participation) {
        val id = participation.id ?: return
        client.mutation("leituraColetiva.sair", input("participacaoId" to id))
        changes.bump()
    }

    suspend fun linkReading(readingId: String, challengeId: String) {
        client.mutation("desafio.trocarDesafio", input("desafioId" to readingId, "maratonaDesafioId" to challengeId))
        changes.bump()
    }

    suspend fun addBookToChallenge(shelfId: String, challengeId: String, editionId: String) {
        client.mutation(
            "estante.adicionarLivro",
            input("estanteId" to shelfId, "maratonaDesafioId" to challengeId, "edicaoId" to editionId, "indice" to 0),
        )
        changes.bump()
    }

    suspend fun checkChallenge(marathonId: String, challengeId: String, done: Boolean, link: String? = null) {
        client.mutation(
            "maratona.salvarDesafio",
            input("maratonaId" to marathonId, "maratonaDesafioId" to challengeId, "completo" to done, "link" to link),
        )
        changes.bump()
    }

    suspend fun saveGroupRead(lc: GroupReadInput) {
        client.mutation(
            "leituraColetiva.salvar",
            input(
                "id" to lc.id,
                "identificador" to lc.slug.trim(),
                "titulo" to lc.title.trim(),
                "descricao" to lc.description.trim(),
                "possuiSenha" to !lc.password.isNullOrBlank(),
                "senhaParticipar" to lc.password.orEmpty().trim(),
                "senhaLink" to "",
                "discussaoLink" to lc.discussion.orEmpty().trim(),
                "redeSocialLink" to "",
                "edicaoId" to lc.editionId,
                "periodo" to mapOf("diaInicio" to lc.start, "diaFim" to lc.end),
                "diaDiscussao" to lc.end,
            ),
            dates = listOf("periodo.diaInicio", "periodo.diaFim", "diaDiscussao"),
        )
        changes.bump()
    }

    suspend fun cancelGroupRead(id: String) {
        client.mutation("leituraColetiva.cancelar", input("lcId" to id))
        changes.bump()
    }

    suspend fun cancelMarathon(id: String) {
        client.mutation("maratona.cancelar", input("maratonaId" to id))
        changes.bump()
    }

    suspend fun slugAvailable(slug: String): Boolean {
        val element = client.query("maratona.identificadorCheck", input("identificador" to slug))
        val text = element.toString()
        return text == "true" || text.contains("\"disponivel\":true")
    }
}
