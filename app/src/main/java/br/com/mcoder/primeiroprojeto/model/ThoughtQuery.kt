package br.com.mcoder.primeiroprojeto.model

import java.time.LocalDate

/** Filtros da lista de registros: texto, emoção e período. */
data class ThoughtQuery(
    /** Texto digitado na busca. Vazio mostra tudo. */
    val searchTerm: String = "",
    /** Emoção escolhida no filtro. O padrão é todas. */
    val emotion: String = ALL_EMOTIONS,
    /** Primeiro dia do período. Vazio não limita o início. */
    val dateFrom: LocalDate? = null,
    /** Último dia do período. Vazio não limita o fim. */
    val dateTo: LocalDate? = null
) {
    companion object {
        /** Texto do filtro que significa "não filtrar por emoção". */
        const val ALL_EMOTIONS = "Todas as emoções"
    }
}
