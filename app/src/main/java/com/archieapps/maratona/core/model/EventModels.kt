package com.archieapps.maratona.core.model

import kotlinx.serialization.Serializable

@Serializable
data class EventListItem(
    val id: String? = null,
    val identificador: String = "",
    val titulo: String = "",
    val descricao: String? = null,
    val logoUrl: String? = null,
    val diaInicio: String? = null,
    val diaFim: String? = null,
    val diaDiscussao: String? = null,
    val possuiSenha: Boolean = false,
    val situacao: String? = null,
    val responsavel: Person? = null,
    val numDesafios: Int? = null,
    val numParticipantes: Int? = null,
    val participando: Boolean = false,
    val desafio: GroupReadChallenge? = null,
) {
    val logo: String?
        get() = maratonaCover(logoUrl)
}

@Serializable
data class GroupReadChallenge(
    val maratonaDesafioId: String? = null,
    val edicaoId: String? = null,
    val edicao: Edition? = null,
)

@Serializable
data class EventCategory(
    val id: String = "",
    val nome: String = "",
    val equipe: String? = null,
    val indice: Int? = null,
    val diario: Boolean = false,
)

@Serializable
data class EventChallenge(
    val id: String = "",
    val categoria: String? = null,
    val categoriaId: String? = null,
    val descricao: String? = null,
    val indice: Int? = null,
    val tipo: String? = null,
    val diario: Boolean = false,
    val numVinculos: Int? = null,
)

@Serializable
data class Participation(
    val id: String? = null,
    val situacao: String? = null,
    val desafio: Reading? = null,
)

@Serializable
data class EventDetail(
    val id: String = "",
    val self: Boolean = false,
    val tipo: String? = null,
    val logoUrl: String? = null,
    val corDestaque: String? = null,
    val possuiSenha: Boolean = false,
    val titulo: String = "",
    val descricao: String? = null,
    val participando: Boolean = false,
    val diaInicio: String? = null,
    val diaFim: String? = null,
    val diaDiscussao: String? = null,
    val identificador: String = "",
    val situacao: String? = null,
    val discussaoLink: String? = null,
    val redeSocialLink: String? = null,
    val numDesafios: Int? = null,
    val numParticipantes: Int? = null,
    val estanteId: String? = null,
    val partipacao: Participation? = null,
    val desafios: List<EventChallenge> = emptyList(),
    val categorias: List<EventCategory> = emptyList(),
    val desafio: GroupReadChallenge? = null,
    val responsavel: Person? = null,
) {
    val logo: String?
        get() = maratonaCover(logoUrl)
}

@Serializable
data class LinkedReading(
    val id: String? = null,
    val desafioId: String? = null,
    val edicao: Edition? = null,
    val completo: Boolean = false,
    val diaMarcado: String? = null,
    val link: String? = null,
)

@Serializable
data class ChallengeProgress(
    val maratonaDesafioId: String = "",
    val categoria: String? = null,
    val categoriaId: String? = null,
    val descricao: String? = null,
    val diario: Boolean = false,
    val indice: Int? = null,
    val tipo: String? = null,
    val concluido: Boolean = false,
    val vinculados: List<LinkedReading> = emptyList(),
)

@Serializable
data class Participant(
    val participante: Person? = null,
    val livro: Reading? = null,
)

data class TaskCategory(val id: String, val name: String, val color: Long)

object TaskCategories {
    const val READING = "cld2j1a6k000qmf08n0tpp72d"

    val all = listOf(
        TaskCategory(READING, "Leitura", 0xFF38A169),
        TaskCategory("cld2j6061000xmf085qrd0yey", "Estudo", 0xFF00B5D8),
        TaskCategory("cldjo0bp40001me082a958ng5", "Trabalho", 0xFF3182CE),
        TaskCategory("cldanltrw001cmn08ky3dgv2l", "Bem-estar", 0xFFD53F8C),
        TaskCategory("cldu8lg2w0006mm08zjt6qag6", "Outros", 0xFF805AD5),
    )

    fun of(id: String?): TaskCategory = all.firstOrNull { it.id == id } ?: all.last()
}

@Serializable
data class DiaryTask(
    val id: String = "",
    val descricao: String = "",
    val categoriaId: String? = null,
    val indice: Int? = null,
    val concluido: Boolean = false,
    val porcentagem: Int? = null,
    val progresso: Boolean = false,
    val progressoMaximo: Int? = null,
    val leituraId: String? = null,
    val leitura: Reading? = null,
)

@Serializable
data class Diary(
    val id: String = "",
    val emocaoId: String? = null,
    val dia: String? = null,
    val comentario: String? = null,
    val tarefas: List<DiaryTask> = emptyList(),
)

@Serializable
data class DiaryDay(val dia: String? = null, val emocaoId: String? = null)

@Serializable
data class Mission(
    val id: String? = null,
    val titulo: String? = null,
    val descricao: String? = null,
    val concluida: Boolean = false,
    val progresso: Int? = null,
    val meta: Int? = null,
)

@Serializable
data class PetAlbum(
    val ovinhos: List<PetState> = emptyList(),
    val geral: List<PetState> = emptyList(),
    val halloween: List<PetState> = emptyList(),
    val natal: List<PetState> = emptyList(),
    val junino: List<PetState> = emptyList(),
    val regional: List<PetState> = emptyList(),
    val oriental: List<PetState> = emptyList(),
    val ocidental: List<PetState> = emptyList(),
) {
    val groups: List<Pair<String, List<PetState>>>
        get() = listOf(
            "Ovinhos" to ovinhos,
            "Gerais" to geral,
            "Natal" to natal,
            "Halloween" to halloween,
            "Juninos" to junino,
            "Regionais" to regional,
            "Orientais" to oriental,
            "Ocidentais" to ocidental,
        ).filter { it.second.isNotEmpty() }
}

val ShelfColors = listOf(
    "rgba(84,57,136,1)", "#f43f5e", "#ec4899", "#d946ef", "#8b5cf6", "#6366f1", "#3b82f6",
    "#06b6d4", "#14b8a6", "#22c55e", "#84cc16", "#f59e0b", "#f97316",
)
