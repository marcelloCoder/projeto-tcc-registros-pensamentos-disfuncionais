package br.com.mcoder.primeiroprojeto.util

import br.com.mcoder.primeiroprojeto.model.EmotionOption
import br.com.mcoder.primeiroprojeto.model.ThoughtQuery
import br.com.mcoder.primeiroprojeto.model.ThoughtRecord
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/** Quantos registros existem em uma semana do resumo. */
data class WeeklyThoughtCount(
    /** Primeiro dia contado nesta linha. Pode ser o meio da semana se o período começar depois. */
    val from: LocalDate,
    /** Último dia contado nesta linha. */
    val to: LocalDate,
    /** Quantidade de registros nesse intervalo. */
    val count: Int
)

/** Números mostrados na tela de resumo. */
data class ThoughtSummary(
    /** Total de registros no período. */
    val total: Int,
    /** Emoções que mais apareceram. Pode haver empate. */
    val mostFrequentEmotions: List<String>,
    /** Quantas vezes a emoção mais comum apareceu. */
    val emotionCount: Int,
    /** Contagem semana a semana, da mais recente para a mais antiga. */
    val weeks: List<WeeklyThoughtCount>
)

/** Calcula totais, emoções mais comuns e semanas do resumo. */
object ThoughtSummaryEngine {
    /** Resume os registros entre [from] e [to], inclusive. */
    fun summarize(
        records: List<ThoughtRecord>,
        from: LocalDate,
        to: LocalDate,
        zone: ZoneId = ZoneId.systemDefault()
    ): ThoughtSummary {
        require(!from.isAfter(to)) { "A data inicial deve ser anterior ou igual à data final." }
        // Registros que caem dentro do período.
        val filtered = ThoughtFilterEngine.apply(records, ThoughtQuery(dateFrom = from, dateTo = to), zone)
        // Emoções agrupadas sem diferenciar maiúsculas.
        val emotionGroups = filtered.map { it.emotional.trim() }.filter { it.isNotEmpty() }
            .groupBy { it.lowercase(Locale.ROOT) }
        // Maior quantidade que uma emoção atingiu. Zero se não houver emoção.
        val highestCount = emotionGroups.values.maxOfOrNull { it.size } ?: 0
        // Nomes oficiais das emoções empatadas no topo, em ordem.
        val mostFrequent = emotionGroups.filterValues { it.size == highestCount }.map { (key, values) ->
            EmotionOption.entries.firstOrNull { it.label.lowercase(Locale.ROOT) == key }?.label
                ?: values.first()
        }.sorted()

        /** Segunda-feira da semana de uma data. */
        fun weekStart(date: LocalDate) = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        // Quantidade de registros por segunda-feira.
        val counts = filtered.groupingBy {
            weekStart(Instant.ofEpochMilli(it.dateTimeMillis).atZone(zone).toLocalDate())
        }.eachCount()
        // Uma linha para cada semana do período, da última para a primeira.
        val weeks = generateSequence(weekStart(from)) { it.plusWeeks(1) }
            .takeWhile { !it.isAfter(to) }
            .map { start ->
                WeeklyThoughtCount(maxOf(start, from), minOf(start.plusDays(6), to), counts[start] ?: 0)
            }.toList().reversed()
        return ThoughtSummary(filtered.size, mostFrequent, highestCount, weeks)
    }
}
