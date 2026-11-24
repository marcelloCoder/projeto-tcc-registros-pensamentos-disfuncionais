package br.com.mcoder.primeiroprojeto

import br.com.mcoder.primeiroprojeto.model.EmotionOption
import br.com.mcoder.primeiroprojeto.model.EmotionSelection
import br.com.mcoder.primeiroprojeto.model.ThoughtQuery
import br.com.mcoder.primeiroprojeto.model.ThoughtRecord
import br.com.mcoder.primeiroprojeto.util.ThoughtFilterEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Confere a escolha de emoção, inclusive textos antigos que não estão na lista. */
class EmotionSelectionTest {
    /** Registro novo exige uma emoção e guarda só a última escolha. */
    @Test
    fun newEntry_requiresAnEmojiAndSavesOnlyTheLatestChoice() {
        // Seleção ainda vazia.
        val selection = EmotionSelection()
        assertFalse(selection.isValid())

        selection.select(EmotionOption.JOY)
        selection.select(EmotionOption.ANXIETY)

        assertTrue(selection.isValid())
        assertEquals("Ansiedade", selection.value)
        assertEquals(EmotionOption.ANXIETY, selection.selectedOption)
    }

    /** Cada emoção volta a ser reconhecida pelo texto salvo. */
    @Test
    fun everyEmoji_restoresFromItsSavedCaption() {
        EmotionOption.entries.forEach { option ->
            // Seleção que acabou de escolher esta emoção.
            val selection = EmotionSelection()
            selection.select(option)
            assertEquals(option, EmotionSelection(selection.value).selectedOption)
        }
    }

    /** Texto antigo continua válido até a pessoa escolher uma emoção da lista. */
    @Test
    fun editingLegacyEntry_preservesTextUntilAnEmojiIsChosen() {
        // Texto livre de um registro antigo.
        val selection = EmotionSelection("Frustrated and tired")
        assertTrue(selection.isValid())
        assertNull(selection.selectedOption)
        assertEquals("Frustrated and tired", selection.value)

        selection.select(EmotionOption.DISCOURAGEMENT)
        assertEquals("Desânimo", selection.value)
    }

    /** O nome da emoção continua servindo para busca e filtro. */
    @Test
    fun emojiCaption_remainsSearchableAndFilterableInJournal() {
        // Emoção escolhida na lista.
        val selection = EmotionSelection().apply { select(EmotionOption.SADNESS) }
        // Registro que usa o texto dessa emoção.
        val record = ThoughtRecord("1", "user", "Situation", "Thought", selection.value, 1L, 1L, 1L)

        assertEquals(listOf(record), ThoughtFilterEngine.apply(
            listOf(record), ThoughtQuery(searchTerm = "tristeza", emotion = "Tristeza")
        ))
    }
}
