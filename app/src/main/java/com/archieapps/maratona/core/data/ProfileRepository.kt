package com.archieapps.maratona.core.data

import com.archieapps.maratona.core.model.Diary
import com.archieapps.maratona.core.model.DiaryDay
import com.archieapps.maratona.core.model.Mission
import com.archieapps.maratona.core.model.PetAlbum
import com.archieapps.maratona.core.model.Profile
import com.archieapps.maratona.core.model.ProfileStats
import com.archieapps.maratona.core.net.TrpcClient
import com.archieapps.maratona.core.net.input
import com.archieapps.maratona.core.net.inputWithNulls
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

@Serializable
data class Integration(val escopo: String = "", val nome: String? = null, val identificador: String? = null)

@Serializable
data class PrivacySummary(
    val totalEstantes: Int = 0,
    val totalColecoes: Int = 0,
    val totalHistoricos: Int = 0,
)

data class ProfileInput(
    val displayName: String,
    val handle: String,
    val pronouns: List<String>,
    val about: String,
    val links: List<String>,
    val color: String,
)

data class TaskInput(
    val id: String?,
    val diaryId: String,
    val description: String,
    val categoryId: String,
    val readingId: String?,
    val withProgress: Boolean,
)

class ProfileRepository(private val client: TrpcClient, private val changes: DataChanges) {
    suspend fun complete(profileId: String): Profile =
        client.query("profile.perfilCompleto", input("perfilId" to profileId), Profile.serializer())

    suspend fun stats(profileId: String): ProfileStats =
        client.query("profile.stats", input("perfilId" to profileId), ProfileStats.serializer())

    suspend fun privacy(): PrivacySummary = client.query("profile.privacidadeResumo", null, PrivacySummary.serializer())

    suspend fun save(profile: ProfileInput) {
        client.mutation(
            "profile.salvarPerfil",
            input(
                "displayName" to profile.displayName.trim(),
                "handle" to profile.handle.trim().removePrefix("@").lowercase(),
                "pronomes" to profile.pronouns,
                "sobre" to profile.about.trim(),
                "links" to profile.links.filter { it.isNotBlank() }.map { mapOf("url" to it.trim()) },
                "corDestaque" to profile.color,
            ),
        )
        changes.bump()
    }

    suspend fun handleAvailable(handle: String): Boolean {
        val element = client.query("profile.validaHandle", input("handle" to handle.removePrefix("@")))
        return when (element) {
            is JsonPrimitive -> element.contentOrNull == "true"
            is JsonObject -> element.toString().contains("true")
            else -> false
        }
    }

    suspend fun integrations(): List<Integration> =
        client.query("userIntegracao.integracoes", null, ListSerializer(Integration.serializer()))

    suspend fun removeIntegration(scope: String) {
        client.mutation("userIntegracao.removerIntegracao", input("escopo" to scope))
        changes.bump()
    }

    suspend fun diary(day: String): Diary = client.query("diario.get", input("dia" to day), Diary.serializer())

    suspend fun diaryYear(year: Int): List<DiaryDay> =
        client.query("diario.resumoDiario", input("ano" to year), ListSerializer(DiaryDay.serializer()))

    suspend fun saveDiary(id: String, emotionId: Int?, comment: String) {
        client.mutation(
            "diario.salvarDiario",
            inputWithNulls("id" to id, "emocaoId" to emotionId?.toString(), "comentario" to comment.trim()),
        )
        changes.bump()
    }

    suspend fun saveTask(task: TaskInput) {
        client.mutation(
            "diario.salvarTarefa",
            input(
                "id" to task.id,
                "diarioId" to task.diaryId,
                "descricao" to task.description.trim(),
                "categoriaId" to task.categoryId,
                "leituraId" to task.readingId,
                "progresso" to task.withProgress,
            ),
        )
        changes.bump()
    }

    suspend fun updateTask(id: String, done: Boolean?, percent: Int? = null) {
        client.mutation("diario.atualizarTarefa", input("id" to id, "concluido" to done, "porcentagem" to percent))
        changes.bump()
    }

    suspend fun removeTask(id: String) {
        client.mutation("diario.removerTarefa", input("tarefaId" to id))
        changes.bump()
    }

    suspend fun copyTasks(diaryId: String, fromDiaryId: String) {
        client.mutation("diario.copiarTarefas", input("diarioId" to diaryId, "copiarDiarioId" to fromDiaryId, "modo" to "todas"))
        changes.bump()
    }

    suspend fun diariesWithTasks(): List<Diary> =
        client.query("diario.listagemComTarefas", null, ListSerializer(Diary.serializer()))

    suspend fun missions(): List<Mission> {
        val element = client.query("foca.listagemMissoes")
        val items = element as? JsonArray ?: return emptyList()
        return items.mapNotNull {
            runCatching { com.archieapps.maratona.core.net.MaratonaJson.decodeFromJsonElement(Mission.serializer(), it) }.getOrNull()
        }
    }

    suspend fun pets(): PetAlbum = client.query("bichinho.listagem", null, PetAlbum.serializer())

    suspend fun selectPet(slug: String) {
        client.mutation("bichinho.selecionar", input("identificador" to slug))
        changes.bump()
    }
}
