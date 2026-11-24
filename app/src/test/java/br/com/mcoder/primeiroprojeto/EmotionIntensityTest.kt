package br.com.mcoder.primeiroprojeto

import br.com.mcoder.primeiroprojeto.model.EmotionIntensity
import br.com.mcoder.primeiroprojeto.model.ThoughtRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Confere a escala de intensidade da emoção, de 0 a 10. */
class EmotionIntensityTest {
    /** Aceita cada número inteiro de 0 a 10. */
    @Test
    fun acceptsEveryWholeNumberFromZeroToTen() {
        (0..10).forEach { assertTrue(EmotionIntensity.isValid(it)) }
    }

    /** Vazio não é a mesma coisa que zero escolhido de propósito. */
    @Test
    fun missingValueIsDifferentFromExplicitZero() {
        assertFalse(EmotionIntensity.isValid(null))
        assertTrue(EmotionIntensity.isValid(0))
    }

    /** Recusa números fora da escala. */
    @Test
    fun rejectsValuesOutsideTheScale() {
        listOf(-1, 11, Int.MIN_VALUE, Int.MAX_VALUE).forEach {
            assertFalse(EmotionIntensity.isValid(it))
        }
    }

    /** Registro antigo fica sem nota até alguém escolher a intensidade. */
    @Test
    fun legacyRecordRemainsUnratedUntilAnIntensityIsChosen() {
        // Registro no formato antigo, sem intensidade.
        val legacy = ThoughtRecord("1", "user", "Situação", "Pensamento", "Medo", 1L, 1L, 1L)
        assertNull(legacy.emotionIntensity)
        // Mesmo registro depois de receber a nota 7.
        val edited = legacy.copy(emotionIntensity = 7)
        assertEquals(7, edited.emotionIntensity)
        assertEquals(legacy.emotional, edited.emotional)
    }
}
