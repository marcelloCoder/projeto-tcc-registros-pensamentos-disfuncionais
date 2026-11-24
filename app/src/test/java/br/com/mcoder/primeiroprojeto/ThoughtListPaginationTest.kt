package br.com.mcoder.primeiroprojeto

import br.com.mcoder.primeiroprojeto.model.ThoughtQuery
import br.com.mcoder.primeiroprojeto.model.ThoughtRecord
import br.com.mcoder.primeiroprojeto.ui.ThoughtListPagination
import br.com.mcoder.primeiroprojeto.util.ThoughtFilterEngine
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

/** Confere as levas de 5 registros e o botão de ver mais. */
class ThoughtListPaginationTest {
    /** Doze registros de exemplo, do 1 ao 12. */
    private val records = (1..12).map { index ->
        ThoughtRecord("record-$index", "user", "Situação $index", "Pensamento", "Alegria", index.toLong(), 0L, 0L)
    }

    /** Filtro vazio, que mostra tudo. */
    private val query = ThoughtQuery()

    /** A primeira leva mostra 5, na mesma ordem, e informa quantos faltam. */
    @Test fun initiallyShowsFiveInTheSameOrderAndReportsRemainingRecords() {
        // Primeira página.
        val page = ThoughtListPagination().page(records, query)
        assertEquals(records.take(5), page.records)
        assertEquals(12, page.totalCount)
        assertEquals(7, page.remainingCount)
        assertEquals(5, page.nextCount)
        assertTrue(page.hasMore)
    }

    /** Revela de 5 em 5 e a última leva pode ter menos. */
    @Test fun revealsFiveAtATimeAndHandlesPartialFinalPage() {
        // Controle que vai crescendo.
        val pagination = ThoughtListPagination()
        pagination.page(records, query)
        pagination.showMore()
        // Segunda leva, com 10 registros.
        val secondPage = pagination.page(records, query)
        assertEquals(records.take(10), secondPage.records)
        assertEquals(2, secondPage.nextCount)
        pagination.showMore()
        // Leva final, com os 12.
        val finalPage = pagination.page(records, query)
        assertEquals(records, finalPage.records)
        assertFalse(finalPage.hasMore)
        // Limite depois de mostrar tudo.
        val limit = pagination.visibleLimit
        pagination.showMore()
        assertEquals(limit, pagination.visibleLimit)
    }

    /** Lista vazia ou curta não oferece ver mais. */
    @Test fun shortAndEmptyListsDoNotOfferShowMore() {
        listOf(emptyList(), records.take(1), records.take(5)).forEach {
            // Página de uma lista que cabe inteira.
            val page = ThoughtListPagination().page(it, query)
            assertEquals(it, page.records)
            assertFalse(page.hasMore)
            assertEquals(0, page.remainingCount)
        }
    }

    /** Atualizar com o mesmo filtro mantém a lista já expandida. */
    @Test fun unchangedQueryKeepsExpandedListDuringRefresh() {
        // Controle que já mostrou 10.
        val pagination = ThoughtListPagination()
        pagination.page(records, query)
        pagination.showMore()
        assertEquals(10, pagination.page(records, query.copy()).records.size)
    }

    /** Mudar busca, emoção ou período volta a mostrar só 5. */
    @Test fun searchEmotionAndPeriodChangesEachRestartAtFive() {
        listOf(ThoughtQuery(searchTerm = "Situação"), ThoughtQuery(emotion = "Alegria"),
            ThoughtQuery(dateFrom = LocalDate.of(2026, 10, 1))).forEach { newQuery ->
            // Controle expandido que recebe um filtro novo.
            val pagination = ThoughtListPagination()
            pagination.page(records, query)
            pagination.showMore()
            assertEquals(5, pagination.page(records, newQuery).records.size)
        }
    }

    /** A busca olha o diário inteiro antes de limitar o que aparece. */
    @Test fun searchesEntireDiaryBeforeLimitingVisibleResults() {
        // Busca que só encontra o último registro.
        val search = ThoughtQuery(searchTerm = "Situação 12")
        // Registros que passaram na busca.
        val filtered = ThoughtFilterEngine.apply(records, search)
        // Página dessa busca.
        val page = ThoughtListPagination().page(filtered, search)
        assertEquals(listOf(records.last()), page.records)
        assertFalse(page.hasMore)
    }

    /** Recriar a tela mantém quantos registros já estavam visíveis. */
    @Test fun restoresExpandedLimitAfterRecreation() {
        // Controle que já mostrou 10.
        val pagination = ThoughtListPagination()
        pagination.page(records, query)
        pagination.showMore()
        // Controle novo com o mesmo limite.
        val restored = ThoughtListPagination(pagination.visibleLimit)
        assertEquals(10, restored.page(records, query).records.size)
    }

    /** Apagar registros não deixa página fantasma nem contagem negativa. */
    @Test fun removingRecordsDoesNotLeavePhantomPagesOrNegativeRemainingCount() {
        // Controle que ainda acha que pode mostrar 10.
        val pagination = ThoughtListPagination(10)
        pagination.page(records, query)
        // Página depois de sobrarem só 4 registros.
        val page = pagination.page(records.take(4), query)
        assertEquals(4, page.records.size)
        assertEquals(0, page.remainingCount)
        assertFalse(page.hasMore)
    }
}
