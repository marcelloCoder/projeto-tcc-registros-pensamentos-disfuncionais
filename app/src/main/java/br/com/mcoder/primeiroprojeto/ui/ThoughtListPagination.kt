package br.com.mcoder.primeiroprojeto.ui

import br.com.mcoder.primeiroprojeto.model.ThoughtQuery
import br.com.mcoder.primeiroprojeto.model.ThoughtRecord

/** Mostra os registros de poucos em poucos, com o botão "ver mais". */
class ThoughtListPagination(
    /** Quantos registros já podem aparecer. O mínimo é uma página. */
    initialLimit: Int = PAGE_SIZE
) {
    /** Quantidade visível agora. Só aumenta por [showMore] ou volta ao filtro mudar. */
    var visibleLimit: Int = initialLimit.coerceAtLeast(PAGE_SIZE)
        private set

    /** Filtro da última página. Serve para zerar a lista quando a busca muda. */
    private var previousQuery: ThoughtQuery? = null

    /** Total de registros que passaram no filtro. */
    private var totalCount = 0

    /** Recorta a lista filtrada até o limite visível. */
    fun page(filteredRecords: List<ThoughtRecord>, query: ThoughtQuery): Page {
        if (previousQuery != null && previousQuery != query) visibleLimit = PAGE_SIZE
        previousQuery = query
        totalCount = filteredRecords.size
        return Page(filteredRecords.take(visibleLimit), totalCount)
    }

    /** Aumenta o limite em mais uma página, se ainda houver registros escondidos. */
    fun showMore() {
        if (visibleLimit < totalCount) visibleLimit += PAGE_SIZE
    }

    /** Pedaço da lista que a tela deve desenhar. */
    data class Page(
        /** Registros visíveis nesta leva. */
        val records: List<ThoughtRecord>,
        /** Total que passou no filtro, visível ou não. */
        val totalCount: Int
    ) {
        /** Quantos registros ainda estão escondidos. */
        val remainingCount: Int get() = totalCount - records.size

        /** Verdadeiro se o botão "ver mais" deve aparecer. */
        val hasMore: Boolean get() = remainingCount > 0

        /** Quantos registros a próxima leva pode mostrar, no máximo uma página. */
        val nextCount: Int get() = remainingCount.coerceAtMost(PAGE_SIZE)
    }

    companion object {
        /** Registros por leva. */
        const val PAGE_SIZE = 5
    }
}
