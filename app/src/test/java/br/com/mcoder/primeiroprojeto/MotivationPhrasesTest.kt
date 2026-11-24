package br.com.mcoder.primeiroprojeto

import br.com.mcoder.primeiroprojeto.util.MotivationPhrases
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Confere a limpeza, a fila e o intervalo de um minuto das frases. */
class MotivationPhrasesTest {
    /** Tira números e aspas e descarta frase vazia, longa ou repetida. */
    @Test
    fun cleansNumberingAndQuotesAndRejectsEmptyLongAndDuplicatePhrases() {
        // Resposta com lista, aspas, repetição e uma frase longa demais.
        val response = "1. Respire com calma.\n\n- “Um passo de cada vez.”\nRespire com calma.\n" +
            "x".repeat(161)
        assertEquals(listOf("Respire com calma.", "Um passo de cada vez."), MotivationPhrases.parse(response))
    }

    /** Guarda no máximo 20 frases de uma resposta. */
    @Test
    fun limitsBatchSize() {
        assertEquals(20, MotivationPhrases.parse((1..30).joinToString("\n") { "Frase $it" }).size)
    }

    /** Só troca a frase depois de um minuto e usa as que já estão na fila. */
    @Test
    fun rotatesOnlyAfterOneMinuteAndUsesCachedPhrases() {
        // Fila com duas frases.
        val phrases = MotivationPhrases()
        phrases.refill(listOf("Primeira frase", "Segunda frase"))
        assertEquals("Primeira frase", phrases.advance(1_000L))
        assertEquals(1L, phrases.waitMillis(60_999L))
        assertEquals(0L, phrases.waitMillis(61_000L))
        assertEquals("Segunda frase", phrases.advance(61_000L))
        assertTrue(phrases.needsRefill)
    }

    /** Trocar antes de um minuto deve falhar. */
    @Test(expected = IllegalStateException::class)
    fun cannotRotateBeforeOneMinute() {
        // Fila pronta para a primeira frase.
        val phrases = MotivationPhrases()
        phrases.refill(listOf("Primeira", "Segunda"))
        phrases.advance(0L)
        phrases.advance(59_999L)
    }

    /** Uma falha mantém a frase atual e espera mais um minuto para tentar de novo. */
    @Test
    fun failurePreservesCurrentPhraseAndDelaysRetry() {
        // Fila com uma frase só.
        val phrases = MotivationPhrases()
        phrases.refill(listOf("Acolha seus pensamentos."))
        phrases.advance(0L)
        phrases.retryLater(60_000L)
        assertEquals("Acolha seus pensamentos.", phrases.current)
        assertEquals(60_000L, phrases.waitMillis(60_000L))
    }

    /** Recusa uma leva que só repete a frase que já está na tela. */
    @Test(expected = IllegalArgumentException::class)
    fun rejectsBatchThatOnlyRepeatsCurrentPhrase() {
        // Fila cuja frase atual será repetida na segunda leva.
        val phrases = MotivationPhrases()
        phrases.refill(listOf("Frase atual"))
        phrases.advance(0L)
        phrases.refill(listOf("Frase atual", ""))
    }
}
