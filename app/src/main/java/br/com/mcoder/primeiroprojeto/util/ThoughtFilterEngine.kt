package br.com.mcoder.primeiroprojeto.util

import br.com.mcoder.primeiroprojeto.model.ThoughtQuery
import br.com.mcoder.primeiroprojeto.model.ThoughtRecord
import java.util.Locale
import java.time.Instant
import java.time.ZoneId

/** Filtra e ordena os registros do diário. */
object ThoughtFilterEngine {
    /**
     * Devolve só os registros que passam no período, na emoção e no texto.
     * Os mais recentes vêm primeiro.
     */
    fun apply(
        records: List<ThoughtRecord>,
        query: ThoughtQuery,
        zone: ZoneId = ZoneId.systemDefault()
    ): List<ThoughtRecord> {
        // Texto da busca, sem espaços e em minúsculas.
        val searchTerm = query.searchTerm.trim().lowercase(Locale.getDefault())
        // Emoção escolhida no filtro, sem espaços nas pontas.
        val emotionFilter = query.emotion.trim()

        return records
            .asSequence()
            .filter { record ->
                // Dia do registro no fuso informado.
                val date = Instant.ofEpochMilli(record.dateTimeMillis).atZone(zone).toLocalDate()
                (query.dateFrom == null || !date.isBefore(query.dateFrom)) &&
                    (query.dateTo == null || !date.isAfter(query.dateTo))
            }
            .filter { record ->
                emotionFilter == ThoughtQuery.ALL_EMOTIONS ||
                    record.emotional.equals(emotionFilter, ignoreCase = true)
            }
            .filter { record ->
                if (searchTerm.isBlank()) {
                    true
                } else {
                    record.situation.contains(searchTerm, ignoreCase = true) ||
                        record.distressingSensation.contains(searchTerm, ignoreCase = true) ||
                        record.automaticThinking.contains(searchTerm, ignoreCase = true) ||
                        record.emotional.contains(searchTerm, ignoreCase = true)
                }
            }
            .sortedByDescending { it.dateTimeMillis }
            .toList()
    }

    /** Lista de emoções para o filtro, começando por "Todas as emoções". */
    fun emotionOptions(records: List<ThoughtRecord>): List<String> {
        // Emoções que aparecem nos registros, sem repetir e em ordem.
        val options = records
            .map { it.emotional.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase(Locale.getDefault()) }
            .sortedBy { it.lowercase(Locale.getDefault()) }

        return listOf(ThoughtQuery.ALL_EMOTIONS) + options
    }
}
