package com.archieapps.maratona.core.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull

@Serializable
data class EventSummary(
    val id: String? = null,
    val identificador: String? = null,
    val titulo: String? = null,
    val logoUrl: String? = null,
)

@Serializable
data class Activity(
    val id: String = "",
    val visibilidade: String? = null,
    val totalAmei: Int = 0,
    val amei: Boolean = false,
    val createdAt: String? = null,
    val self: Boolean = false,
    val mutuo: Boolean = false,
    val tipo: String? = null,
    val responsavel: Person? = null,
    val estante: Shelf? = null,
    val bichinho: PetState? = null,
    val historico: HistoryEntry? = null,
    val colecao: Collection? = null,
    val link: String? = null,
    val maratona: EventSummary? = null,
    val edicao: Edition? = null,
    val comentariosVisibilidade: String? = null,
    val podeVerComentarios: Boolean = false,
    val podeComentar: Boolean = false,
    val totalComentarios: Int? = null,
) {
    val headline: String
        get() = ActivityKinds.label(tipo)

    val detail: String?
        get() = when (tipo) {
            "estante_movimentada", "estante_destaque" -> estante?.nome
            "colecao_movimentada" -> colecao?.nome
            "participar_lc", "participar_maratona" -> maratona?.titulo
            "desbloquear_bichinho" -> bichinho?.bichinho?.nome
            "musica_atual" -> link
            else -> edicao?.titulo
        }
}

@Serializable
data class Comment(
    val id: String = "",
    val atividadeId: String? = null,
    val autor: Person? = null,
    val conteudo: String? = null,
    val createdAt: String? = null,
    val gifId: String? = null,
    val respostaDeId: String? = null,
    val self: Boolean = false,
    val respostas: List<Comment> = emptyList(),
)

@Serializable
data class CommentPage(val results: List<Comment> = emptyList(), val nextCursor: JsonElement? = null)

@Serializable
data class CommentPreview(val recentes: List<Comment> = emptyList())

@Serializable
data class ProfileLookup(
    val perfil: Person? = null,
    val self: Boolean = false,
    val seguindo: Boolean = false,
    val mutuo: Boolean = false,
    val seguido: Boolean = false,
    val privacidadeMaxima: Boolean = false,
)

@Serializable
data class FollowStatus(
    val seguindo: Boolean = false,
    val mutuo: Boolean = false,
    val seguido: Boolean = false,
    val relacaoSeguidorId: String? = null,
    val privacidadeMaxima: Boolean = false,
)

@Serializable
data class FollowEntry(
    val id: String? = null,
    val perfil: Person? = null,
    val mutuo: Boolean = false,
    val createdAt: String? = null,
)

data class Conversation(
    val id: String,
    val person: Person?,
    val lastMessage: String?,
    val updatedAt: String?,
    val unread: Int,
)

data class Whisper(
    val id: String,
    val content: String,
    val createdAt: String?,
    val mine: Boolean,
    val activityTitle: String?,
    val activityId: String?,
)

private fun JsonElement?.obj(): JsonObject? = this as? JsonObject

private fun JsonObject.text(vararg keys: String): String? =
    keys.firstNotNullOfOrNull { (this[it] as? JsonPrimitive)?.contentOrNull?.takeIf { v -> v.isNotBlank() } }

private fun JsonObject.number(vararg keys: String): Int? =
    keys.firstNotNullOfOrNull { (this[it] as? JsonPrimitive)?.intOrNull }

private fun JsonObject.flag(vararg keys: String): Boolean? =
    keys.firstNotNullOfOrNull { (this[it] as? JsonPrimitive)?.booleanOrNull }

private fun JsonObject.personIn(vararg keys: String): Person? {
    val found = keys.firstNotNullOfOrNull { this[it].obj() } ?: return null
    return runCatching { com.archieapps.maratona.core.net.MaratonaJson.decodeFromJsonElement(Person.serializer(), found) }.getOrNull()
}

fun parseConversations(element: JsonElement): Pair<List<Conversation>, String?> {
    val root = element.obj()
    val items = (root?.get("results") as? JsonArray) ?: (element as? JsonArray) ?: JsonArray(emptyList())
    val list = items.mapNotNull { item ->
        val o = item.obj() ?: return@mapNotNull null
        val last = o["ultimoSussurro"].obj() ?: o["ultimaMensagem"].obj() ?: o["ultimo"].obj()
        Conversation(
            id = o.text("id", "conversaId") ?: return@mapNotNull null,
            person = o.personIn("perfil", "outroPerfil", "participante", "outro", "responsavel"),
            lastMessage = last?.text("conteudo", "texto") ?: o.text("conteudo", "ultimaMensagem"),
            updatedAt = last?.text("createdAt") ?: o.text("updatedAt", "createdAt"),
            unread = o.number("naoLidos", "pendentes", "totalNaoLidos") ?: 0,
        )
    }
    return list to root?.text("nextCursor")
}

fun parseWhispers(element: JsonElement, myProfileId: String?): Pair<List<Whisper>, String?> {
    val root = element.obj()
    val items = (root?.get("results") as? JsonArray) ?: (element as? JsonArray) ?: JsonArray(emptyList())
    val list = items.mapNotNull { item ->
        val o = item.obj() ?: return@mapNotNull null
        val author = o.personIn("autor", "remetente", "perfil", "responsavel")
        val activity = o["atividade"].obj()
        Whisper(
            id = o.text("id") ?: return@mapNotNull null,
            content = o.text("conteudo", "texto").orEmpty(),
            createdAt = o.text("createdAt"),
            mine = o.flag("self", "meu", "enviado") ?: (author?.self == true || (myProfileId != null && author?.profileId == myProfileId)),
            activityTitle = activity?.get("edicao").obj()?.text("titulo") ?: activity?.text("tipo")?.let { ActivityKinds.label(it) },
            activityId = o.text("atividadeId") ?: activity?.text("id"),
        )
    }
    return list to root?.text("nextCursor")
}
