package br.com.mcoder.primeiroprojeto.export

import br.com.mcoder.primeiroprojeto.model.ThoughtRecord
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Um dia do PDF, com os registros daquela data. */
data class ThoughtPdfDay(
    /** Dia do calendário. */
    val date: LocalDate,
    /** Registros desse dia, do mais recente para o mais antigo. */
    val records: List<ThoughtRecord>
)

/** Agrupa registros por dia para o PDF. */
object ThoughtPdfReport {
    /** Ordena por data e junta os registros que caem no mesmo dia. */
    fun groupByDate(records: List<ThoughtRecord>, zone: ZoneId = ZoneId.systemDefault()): List<ThoughtPdfDay> =
        records.sortedWith(compareByDescending<ThoughtRecord> { it.dateTimeMillis }.thenBy { it.id })
            .groupBy { Instant.ofEpochMilli(it.dateTimeMillis).atZone(zone).toLocalDate() }
            .map { (date, dayRecords) -> ThoughtPdfDay(date, dayRecords) }
}
