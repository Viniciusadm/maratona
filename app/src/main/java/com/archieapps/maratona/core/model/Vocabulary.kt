package com.archieapps.maratona.core.model

data class Rating(val code: Int, val label: String, val verb: String, val emoji: String, val color: Long)

object Ratings {
    val all = listOf(
        Rating(0, "Favoritado", "Favoritei", "❤️", 0xFFFB7185),
        Rating(5, "Adorei", "Adorei", "✨", 0xFF10B981),
        Rating(1, "Gostei", "Gostei de", "☺️", 0xFFA3E635),
        Rating(4, "Neutro", "Achei neutro", "🟰", 0xFFFB923C),
        Rating(2, "Não foi pra mim", "Não foi pra mim", "☹️", 0xFF6366F1),
        Rating(3, "Geladeira", "Deixei na geladeira", "❄️", 0xFF60A5FA),
        Rating(6, "Abandonei", "Abandonei", "🍃", 0xFF9CA3AF),
    )

    fun of(code: Int?): Rating? = all.firstOrNull { it.code == code }
}

data class Emotion(val id: Int, val name: String, val group: String, val color: Long)

object Emotions {
    private val colors = mapOf(
        "verde" to 0xFF65A30DL,
        "amarelo" to 0xFFEAB308L,
        "laranja" to 0xFFEA580CL,
        "vermelho" to 0xFFE11D48L,
        "azul" to 0xFF2563EBL,
        "roxo" to 0xFF7C3AEDL,
        "marrom" to 0xFF525252L,
    )

    private fun e(id: Int, name: String, group: String) = Emotion(id, name, group, colors.getValue(group))

    val all = listOf(
        e(0, "curioso", "verde"), e(1, "inspirado", "verde"), e(2, "pensativo", "verde"), e(3, "relaxado", "verde"),
        e(20, "comovido", "verde"), e(38, "nostálgico", "verde"), e(40, "agraciado", "verde"),
        e(33, "afetuoso", "amarelo"), e(17, "surpreso", "amarelo"), e(21, "apaixonado", "amarelo"),
        e(22, "divertido", "amarelo"), e(4, "alegre", "amarelo"), e(34, "cômico", "amarelo"),
        e(18, "surtado", "laranja"), e(11, "ansioso", "laranja"), e(23, "aflito", "laranja"), e(35, "tenso", "laranja"),
        e(12, "distraído", "laranja"), e(13, "confuso", "laranja"), e(36, "desconfiado", "laranja"),
        e(41, "irritado", "vermelho"), e(6, "raivoso", "vermelho"), e(30, "indignado", "vermelho"),
        e(7, "amedrontado", "vermelho"), e(24, "vulnerável", "vermelho"), e(10, "envergonhado", "vermelho"),
        e(14, "frustrado", "azul"), e(5, "triste", "azul"), e(37, "melancólico", "azul"), e(15, "cansado", "azul"),
        e(8, "entediado", "azul"),
        e(25, "conectado", "roxo"), e(26, "focado", "roxo"), e(19, "intenso", "roxo"), e(42, "empolgado", "roxo"),
        e(27, "excitado", "roxo"), e(31, "eufórico", "roxo"),
        e(28, "chocado", "marrom"), e(29, "horrorizado", "marrom"), e(9, "enojado", "marrom"), e(43, "devastado", "marrom"),
        e(39, "rançoso", "marrom"), e(16, "indiferente", "marrom"), e(32, "apático", "marrom"),
    )

    private val byId = all.associateBy { it.id }

    fun of(id: Int): Emotion? = byId[id]

    fun names(ids: List<Int>): String = ids.mapNotNull { byId[it]?.name }.joinToString(", ")
}

object ActivityKinds {
    fun label(kind: String?): String = when (kind) {
        "leitura_atual" -> "está lendo"
        "criar_atualizacao" -> "atualizou a leitura"
        "criar_avaliacao" -> "avaliou"
        "estante_destaque" -> "destacou uma estante"
        "estante_movimentada" -> "mexeu na estante"
        "colecao_movimentada" -> "mexeu na coleção"
        "participar_lc" -> "entrou numa leitura coletiva"
        "participar_maratona" -> "entrou numa maratona"
        "desbloquear_bichinho" -> "desbloqueou um bichinho"
        "musica_atual" -> "está ouvindo"
        "aniversario_conta" -> "faz aniversário de conta"
        "assinou_clube" -> "assinou um clube"
        "seguiu_clube" -> "seguiu um clube"
        else -> "publicou"
    }
}
