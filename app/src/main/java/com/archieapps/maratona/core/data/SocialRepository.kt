package com.archieapps.maratona.core.data

import com.archieapps.maratona.core.model.Activity
import com.archieapps.maratona.core.model.Comment
import com.archieapps.maratona.core.model.CommentPage
import com.archieapps.maratona.core.model.CommentPreview
import com.archieapps.maratona.core.model.Conversation
import com.archieapps.maratona.core.model.CursorPage
import com.archieapps.maratona.core.model.FollowEntry
import com.archieapps.maratona.core.model.FollowStatus
import com.archieapps.maratona.core.model.Page
import com.archieapps.maratona.core.model.ProfileLookup
import com.archieapps.maratona.core.model.Whisper
import com.archieapps.maratona.core.model.parseConversations
import com.archieapps.maratona.core.model.parseWhispers
import com.archieapps.maratona.core.net.TrpcClient
import com.archieapps.maratona.core.net.input
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull

enum class FeedScope(val wire: String, val label: String) {
    All("", "Todos"),
    Mutual("mutuo", "Mútuos"),
    Mine("eu", "Eu"),
}

class SocialRepository(private val client: TrpcClient, private val changes: DataChanges) {
    suspend fun feed(scope: FeedScope, cursor: String?, lovedOnly: Boolean = false): CursorPage<Activity> =
        client.query(
            "social.feed",
            input("conexao" to scope.wire, "cursor" to cursor, "amei" to lovedOnly.takeIf { it }),
            CursorPage.serializer(Activity.serializer()),
        )

    suspend fun activity(id: String): Activity =
        client.query("social.atividade", input("atividadeId" to id), Activity.serializer())

    suspend fun commentPreview(activityId: String): List<Comment> =
        client.query("social.previaComentarios", input("atividadeId" to activityId), CommentPreview.serializer()).recentes

    suspend fun comments(activityId: String): List<Comment> =
        client.query("social.comentarios", input("atividadeId" to activityId), CommentPage.serializer()).results

    suspend fun comment(activityId: String, content: String, replyTo: String?) {
        client.mutation(
            "social.comentar",
            input("atividadeId" to activityId, "conteudo" to content.trim(), "respostaDeId" to replyTo),
        )
        changes.bump()
    }

    suspend fun editComment(commentId: String, content: String) {
        client.mutation("social.editarComentario", input("comentarioId" to commentId, "conteudo" to content.trim()))
        changes.bump()
    }

    suspend fun removeComment(commentId: String) {
        client.mutation("social.removerComentario", input("comentarioId" to commentId))
        changes.bump()
    }

    suspend fun hideComment(commentId: String) {
        client.mutation("social.ocultarComentario", input("comentarioId" to commentId))
        changes.bump()
    }

    suspend fun love(activityId: String, loved: Boolean) {
        client.mutation("social.amei", input("atividadeId" to activityId, "marcado" to loved))
    }

    suspend fun removeActivity(activityId: String) {
        client.mutation("social.removerAtividade", input("atividadeId" to activityId))
        changes.bump()
    }

    suspend fun profileByHandle(handle: String): ProfileLookup =
        client.query("social.perfilPorHandle", input("handle" to handle.removePrefix("@")), ProfileLookup.serializer())

    suspend fun followStatus(profileId: String): FollowStatus =
        client.query("social.seguindo", input("perfilId" to profileId), FollowStatus.serializer())

    suspend fun follow(profileId: String) {
        client.mutation("social.seguir", input("perfilId" to profileId))
        changes.bump()
    }

    suspend fun unfollow(profileId: String) {
        client.mutation("social.removerSeguir", input("perfilId" to profileId))
        changes.bump()
    }

    suspend fun removeFollower(relationId: String) {
        client.mutation("social.removerSeguidor", input("relacaoId" to relationId))
        changes.bump()
    }

    suspend fun following(profileId: String, page: Int = 0): Page<FollowEntry> =
        client.query("social.seguindoListagem", input("perfilId" to profileId, "page" to page), Page.serializer(FollowEntry.serializer()))

    suspend fun followers(page: Int = 0): Page<FollowEntry> =
        client.query("social.seguidoresRecentes", input("page" to page), Page.serializer(FollowEntry.serializer()))

    suspend fun conversations(cursor: String? = null, name: String? = null): Pair<List<Conversation>, String?> =
        parseConversations(client.query("social.conversas", input("cursor" to cursor, "nome" to name?.takeIf { it.isNotBlank() })))

    suspend fun whispers(conversationId: String, myProfileId: String?, cursor: String? = null): Pair<List<Whisper>, String?> =
        parseWhispers(client.query("social.sussurros", input("conversaId" to conversationId, "cursor" to cursor)), myProfileId)

    suspend fun pendingWhispers(): Int {
        val element = client.query("social.sussurrosPendentes")
        return (element as? JsonArray)?.size ?: (element as? JsonPrimitive)?.intOrNull ?: 0
    }

    suspend fun whisper(activityId: String, profileId: String, content: String) {
        client.mutation(
            "social.enviarSussurro",
            input("atividadeId" to activityId, "perfilId" to profileId, "conteudo" to content.trim()),
        )
        changes.bump()
    }

    suspend fun markWhispersRead() {
        client.mutation("social.marcarSussurrosLidos")
        changes.bump()
    }

    suspend fun hasNewComments(): Boolean =
        (client.query("social.haNovosComentarios") as? JsonPrimitive)?.booleanOrNull ?: false
}
