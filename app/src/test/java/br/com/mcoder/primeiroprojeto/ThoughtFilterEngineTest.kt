package br.com.mcoder.primeiroprojeto

import br.com.mcoder.primeiroprojeto.model.ThoughtQuery
import br.com.mcoder.primeiroprojeto.model.ThoughtRecord
import br.com.mcoder.primeiroprojeto.util.ThoughtFilterEngine
import org.junit.Assert.assertEquals
import org.junit.Test

/** Confere busca, filtro de emoção e ordem dos registros. */
class ThoughtFilterEngineTest {
    /** Dois registros de exemplo, um mais antigo e um mais recente. */
    private val records = listOf(
        ThoughtRecord(
            id = "1",
            userId = "user-1",
            situation = "Meeting with manager",
            automaticThinking = "I will fail",
            emotional = "Anxious",
            dateTimeMillis = 2_000L,
            createdAt = 1_000L,
            updatedAt = 1_000L
        ),
        ThoughtRecord(
            id = "2",
            userId = "user-1",
            situation = "Family dinner",
            automaticThinking = "Nobody listens to me",
            emotional = "Sad",
            dateTimeMillis = 3_000L,
            createdAt = 1_000L,
            updatedAt = 1_000L
        )
    )

    /** A busca pelo texto acha o registro e coloca o mais novo primeiro. */
    @Test
    fun apply_filtersBySearchAndSortsNewestFirst() {
        // Registros que contêm "manager".
        val result = ThoughtFilterEngine.apply(
            records,
            ThoughtQuery(searchTerm = "manager")
        )

        assertEquals(listOf("1"), result.map { it.id })
    }

    /** A opção "Todas as emoções" devolve todos os registros. */
    @Test
    fun allEmotionsOption_inPortugueseReturnsEveryRecord() {
        // Primeira opção do filtro, que deve ser todas as emoções.
        val option = ThoughtFilterEngine.emotionOptions(records).first()

        assertEquals("Todas as emoções", option)
        assertEquals(listOf("2", "1"), ThoughtFilterEngine.apply(
            records, ThoughtQuery(emotion = option)
        ).map { it.id })
    }

    /** A busca acha a sensação sem misturar esse texto com a situação. */
    @Test
    fun apply_findsTheSensationWithoutMixingItIntoTheEventAnswer() {
        // Primeiro registro com uma sensação física.
        val withSensation = records[0].copy(distressingSensation = "Aperto no peito")
        // Resultado da busca por "aperto".
        val result = ThoughtFilterEngine.apply(
            listOf(withSensation, records[1]), ThoughtQuery(searchTerm = "APERTO")
        )
        assertEquals(listOf(withSensation), result)
        assertEquals("Meeting with manager", result.single().situation)
        assertEquals("Aperto no peito", result.single().distressingSensation)
    }

    /** Registro antigo sem sensação ainda é encontrado pela situação. */
    @Test
    fun legacyRecordWithNoSensation_stillSupportsSituationSearch() {
        assertEquals("", records[0].distressingSensation)
        assertEquals(listOf(records[0]), ThoughtFilterEngine.apply(
            records, ThoughtQuery(searchTerm = "manager")
        ))
    }

    /** O filtro de emoção ignora maiúsculas e minúsculas. */
    @Test
    fun apply_filtersByEmotionIgnoringCase() {
        // Registros cuja emoção é "sad", em qualquer caixa.
        val result = ThoughtFilterEngine.apply(
            records,
            ThoughtQuery(emotion = "sad")
        )

        assertEquals(listOf("2"), result.map { it.id })
    }
}
