package com.archieapps.maratona.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class ReadingMode(val code: Int, val label: String) {
    Pages(0, "Páginas"),
    Percent(1, "Porcentagem"),
    Duration(2, "Duração"),
    ;

    companion object {
        fun of(code: Int?): ReadingMode = entries.firstOrNull { it.code == code } ?: Pages
    }
}

enum class Visibility(val wire: String, val label: String) {
    Public("publico", "Pública"),
    Mutual("mutuo", "Mútuos"),
    Secret("secreto", "Secreta"),
    ;

    companion object {
        fun of(wire: String?): Visibility = entries.firstOrNull { it.wire == wire } ?: Public
    }
}

@Serializable
data class Person(
    val nomePublico: String? = null,
    val imagem: String? = null,
    val link: String? = null,
    val pronome: String? = null,
    val assinante: Boolean = false,
    val handle: String? = null,
    val perfilId: String? = null,
    val id: String? = null,
    val banner: String? = null,
    val sobre: String? = null,
    val corDestaque: String? = null,
    val links: List<String> = emptyList(),
    val self: Boolean = false,
) {
    val profileId: String?
        get() = perfilId ?: id

    val name: String
        get() = nomePublico?.takeIf { it.isNotBlank() } ?: handle?.let { "@$it" } ?: "Leitor"

    val initials: String
        get() = name.split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1).uppercase() }
}

@Serializable
data class Contributor(val id: String? = null, val nome: String = "", val funcao: String? = null, val tipo: String? = null)

@Serializable
data class Classification(
    val id: String = "",
    val codigo: String? = null,
    val titulo: String? = null,
    val principal: Boolean = false,
    val quantidade: Int? = null,
)

@Serializable
data class Edition(
    val id: String = "",
    val titulo: String = "",
    val subtitulo: String? = null,
    val autor: String? = null,
    val serie: String? = null,
    val volume: Double? = null,
    val formato: String? = null,
    val idioma: String? = null,
    val pais: String? = null,
    val numeroPaginas: Int? = null,
    val tempoDuracao: Int? = null,
    val publicadoAt: String? = null,
    val capa: String? = null,
    val originalId: String? = null,
    val isbn13: String? = null,
    val isbn10: String? = null,
    val asin: String? = null,
    val sinopse: String? = null,
    val aviso: String? = null,
    val editoras: List<Contributor> = emptyList(),
    val autores: List<Contributor> = emptyList(),
    val classificacoes: List<Classification> = emptyList(),
) {
    val cover: String?
        get() = maratonaCover(capa)

    val authorLine: String
        get() = autor?.takeIf { it.isNotBlank() } ?: autores.joinToString(", ") { it.nome }

    val formatLabel: String?
        get() = formatLabel(formato)
}

fun formatLabel(raw: String?): String? = when (raw) {
    "fisico" -> "Físico"
    "ebook" -> "E-book"
    "audiobook" -> "Audiolivro"
    null, "" -> null
    else -> raw.replaceFirstChar { it.uppercase() }
}

@Serializable
data class ChallengeRef(
    val id: String = "",
    val categoria: String? = null,
    val tipo: String? = null,
    val descricao: String? = null,
    val maratonaId: String? = null,
)

@Serializable
data class Reading(
    val id: String = "",
    val completo: Boolean = false,
    val lidas: Double = 0.0,
    val numPaginas: Int? = null,
    val tempoDuracao: Int? = null,
    val modoLeitura: Int = 0,
    val indice: Int? = null,
    val avaliacaoTipo: Int? = null,
    val avaliacaoComentario: String? = null,
    val avaliadoAt: String? = null,
    val updatedAt: String? = null,
    val historicoAt: String? = null,
    val userEquipeId: String? = null,
    val userEstanteId: String? = null,
    val desafioId: String? = null,
    val edicaoId: String? = null,
    val desafio: ChallengeRef? = null,
    val edicao: Edition? = null,
    val visibilidade: String? = null,
    val pausadoAt: String? = null,
    val self: Boolean = false,
) {
    val mode: ReadingMode
        get() = ReadingMode.of(modoLeitura)

    val total: Int?
        get() = when (mode) {
            ReadingMode.Pages -> (numPaginas ?: edicao?.numeroPaginas)?.takeIf { it > 0 }
            ReadingMode.Percent -> 100
            ReadingMode.Duration -> (tempoDuracao ?: edicao?.tempoDuracao)?.takeIf { it > 0 }
        }

    val fraction: Float
        get() {
            if (completo) return 1f
            val base = total ?: return 0f
            return (lidas / base).toFloat().coerceIn(0f, 1f)
        }

    val percent: Int
        get() = (fraction * 100).toInt()

    val summary: String
        get() {
            if (completo) return "Lido"
            val amount = lidas.toLong()
            return when (mode) {
                ReadingMode.Percent -> "$amount%"
                ReadingMode.Pages -> total?.let { "$amount de $it páginas · $percent%" } ?: "$amount páginas"
                ReadingMode.Duration -> total?.let { "${minutes(amount)} de ${minutes(it.toLong())} · $percent%" } ?: minutes(amount)
            }
        }

    val title: String
        get() = edicao?.titulo ?: "Livro"
}

fun minutes(value: Long): String {
    val h = value / 60
    val m = value % 60
    return when {
        h == 0L -> "$m min"
        m == 0L -> "${h}h"
        else -> "${h}h ${m}min"
    }
}

@Serializable
data class Shelf(
    val id: String = "",
    val nome: String = "",
    val indice: Int? = null,
    val fixado: Boolean = false,
    val descricao: String? = null,
    val corBorda: String? = null,
    val visibilidade: String? = null,
    val maratonaId: String? = null,
    val updatedAt: String? = null,
    val self: Boolean = false,
    val totalLidos: Int = 0,
    val totalLivros: Int = 0,
    val ordenacao: String? = null,
)

@Serializable
data class ShelfMembership(
    val id: String = "",
    val nome: String = "",
    val contem: Boolean = false,
    val desafioId: String? = null,
    val ocultada: Boolean = false,
    val maratonaId: String? = null,
    val isMaratona: Boolean = false,
) {
    val event: Boolean
        get() = isMaratona || maratonaId != null
}

@Serializable
data class Page<T>(
    val count: Int = 0,
    val countLidos: Int? = null,
    val countTotal: Int? = null,
    val hasPrevious: Boolean = false,
    val hasNext: Boolean = false,
    val nextCursor: String? = null,
    val results: List<T> = emptyList(),
)

@Serializable
data class CursorPage<T>(
    val results: List<T> = emptyList(),
    val nextCursor: String? = null,
)

@Serializable
data class HistoryEntry(
    val id: String = "",
    val self: Boolean = false,
    val comentario: String? = null,
    val emocoesId: List<Int> = emptyList(),
    val registradoAt: String? = null,
    val lidas: Double = 0.0,
    val numPaginas: Int? = null,
    val tempoDuracao: Int? = null,
    val modoLeitura: Int = 0,
    val tipo: String? = null,
    val completo: Boolean = false,
    val visibilidade: String? = null,
    val edicaoId: String? = null,
    val avaliacao: Int? = null,
    val gifId: String? = null,
    val userDesafio: Reading? = null,
    val userDesafioId: String? = null,
    val atividadeId: String? = null,
) {
    val mode: ReadingMode
        get() = ReadingMode.of(modoLeitura)

    val amount: String
        get() = when (mode) {
            ReadingMode.Pages -> numPaginas?.let { "${lidas.toLong()} de $it páginas" } ?: "${lidas.toLong()} páginas"
            ReadingMode.Percent -> "${lidas.toLong()}%"
            ReadingMode.Duration -> minutes(lidas.toLong())
        }

    val fraction: Float?
        get() = when {
            completo -> 1f
            mode == ReadingMode.Pages -> numPaginas?.takeIf { it > 0 }?.let { (lidas / it).toFloat().coerceIn(0f, 1f) }
            mode == ReadingMode.Percent -> (lidas / 100).toFloat().coerceIn(0f, 1f)
            else -> null
        }

    val kindLabel: String
        get() = when (tipo) {
            "avaliacao" -> "Avaliou"
            "pausa" -> "Pausou"
            else -> if (completo) "Terminou" else "Progresso"
        }
}

@Serializable
data class ReadingSpan(
    val edicaoId: String? = null,
    val inicioAt: String? = null,
    val fimAt: String? = null,
    val ultimoAt: String? = null,
    val inicioProgresso: Double? = null,
    val ultimoProgresso: Double? = null,
    val concluida: Boolean = false,
)

@Serializable
data class HistorySummary(
    val leituras: List<ReadingSpan> = emptyList(),
)

@Serializable
data class Pet(
    val nome: String = "",
    val identificador: String? = null,
    val categoria: String? = null,
)

@Serializable
data class PetState(
    val id: String = "",
    val experiencia: Int = 0,
    val nivel: Int = 1,
    val fixado: Boolean = false,
    val meta: Int = 0,
    val atual: Int = 0,
    val porcentagem: Int = 0,
    val bichinho: Pet? = null,
    val selecionado: Boolean = false,
)

@Serializable
data class Profile(
    val nomePublico: String? = null,
    val imagem: String? = null,
    val link: String? = null,
    val pronome: String? = null,
    val assinante: Boolean = false,
    val handle: String? = null,
    val perfilId: String? = null,
    val id: String? = null,
    val banner: String? = null,
    val corDestaque: String? = null,
    val links: List<String> = emptyList(),
    val sobre: String? = null,
    val spotifyLink: String? = null,
    val self: Boolean = false,
    val bichinho: PetState? = null,
    val ovinho: PetState? = null,
    val leitura: Reading? = null,
    val segue: Boolean? = null,
    val seguido: Boolean? = null,
    val mutuo: Boolean? = null,
) {
    val person: Person
        get() = Person(
            nomePublico = nomePublico,
            imagem = imagem,
            link = link,
            pronome = pronome,
            assinante = assinante,
            handle = handle,
            perfilId = perfilId ?: id,
            banner = banner,
            sobre = sobre,
            corDestaque = corDestaque,
            links = links,
            self = self,
        )
}

@Serializable
data class Me(
    val nomePublico: String? = null,
    val email: String? = null,
    val image: String? = null,
    val isEditor: Boolean = false,
    val perfil: Profile? = null,
    val connectedProviders: List<String> = emptyList(),
)

@Serializable
data class ProfileStats(
    val participacoes: Int = 0,
    val lcs: Int = 0,
    val maratonas: Int = 0,
    val estantes: Int = 0,
    val historicos: Int = 0,
    val salas: Int = 0,
    val colecoes: Int = 0,
)

@Serializable
data class Collection(
    val id: String = "",
    val nome: String = "",
    val descricao: String? = null,
    val visibilidade: String? = null,
    val fixado: Boolean = false,
    val indice: Int? = null,
    val totalEstantes: Int? = null,
    val totalLivros: Int? = null,
    val contem: Boolean = false,
    val corBorda: String? = null,
)

@Serializable
data class CatalogItem(
    @SerialName("edicao_id") val edicaoId: String = "",
    val titulo: String = "",
    val autor: String? = null,
    val capa: String? = null,
    val formato: String? = null,
    val idioma: String? = null,
    val pais: String? = null,
    val paginas: Int? = null,
    val minutos: Int? = null,
    @SerialName("publicado_at") val publicadoAt: String? = null,
    val editoras: List<Contributor> = emptyList(),
    val serie: String? = null,
) {
    val cover: String?
        get() = maratonaCover(capa)
}

@Serializable
data class CatalogResult(val total: Int = 0, val results: List<CatalogItem> = emptyList())

fun maratonaCover(raw: String?): String? {
    val url = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val absolute = when {
        url.startsWith("//") -> "https:$url"
        url.startsWith("/") -> "https://maratona.app$url"
        else -> url
    }
    return absolute
        .replace("https://maratona.s3.sa-east-1.amazonaws.com", "https://assets.maratona.app")
        .replace("https://edicoes.s3.sa-east-1.amazonaws.com", "https://cdn.maratona.app")
}
