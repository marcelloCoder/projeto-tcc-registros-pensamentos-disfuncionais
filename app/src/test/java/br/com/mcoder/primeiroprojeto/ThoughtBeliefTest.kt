package br.com.mcoder.primeiroprojeto

import br.com.mcoder.primeiroprojeto.model.ThoughtBelief
import br.com.mcoder.primeiroprojeto.model.ThoughtRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Confere a escala de crença no pensamento, de 0 a 10. */
class ThoughtBeliefTest {
    /** Aceita os onze valores, inclusive 0 e 10. */
    @Test
    fun acceptsAllElevenChoicesIncludingZeroAndTen() {
        (0..10).forEach { assertTrue(ThoughtBelief.isValid(it)) }
    }

    /** Exige uma escolha e recusa número vazio ou fora da escala. */
    @Test
    fun requiresAnExplicitChoiceAndRejectsValuesOutsideTheScale() {
        assertFalse(ThoughtBelief.isValid(null))
        listOf(-1, 11, Int.MIN_VALUE, Int.MAX_VALUE).forEach {
            assertFalse(ThoughtBelief.isValid(it))
        }
    }

    /** Registro antigo não ganha uma crença inventada. */
    @Test
    fun legacyRecordHasNoInventedBeliefRating() {
        // Registro no formato antigo, sem crença.
        val record = ThoughtRecord("1", "user", "Situação", "Pensamento", "Medo", 1L, 1L, 1L)
        assertNull(record.thoughtBelief)
    }

    /** Mudar a crença não altera o pensamento nem a intensidade da emoção. */
    @Test
    fun changingBeliefDoesNotChangeTheThoughtOrEmotionIntensity() {
        // Registro com crença alta e intensidade 8.
        val record = ThoughtRecord(
            "1", "user", "Situação", "Vou falhar", "Medo", 1L, 1L, 1L,
            emotionIntensity = 8, thoughtBelief = 10
        )
        // Cópia com a crença zerada.
        val edited = record.copy(thoughtBelief = 0)
        assertEquals(0, edited.thoughtBelief)
        assertEquals(8, edited.emotionIntensity)
        assertEquals("Vou falhar", edited.automaticThinking)
    }
}
