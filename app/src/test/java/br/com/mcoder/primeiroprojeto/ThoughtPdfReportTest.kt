package br.com.mcoder.primeiroprojeto

import br.com.mcoder.primeiroprojeto.export.ThoughtPdfReport
import br.com.mcoder.primeiroprojeto.model.ThoughtRecord
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Confere o agrupamento dos registros por dia no PDF. */
class ThoughtPdfReportTest {
    /** Fuso usado nos exemplos: São Paulo. */
    private val zone = ZoneId.of("America/Sao_Paulo")

    /** Monta um registro de teste com a data em texto UTC. */
    private fun record(id: String, date: String) = ThoughtRecord(
        id, "user", "Situação", "Pensamento", "Ansiedade", Instant.parse(date).toEpochMilli(), 0, 0,
        7, "Tensão", 8
    )

    /** Inclui todas as datas e ordena dias e horários do mais novo para o mais antigo. */
    @Test fun includesAllDatesAndOrdersDaysAndTimesFromNewestToOldest() {
        // Registro de 2025.
        val old = record("old", "2025-01-01T12:00:00Z")
        // Manhã de 5 de outubro de 2026.
        val morning = record("morning", "2026-10-05T12:00:00Z")
        // Noite do mesmo dia.
        val evening = record("evening", "2026-10-05T23:00:00Z")
        // Dias agrupados.
        val groups = ThoughtPdfReport.groupByDate(listOf(morning, old, evening), zone)
        assertEquals(listOf(LocalDate.parse("2026-10-05"), LocalDate.parse("2025-01-01")), groups.map { it.date })
        assertEquals(listOf(evening, morning, old), groups.flatMap { it.records })
    }

    /** Perto da meia-noite, separa os registros pelo dia local do aparelho. */
    @Test fun groupsByDeviceLocalDateAroundMidnight() {
        // Ainda no dia 4 em São Paulo.
        val before = record("before", "2026-10-05T02:59:59Z")
        // Já no dia 5 em São Paulo.
        val after = record("after", "2026-10-05T03:00:00Z")
        // Dias agrupados.
        val groups = ThoughtPdfReport.groupByDate(listOf(before, after), zone)
        assertEquals(listOf(LocalDate.parse("2026-10-05"), LocalDate.parse("2026-10-04")), groups.map { it.date })
    }

    /** Dois registros no mesmo instante não se perdem nem mudam. */
    @Test fun recordsWithIdenticalTimesAreNotLostOrModified() {
        // Primeiro registro deste instante.
        val first = record("a", "2026-10-05T12:00:00Z")
        // Segundo registro no mesmo instante, com outra emoção.
        val second = record("b", "2026-10-05T12:00:00Z").copy(emotional = "Tristeza", thoughtBelief = null)
        assertEquals(listOf(first, second),
            ThoughtPdfReport.groupByDate(listOf(second, first), zone).single().records)
    }

    /** Diário vazio não inventa dias. */
    @Test fun emptyDiaryProducesNoInventedDays() {
        assertTrue(ThoughtPdfReport.groupByDate(emptyList(), zone).isEmpty())
    }
}
