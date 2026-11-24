package br.com.mcoder.primeiroprojeto

import br.com.mcoder.primeiroprojeto.model.ThoughtQuery
import br.com.mcoder.primeiroprojeto.model.ThoughtRecord
import br.com.mcoder.primeiroprojeto.util.ThoughtFilterEngine
import br.com.mcoder.primeiroprojeto.util.ThoughtSummaryEngine
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Confere totais, empates de emoção e contagem por semana. */
class ThoughtSummaryEngineTest {
    /** Fuso usado nos exemplos: São Paulo. */
    private val zone = ZoneId.of("America/Sao_Paulo")

    /** Transforma um texto de data em dia de calendário. */
    private fun date(value: String) = LocalDate.parse(value)

    /** Monta um registro de teste com instante UTC e emoção. */
    private fun record(id: String, instant: String, emotion: String = "Medo") = ThoughtRecord(
        id, "user", "Trabalho", "Pensamento", emotion, Instant.parse(instant).toEpochMilli(), 0L, 0L
    )

    /** O período inclui o dia final inteiro e deixa de fora o dia anterior e o seguinte. */
    @Test
    fun periodIncludesEntireLocalEndDayAndExcludesAdjacentDays() {
        // Registros logo antes, no começo, no fim e logo depois do dia.
        val records = listOf(
            record("before", "2026-09-24T02:59:59Z"),
            record("start", "2026-09-24T03:00:00Z"),
            record("end", "2026-09-25T02:59:59.999Z"),
            record("after", "2026-09-25T03:00:00Z")
        )
        // Filtro só do dia 24.
        val query = ThoughtQuery(dateFrom = date("2026-09-24"), dateTo = date("2026-09-24"))
        assertEquals(listOf("end", "start"), ThoughtFilterEngine.apply(records, query, zone).map { it.id })
    }

    /** O período combina com busca por texto e por emoção. */
    @Test
    fun periodCombinesWithTextAndEmotionFilters() {
        // Um registro certo, um com outra emoção e um fora do dia.
        val records = listOf(
            record("match", "2026-09-24T12:00:00Z"),
            record("otherEmotion", "2026-09-24T12:00:00Z", "Alegria"),
            record("outside", "2026-09-23T12:00:00Z")
        )
        // Filtro de texto, emoção e um único dia.
        val query = ThoughtQuery("trabalho", "medo", date("2026-09-24"), date("2026-09-24"))
        assertEquals(listOf("match"), ThoughtFilterEngine.apply(records, query, zone).map { it.id })
    }

    /** Junta nomes iguais ignorando maiúsculas e mostra todas as emoções empatadas. */
    @Test
    fun mostFrequentNormalizesLabelsAndReportsEveryTie() {
        // Cinco registros com emoções repetidas em caixas diferentes.
        val records = listOf(" medo ", "MEDO", "alegria", "Alegria", "Tristeza").mapIndexed { index, emotion ->
            record(index.toString(), "2026-09-24T12:00:00Z", emotion)
        }
        // Resumo de setembro.
        val summary = ThoughtSummaryEngine.summarize(records, date("2026-09-01"), date("2026-09-30"), zone)
        assertEquals(5, summary.total)
        assertEquals(listOf("Alegria", "Medo"), summary.mostFrequentEmotions)
        assertEquals(2, summary.emotionCount)
    }

    /** Semanas sem registro entram com zero, e a semana cortada pelo ano novo fica parcial. */
    @Test
    fun weeklyCountsIncludeZeroWeeksAndClipPartialWeeksAcrossNewYear() {
        // Um registro no domingo e outro na segunda, perto da virada do ano.
        val records = listOf(
            record("sunday", "2025-12-28T15:00:00Z"),
            record("monday", "2025-12-29T15:00:00Z")
        )
        // Resumo que atravessa o ano novo.
        val summary = ThoughtSummaryEngine.summarize(records, date("2025-12-28"), date("2026-01-06"), zone)
        assertEquals(listOf(0, 1, 1), summary.weeks.map { it.count })
        assertEquals(date("2026-01-05"), summary.weeks.first().from)
        assertEquals(date("2026-01-06"), summary.weeks.first().to)
        assertEquals(date("2025-12-28"), summary.weeks.last().from)
        assertEquals(summary.total, summary.weeks.sumOf { it.count })
    }

    /** Período vazio não inventa uma emoção mais comum. */
    @Test
    fun emptyPeriodDoesNotInventAnEmotion() {
        // Resumo sem registros.
        val summary = ThoughtSummaryEngine.summarize(emptyList(), date("2026-09-24"), date("2026-09-24"), zone)
        assertEquals(0, summary.total)
        assertEquals(0, summary.emotionCount)
        assertTrue(summary.mostFrequentEmotions.isEmpty())
        assertEquals(listOf(0), summary.weeks.map { it.count })
    }

    /** Recusa um período em que a data inicial vem depois da final. */
    @Test(expected = IllegalArgumentException::class)
    fun rejectsReversedPeriod() {
        ThoughtSummaryEngine.summarize(emptyList(), date("2026-09-25"), date("2026-09-24"), zone)
    }
}
