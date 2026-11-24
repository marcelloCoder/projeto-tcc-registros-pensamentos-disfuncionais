package br.com.mcoder.primeiroprojeto

import br.com.mcoder.primeiroprojeto.model.ThoughtDateTimeSelection
import org.junit.Assert.assertEquals
import org.junit.Test

/** Confere se a hora do registro acompanha o relógio ou fica fixa depois da escolha. */
class ThoughtDateTimeSelectionTest {
    /** Registro novo usa a hora atual enquanto a pessoa escreve e na hora de salvar. */
    @Test
    fun newRecordUsesCurrentTimeWhileTypingAndAtSave() {
        // Relógio falso que o teste pode adiantar.
        var now = 1_000L
        // Seleção sem hora fixa, lendo o relógio falso.
        val selection = ThoughtDateTimeSelection(now = { now })
        assertEquals(1_000L, selection.currentTimeMillis())
        now = 61_000L
        assertEquals(61_000L, selection.currentTimeMillis())
    }

    /** Registro antigo mantém a hora original, mesmo com o relógio andando. */
    @Test
    fun existingRecordKeepsItsOriginalTimestamp() {
        // Seleção já nascida com uma hora fixa.
        val selection = ThoughtDateTimeSelection(1_000L, now = { 61_000L })
        assertEquals(1_000L, selection.currentTimeMillis())
    }

    /** A hora escolhida à mão continua depois de recriar o formulário. */
    @Test
    fun manualSelectionIsPreservedAfterRestoringTheEditor() {
        // Formulário que ainda segue o relógio.
        val selection = ThoughtDateTimeSelection(now = { 61_000L })
        selection.select(20_000L)
        // Formulário recriado com a hora que foi fixada.
        val restored = ThoughtDateTimeSelection(selection.fixedTimeMillis, now = { 90_000L })
        assertEquals(20_000L, restored.currentTimeMillis())
    }

    /** Se a hora não foi escolhida, o formulário recriado volta a seguir o relógio. */
    @Test
    fun automaticTimeResumesWithCurrentClockAfterRestoringTheEditor() {
        // Formulário que ainda segue o relógio.
        val selection = ThoughtDateTimeSelection(now = { 1_000L })
        // Formulário recriado sem hora fixa.
        val restored = ThoughtDateTimeSelection(selection.fixedTimeMillis, now = { 90_000L })
        assertEquals(90_000L, restored.currentTimeMillis())
    }
}
